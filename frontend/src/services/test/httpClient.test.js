import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { HttpError, requestJson } from '../httpClient.js';

const REFRESH = '/api/auth/refresh';

function status(code) {
  if (code === 204) {
    return new Response(null, { status: 204 });
  }
  return new Response(JSON.stringify({ message: `status ${code}` }), {
    status: code,
    headers: { 'content-type': 'application/json' },
  });
}

function ok(body) {
  return new Response(JSON.stringify(body), {
    status: 200,
    headers: { 'content-type': 'application/json' },
  });
}

function callsTo(fetchMock, path) {
  return fetchMock.mock.calls.filter(([calledPath]) => calledPath === path).length;
}

/**
 * 경로별 응답 순서를 정한 fetch 대역을 만든다. 마지막 응답은 이후 호출에도 반복된다.
 */
function stubFetch(routes) {
  const positions = new Map();
  const fetchMock = vi.fn(async (path) => {
    const factories = routes[path];
    const position = positions.get(path) ?? 0;
    positions.set(path, position + 1);
    return factories[Math.min(position, factories.length - 1)]();
  });
  vi.stubGlobal('fetch', fetchMock);
  return fetchMock;
}

describe('HTTP 요청의 토큰 재발급', () => {
  beforeEach(() => {
    vi.useFakeTimers();
  });

  afterEach(() => {
    vi.useRealTimers();
    vi.unstubAllGlobals();
  });

  describe('Access 토큰 만료', () => {
    it('401이면 재발급한 뒤 원래 요청의 결과를 돌려준다', async () => {
      // given
      const fetchMock = stubFetch({
        '/api/data': [() => status(401), () => ok({ value: 1 })],
        [REFRESH]: [() => status(204)],
      });

      // when
      const result = await requestJson('/api/data');

      // then
      expect(result).toEqual({ value: 1 });
      expect(callsTo(fetchMock, REFRESH)).toBe(1);
    });

    it('POST를 다시 보낼 때 메서드와 본문을 유지한다', async () => {
      // given
      const fetchMock = stubFetch({
        '/api/data': [() => status(401), () => ok({})],
        [REFRESH]: [() => status(204)],
      });

      // when
      await requestJson('/api/data', { method: 'POST', body: { name: 'a' } });

      // then
      const retry = fetchMock.mock.calls.filter(([path]) => path === '/api/data')[1][1];
      expect(retry.method).toBe('POST');
      expect(retry.body).toBe('{"name":"a"}');
    });

    it('동시에 401을 받아도 재발급은 한 번만 호출한다', async () => {
      // given
      const fetchMock = stubFetch({
        '/api/a': [() => status(401), () => ok({ name: 'a' })],
        '/api/b': [() => status(401), () => ok({ name: 'b' })],
        '/api/c': [() => status(401), () => ok({ name: 'c' })],
        [REFRESH]: [() => status(204)],
      });

      // when
      const results = await Promise.all([
        requestJson('/api/a'),
        requestJson('/api/b'),
        requestJson('/api/c'),
      ]);

      // then
      expect(results.map((result) => result.name)).toEqual(['a', 'b', 'c']);
      expect(callsTo(fetchMock, REFRESH)).toBe(1);
    });

    it('재발급 후 다시 401이면 재발급을 반복하지 않고 실패한다', async () => {
      // given
      const fetchMock = stubFetch({
        '/api/data': [() => status(401)],
        [REFRESH]: [() => status(204)],
      });

      // when & then
      await expect(requestJson('/api/data')).rejects.toMatchObject({ status: 401 });
      expect(callsTo(fetchMock, REFRESH)).toBe(1);
    });

    it('401이 아닌 오류는 재발급하지 않는다', async () => {
      // given
      const fetchMock = stubFetch({
        '/api/data': [() => status(500)],
        [REFRESH]: [() => status(204)],
      });

      // when & then
      await expect(requestJson('/api/data')).rejects.toMatchObject({ status: 500 });
      expect(callsTo(fetchMock, REFRESH)).toBe(0);
    });

    it.each(['/api/auth/signup', '/api/auth/logout'])('%s의 401은 재발급하지 않는다', async (path) => {
      // given
      const fetchMock = stubFetch({
        [path]: [() => status(401)],
        [REFRESH]: [() => status(204)],
      });

      // when & then
      await expect(requestJson(path, { method: 'POST' })).rejects.toMatchObject({ status: 401 });
      expect(callsTo(fetchMock, REFRESH)).toBe(0);
    });
  });

  describe('재발급 실패', () => {
    it('재발급이 401이면 원래의 401로 실패해 로그인 화면으로 보낼 수 있게 한다', async () => {
      // given
      const fetchMock = stubFetch({
        '/api/data': [() => status(401)],
        [REFRESH]: [() => status(401)],
      });

      // when & then
      await expect(requestJson('/api/data')).rejects.toMatchObject({ status: 401 });
      expect(callsTo(fetchMock, '/api/data')).toBe(1);
    });

    it('재발급이 503이면 401이 아닌 503으로 실패해 로그아웃으로 처리되지 않는다', async () => {
      // given
      stubFetch({
        '/api/data': [() => status(401)],
        [REFRESH]: [() => status(503)],
      });

      // when & then
      await expect(requestJson('/api/data')).rejects.toMatchObject({ status: 503 });
    });

    it('재발급이 끝나면 다음 만료 때 다시 재발급할 수 있다', async () => {
      // given
      const fetchMock = stubFetch({
        '/api/data': [() => status(401), () => ok({}), () => status(401), () => ok({})],
        [REFRESH]: [() => status(204)],
      });
      await requestJson('/api/data');

      // when
      await requestJson('/api/data');

      // then
      expect(callsTo(fetchMock, REFRESH)).toBe(2);
    });
  });

  describe('다른 탭의 재발급 (409)', () => {
    it('기다린 뒤 새 쿠키로 원래 요청에 성공하면 다시 재발급하지 않는다', async () => {
      // given
      const fetchMock = stubFetch({
        '/api/data': [() => status(401), () => ok({ value: 2 })],
        [REFRESH]: [() => status(409)],
      });

      // when
      const pending = requestJson('/api/data');
      await vi.advanceTimersByTimeAsync(200);
      const result = await pending;

      // then
      expect(result).toEqual({ value: 2 });
      expect(callsTo(fetchMock, REFRESH)).toBe(1);
    });

    it('계속 진행 중이면 401이 아닌 503으로 실패해 로그아웃으로 처리되지 않는다', async () => {
      // given
      const fetchMock = stubFetch({
        '/api/data': [() => status(401)],
        [REFRESH]: [() => status(409)],
      });

      // when
      const pending = requestJson('/api/data').catch((error) => error);
      await vi.advanceTimersByTimeAsync(1400);
      const error = await pending;

      // then
      expect(error).toBeInstanceOf(HttpError);
      expect(error.status).toBe(503);
      expect(callsTo(fetchMock, REFRESH)).toBe(3);
    });

    it('대기 중 요청이 취소되면 다시 보내지 않는다', async () => {
      // given
      const controller = new AbortController();
      const fetchMock = stubFetch({
        '/api/data': [() => status(401), () => ok({})],
        [REFRESH]: [() => status(409)],
      });

      // when
      const pending = requestJson('/api/data', { signal: controller.signal }).catch((error) => error);
      await vi.advanceTimersByTimeAsync(100);
      controller.abort();
      const error = await pending;

      // then
      expect(error.name).toBe('AbortError');
      expect(callsTo(fetchMock, '/api/data')).toBe(1);
    });
  });
});

describe('CSRF 토큰 헤더', () => {
  afterEach(() => {
    vi.unstubAllGlobals();
  });

  function stubCookie(cookie) {
    vi.stubGlobal('document', { cookie });
  }

  it('쓰기 요청에 XSRF-TOKEN 쿠키 값을 헤더로 붙인다', async () => {
    // given
    stubCookie('other=1; XSRF-TOKEN=abc%3D');
    const fetchMock = stubFetch({ '/api/data': [() => ok({})] });

    // when
    await requestJson('/api/data', { method: 'post', body: {} });

    // then
    expect(fetchMock.mock.calls[0][1].headers['X-XSRF-TOKEN']).toBe('abc=');
  });

  it('조회 요청에는 CSRF 헤더를 붙이지 않는다', async () => {
    // given
    stubCookie('XSRF-TOKEN=abc');
    const fetchMock = stubFetch({ '/api/data': [() => ok({})] });

    // when
    await requestJson('/api/data');

    // then
    expect(fetchMock.mock.calls[0][1].headers).not.toHaveProperty('X-XSRF-TOKEN');
  });

  it('재발급 요청에도 CSRF 헤더를 붙인다', async () => {
    // given
    stubCookie('XSRF-TOKEN=abc');
    const fetchMock = stubFetch({
      '/api/data': [() => status(401), () => ok({})],
      [REFRESH]: [() => status(204)],
    });

    // when
    await requestJson('/api/data');

    // then
    const refreshCall = fetchMock.mock.calls.find(([path]) => path === REFRESH);
    expect(refreshCall[1].headers['X-XSRF-TOKEN']).toBe('abc');
  });

  it('쿠키가 없으면 헤더 없이 보낸다', async () => {
    // given
    stubCookie('');
    const fetchMock = stubFetch({ '/api/data': [() => ok({})] });

    // when
    await requestJson('/api/data', { method: 'POST' });

    // then
    expect(fetchMock.mock.calls[0][1].headers).not.toHaveProperty('X-XSRF-TOKEN');
  });
});
