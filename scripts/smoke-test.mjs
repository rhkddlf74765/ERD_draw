// 운영 설정 스모크 테스트: 실제로 띄운 앱에서 핵심 흐름 하나를 끝까지 실행한다.
// 회원가입 → 로그인 → 작업 공간 생성·선택 → 엔티티·속성·관계 입력 → SQL 생성
//
// 사용법: BASE_URL=http://127.0.0.1:8080 node scripts/smoke-test.mjs
// - 의존성 없이 Node 20 이상의 fetch만 쓴다. CI(ci-docker)와 배포 후 확인에 같은 스크립트를 쓴다
// - 실행할 때마다 smoke-<시각>@example.com 계정과 작업 공간을 하나 만든다
// - 단계 하나라도 실패하면 종료 코드 1로 끝난다

const BASE_URL = (process.env.BASE_URL ?? 'http://127.0.0.1:8080').replace(/\/$/, '');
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

async function main() {
  console.log(`smoke test: ${BASE_URL}`);
  const email = `smoke-${Date.now()}@example.com`;
  const password = `smoke-${crypto.randomUUID()}`;

  const formToken = await step('로그인 화면과 CSRF 토큰', async () => {
    const response = await request('/login');
    const token = (await response.text()).match(/name="_csrf"\s+value="([^"]+)"/)?.[1];
    if (response.status !== 200 || !token || !cookies.has('XSRF-TOKEN')) {
      throw new Error(`/login: ${response.status}, 폼 토큰 ${token ? '있음' : '없음'}`);
    }
    return token;
  });

  await step('회원가입', () => api('/api/auth/signup', { body: { name: 'Smoke', email, password } }));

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

  const workspaceId = await step('작업 공간 생성·선택', async () => {
    const workspace = await api('/api/workspaces', { body: { name: 'smoke' } });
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

  console.log('smoke test passed');
}

main().catch((error) => {
  console.error(`FAIL ${error.message}`);
  process.exit(1);
});
