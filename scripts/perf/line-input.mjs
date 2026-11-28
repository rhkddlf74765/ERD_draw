// 한 줄씩 입력 성능 측정: 줄 수가 늘어날 때 줄마다의 응답 시간과 SQL 수가 어떻게 변하는지 잰다.
//
// 사용법:
//   BASE_URL=http://127.0.0.1:8080 LINES=200 PG_CONTAINER=<db 컨테이너 이름> node scripts/perf/line-input.mjs
// - LINES: 입력할 줄 수 (기본 200). 엔티티 1 + 속성 2 + 관계 1의 4줄 묶음을 반복한다
// - PG_CONTAINER: 주면 구간마다 pg_stat_statements로 SQL 실행 수를 센다 (deploy/compose.perf.yaml로 띄운 DB)
// - 결과: 50줄 구간마다 응답 시간 중앙값·p95, 구간의 줄당 SQL 수, 응답 크기. 마지막에 SQL 종류별 상위 목록
// - 실행마다 perf-<시각>@example.com 계정과 작업 공간을 하나 만든다

import { execFileSync } from 'node:child_process';

const BASE_URL = (process.env.BASE_URL ?? 'http://127.0.0.1:8080').replace(/\/$/, '');
const LINES = Number(process.env.LINES ?? 200);
const BUCKET = 50;
const PG_CONTAINER = process.env.PG_CONTAINER;
const cookies = new Map();

async function request(path, { method = 'GET', headers = {}, body } = {}) {
  const cookieHeader = [...cookies].map(([name, value]) => `${name}=${value}`).join('; ');
  const response = await fetch(BASE_URL + path, {
    method, body, redirect: 'manual',
    headers: { ...headers, ...(cookieHeader ? { cookie: cookieHeader } : {}) },
  });
  for (const setCookie of response.headers.getSetCookie()) {
    const [pair, ...attributes] = setCookie.split(';').map((part) => part.trim());
    const separator = pair.indexOf('=');
    const name = pair.slice(0, separator);
    if (attributes.some((attribute) => attribute.toLowerCase() === 'max-age=0')) cookies.delete(name);
    else cookies.set(name, pair.slice(separator + 1));
  }
  return response;
}

async function api(path, { method = 'POST', body } = {}) {
  const response = await request(path, {
    method,
    headers: { 'content-type': 'application/json', 'X-XSRF-TOKEN': cookies.get('XSRF-TOKEN') ?? '' },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  const text = await response.text();
  if (!response.ok) throw new Error(`${method} ${path}: ${response.status} ${text}`);
  return { json: text ? JSON.parse(text) : null, bytes: Buffer.byteLength(text) };
}

function psql(sql) {
  return execFileSync('docker', ['exec', PG_CONTAINER, 'sh', '-c',
    `psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -At -c "${sql.replace(/"/g, '\\"')}"`], { encoding: 'utf8' }).trim();
}

const totalCalls = () => (PG_CONTAINER ? Number(psql("SELECT coalesce(sum(calls),0) FROM pg_stat_statements WHERE query NOT ILIKE '%pg_stat_statements%'")) : NaN);

/** 4줄 묶음(엔티티, PK, 속성, 앞 엔티티와의 1:N 관계)을 반복해 n번째 줄을 만든다 */
function lineAt(index) {
  const block = Math.floor(index / 4);
  switch (index % 4) {
    case 0: return `Entity E${block}`;
    case 1: return `id${block} INT PK`;
    case 2: return `name${block} VARCHAR NOT NULL`;
    default: return block === 0
      ? `score${block} INT`
      : `Relation R${block} [E${block - 1} ONE TOTAL] -- [E${block} MANY PARTIAL]`;
  }
}

const quantile = (values, q) => {
  const sorted = [...values].sort((a, b) => a - b);
  return sorted[Math.min(sorted.length - 1, Math.floor(q * sorted.length))];
};

async function main() {
  const email = `perf-${Date.now()}@example.com`;
  const password = `perf-${crypto.randomUUID()}`;
  const formToken = (await (await request('/login')).text()).match(/name="_csrf"\s+value="([^"]+)"/)[1];
  await api('/api/auth/signup', { body: { name: 'Perf', email, password } });
  await request('/login', {
    method: 'POST', headers: { 'content-type': 'application/x-www-form-urlencoded' },
    body: new URLSearchParams({ email, password, _csrf: formToken }),
  });
  const workspace = (await api('/api/workspaces', { body: { name: `perf-${LINES}` } })).json;
  await api(`/api/workspaces/${workspace.id}/select`);
  let lineId = (await api(`/api/workspaces/${workspace.id}/editor-state`, { method: 'GET' })).json.lines[0].lineId;

  if (PG_CONTAINER) {
    psql('CREATE EXTENSION IF NOT EXISTS pg_stat_statements');
    psql('SELECT pg_stat_statements_reset()');
  }

  console.log(`lines=${LINES} base=${BASE_URL}`);
  console.log('구간       | 중앙값(ms) | p95(ms) | 줄당 SQL | 응답 크기(KB)');
  let times = [];
  let lastBytes = 0;
  let callsBefore = totalCalls();
  const started = Date.now();

  for (let index = 0; index < LINES; index++) {
    const t0 = performance.now();
    const { json, bytes } = await api(`/api/workspaces/${workspace.id}/lines`, {
      body: { lineId, lineNumber: index + 1, content: lineAt(index), indent: 0 },
    });
    times.push(performance.now() - t0);
    lastBytes = bytes;
    lineId = json.lineResult.nextBlankLine?.lineId ?? lineId;

    if ((index + 1) % BUCKET === 0 || index + 1 === LINES) {
      const callsNow = totalCalls();
      const perLine = (callsNow - callsBefore) / times.length;
      const range = `${index + 2 - times.length}-${index + 1}`.padEnd(10);
      console.log(`${range} | ${quantile(times, 0.5).toFixed(1).padStart(10)} | ${quantile(times, 0.95).toFixed(1).padStart(7)} | ${Number.isNaN(perLine) ? '-' : perLine.toFixed(1).padStart(8)} | ${(lastBytes / 1024).toFixed(1).padStart(12)}`);
      times = [];
      callsBefore = totalCalls();
    }
  }
  console.log(`total ${((Date.now() - started) / 1000).toFixed(1)}s`);

  // 입력이 끝난 뒤, 다이어그램 크기에 비례할 수 있는 읽기 작업을 각각 5번 잰다. 첫 번째는 관계형 모델 재생성이 섞인다
  console.log('\n작업                 | 1회째(ms) | 2~5회 중앙값(ms) | 회당 SQL | 응답 크기(KB)');
  const reads = [
    // 작업 공간 열기 응답에 줄 목록과 ER 다이어그램 전체가 들어 있다
    ['작업 공간 열기', () => api(`/api/workspaces/${workspace.id}/editor-state`, { method: 'GET' })],
    ['관계 모델 다이어그램', () => api(`/api/workspaces/${workspace.id}/diagrams/relational`)],
    ['SQL 생성', () => api(`/api/workspaces/${workspace.id}/sql`)],
  ];
  for (const [name, run] of reads) {
    const durations = [];
    let bytes = 0;
    const before = totalCalls();
    for (let attempt = 0; attempt < 5; attempt++) {
      const t0 = performance.now();
      bytes = (await run()).bytes;
      durations.push(performance.now() - t0);
    }
    const perCall = (totalCalls() - before) / 5;
    console.log(`${name.padEnd(20)} | ${durations[0].toFixed(1).padStart(9)} | ${quantile(durations.slice(1), 0.5).toFixed(1).padStart(16)} | ${Number.isNaN(perCall) ? '-' : perCall.toFixed(1).padStart(8)} | ${(bytes / 1024).toFixed(1).padStart(12)}`);
  }

  if (PG_CONTAINER) {
    console.log('\nSQL 종류별 상위 (실행 수, 총 시간 ms, 쿼리 앞부분)');
    console.log(psql("SELECT calls || ' | ' || round(total_exec_time::numeric,1) || ' | ' || left(regexp_replace(query, '\\s+', ' ', 'g'), 110) FROM pg_stat_statements WHERE query NOT ILIKE '%pg_stat_statements%' ORDER BY calls DESC LIMIT 12"));
  }
}

main().catch((error) => {
  console.error(`FAIL ${error.message}`);
  process.exit(1);
});
