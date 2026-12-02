// 운영 설정 스모크 테스트: 실제로 띄운 앱에서 핵심 흐름 하나를 끝까지 실행한다.
// (회원가입) → 로그인 → 작업 공간 생성·선택 → 엔티티·속성·관계 입력 → SQL 생성 → 작업 공간 삭제 → 로그아웃
//
// 사용법: BASE_URL=http://127.0.0.1:8080 node scripts/smoke-test.mjs
// - 의존성 없이 Node 20 이상의 fetch만 쓴다. CI(ci-docker, release-image)와 배포 후 확인에 같은 스크립트를 쓴다
// - SMOKE_EMAIL·SMOKE_PASSWORD가 있으면 그 계정으로 로그인부터 한다 (운영: 고정 계정, 데이터가 쌓이지 않게)
// - 둘 다 없으면 smoke-<시각>@example.com 계정으로 회원가입부터 한다 (CI: 빈 DB에서 회원가입 흐름까지 검사)
// - 만든 작업 공간은 중간에 실패해도 지우고, 마지막에 로그아웃해 세션을 남기지 않는다
// - 단계 하나라도 실패하면 종료 코드 1로 끝난다

const BASE_URL = (process.env.BASE_URL ?? 'http://127.0.0.1:8080').replace(/\/$/, '');
const SMOKE_EMAIL = process.env.SMOKE_EMAIL ?? '';
const SMOKE_PASSWORD = process.env.SMOKE_PASSWORD ?? '';
const cookies = new Map();

/**
 * 쿠키를 직접 들고 다니며 요청한다. redirect는 따라가지 않아 로그인 결과(302 위치)를 확인할 수 있다.
 */
async function request(path, { method = 'GET', headers = {}, body } = {}) {
  const cookieHeader = [...cookies].map(([name, value]) => `${name}=${value}`).join('; ');
  const response = await fetch(BASE_URL + path, {
    method,
    body,
    redirect: 'manual',
    headers: { ...headers, ...(cookieHeader ? { cookie: cookieHeader } : {}) },
  });

  for (const setCookie of response.headers.getSetCookie()) {
    const [pair, ...attributes] = setCookie.split(';').map((part) => part.trim());
    const separator = pair.indexOf('=');
    const name = pair.slice(0, separator);
    if (attributes.some((attribute) => attribute.toLowerCase() === 'max-age=0')) {
      cookies.delete(name);
    } else {
      cookies.set(name, pair.slice(separator + 1));
    }
  }
  return response;
}

/**
 * CSRF 토큰을 헤더에 담아 JSON API를 호출하고, 기대한 상태 코드가 아니면 실패한다.
 */
async function api(path, { method = 'POST', body, expect = 200 } = {}) {
  const response = await request(path, {
    method,
    headers: { 'content-type': 'application/json', 'X-XSRF-TOKEN': cookies.get('XSRF-TOKEN') ?? '' },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  if (response.status !== expect) {
    throw new Error(`${method} ${path}: ${response.status} (기대 ${expect}) ${await response.text()}`);
  }
  const text = await response.text();
  return text ? JSON.parse(text) : null;
}

async function step(name, run) {
  const started = Date.now();
  const result = await run();
  console.log(`ok   ${name} (${Date.now() - started}ms)`);
  return result;
}

/**
 * 고정 계정이 주어지면 그 계정을, 없으면 새로 가입할 임시 계정을 돌려준다.
 * 둘 중 하나만 있으면 설정 실수로 보고 실패한다. 운영에서 비밀번호만 빠진 채 회원가입으로 넘어가지 않게 하기 위해서다.
 */
function resolveAccount() {
  if (SMOKE_EMAIL && SMOKE_PASSWORD) {
    return { email: SMOKE_EMAIL, password: SMOKE_PASSWORD, signup: false };
  }
  if (SMOKE_EMAIL || SMOKE_PASSWORD) {
    throw new Error('SMOKE_EMAIL과 SMOKE_PASSWORD는 둘 다 주거나 둘 다 비워야 한다');
  }
  return { email: `smoke-${Date.now()}@example.com`, password: `smoke-${crypto.randomUUID()}`, signup: true };
}

async function main() {
  console.log(`smoke test: ${BASE_URL}`);
  const { email, password, signup } = resolveAccount();
  console.log(signup ? 'account: 새로 가입 (SMOKE_EMAIL 없음)' : 'account: 고정 계정 (SMOKE_EMAIL)');

  const formToken = await step('로그인 화면과 CSRF 토큰', async () => {
    const response = await request('/login');
    const token = (await response.text()).match(/name="_csrf"\s+value="([^"]+)"/)?.[1];
    if (response.status !== 200 || !token || !cookies.has('XSRF-TOKEN')) {
      throw new Error(`/login: ${response.status}, 폼 토큰 ${token ? '있음' : '없음'}`);
    }
    return token;
  });

  if (signup) {
    await step('회원가입', () => api('/api/auth/signup', { body: { name: 'Smoke', email, password } }));
  }

  await step('로그인', async () => {
    const response = await request('/login', {
      method: 'POST',
      headers: { 'content-type': 'application/x-www-form-urlencoded' },
      body: new URLSearchParams({ email, password, _csrf: formToken }),
    });
    const location = response.headers.get('location') ?? '';
    if (response.status !== 302 || !location.endsWith('/workspace/select') || !cookies.has('AUTH_TOKEN')) {
      throw new Error(`로그인: ${response.status} → ${location}`);
    }
  });

  const created = { workspaceId: null };
  try {
    await runWorkspaceFlow(created);
  } finally {
    // 앞 단계가 실패해도 정리는 한다. 정리 실패는 앞 단계의 실패를 가리지 않도록 따로 알리고 종료 코드만 1로 만든다
    await cleanUp(created.workspaceId);
  }

  if (process.exitCode === 1) {
    console.error('FAIL 흐름은 통과했지만 정리 단계가 실패했다');
    return;
  }
  console.log('smoke test passed');
}

/**
 * 작업 공간을 만들고 DSL 입력과 SQL 생성까지 확인한다.
 *
 * @param created 만든 작업 공간 id를 기록할 객체. 중간 단계가 실패해도 호출한 쪽이 지울 수 있게 만든 즉시 기록한다
 */
async function runWorkspaceFlow(created) {
  const workspaceId = await step('작업 공간 생성·선택', async () => {
    // 이전 실행이 정리에 실패해 같은 이름이 남아 있어도 겹치지 않게 시각을 붙인다
    const workspace = await api('/api/workspaces', { body: { name: `smoke-${Date.now()}` } });
    created.workspaceId = workspace.id;
    await api(`/api/workspaces/${workspace.id}/select`);
    return workspace.id;
  });

  await step('엔티티·속성·관계 입력', async () => {
    const state = await api(`/api/workspaces/${workspaceId}/editor-state`, { method: 'GET' });
    let lineId = state.lines[0].lineId;
    const lines = [
      'Entity Student',
      'sid INT PK',
      'Entity Course',
      'cid INT PK',
      'Relation Enroll [Student MANY TOTAL] -- [Course MANY PARTIAL]',
    ];
    for (const [index, content] of lines.entries()) {
      const result = await api(`/api/workspaces/${workspaceId}/lines`, {
        body: { lineId, lineNumber: index + 1, content, indent: 0 },
      });
      lineId = result.lineResult.nextBlankLine?.lineId ?? lineId;
    }
  });

  await step('SQL 생성', async () => {
    const sql = await api(`/api/workspaces/${workspaceId}/sql`);
    const text = sql.statements.join('\n');
    for (const table of ['Student', 'Course', 'Enroll']) {
      if (!new RegExp(`CREATE TABLE\\s+"?${table}"?`, 'i').test(text)) {
        throw new Error(`SQL에 ${table} 테이블이 없다:\n${text}`);
      }
    }
    if (!/REFERENCES/i.test(text)) {
      throw new Error(`SQL에 외래 키가 없다:\n${text}`);
    }
  });
}

/**
 * 만든 작업 공간을 지우고 로그아웃한다. 고정 계정으로 운영에서 돌려도 데이터와 세션이 쌓이지 않게 하기 위해서다.
 * 실패하면 메시지를 남기고 종료 코드를 1로 정한다(예외를 던지지 않아 앞 단계의 실패 메시지가 그대로 보인다).
 *
 * @param workspaceId 지울 작업 공간 id. 만들기 전에 실패했으면 null
 */
async function cleanUp(workspaceId) {
  const tasks = [];
  if (workspaceId !== null) {
    tasks.push(['작업 공간 삭제', () => api(`/api/workspaces/${workspaceId}`, { method: 'DELETE', expect: 204 })]);
  }
  if (cookies.has('AUTH_TOKEN')) {
    tasks.push(['로그아웃', () => api('/api/auth/logout', { expect: 204 })]);
  }
  for (const [name, run] of tasks) {
    try {
      await step(name, run);
    } catch (error) {
      console.error(`FAIL ${name}: ${error.message}`);
      process.exitCode = 1;
    }
  }
}

main().catch((error) => {
  console.error(`FAIL ${error.message}`);
  process.exit(1);
});
