import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

vi.mock('../../views/serviceNotice.js', () => ({ showServiceNotice: vi.fn() }));
vi.mock('../adapters/sessionAdapter.js', () => ({
  clearStoredSession: vi.fn(),
  normalizeSession: (session) => session,
  readStoredSession: vi.fn(),
  storeSession: (session) => session,
}));

const { logout, requireSession } = await import('../authApi.js');
const { showServiceNotice } = await import('../../views/serviceNotice.js');
const { clearStoredSession } = await import('../adapters/sessionAdapter.js');

function status(code) {
  if (code === 204) {
    return new Response(null, { status: 204 });
  }
  return new Response(JSON.stringify({ message: `status ${code}` }), {
    status: code,
    headers: { 'content-type': 'application/json' },
  });
}

/**
 * 경로별 응답을 정한 fetch 대역을 만든다. 함수가 예외를 던지면 네트워크 오류가 된다.
 */
function stubFetch(routes) {
  vi.stubGlobal('fetch', vi.fn(async (path) => routes[path]()));
}

describe('세션 확인과 로그아웃의 장애 처리', () => {
  let location;

  beforeEach(() => {
    location = { href: '', pathname: '/index', search: '?practice=1', replace: vi.fn() };
    vi.stubGlobal('window', { location });
    vi.clearAllMocks();
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  describe('requireSession', () => {
    it('재발급이 거부되면 세션 정보를 지우고, 이 화면을 방문 기록에 남기지 않고 현재 경로를 returnTo로 붙여 로그인 화면으로 바꾼다', async () => {
      // given
      stubFetch({ '/api/auth/me': () => status(401), '/api/auth/refresh': () => status(401) });

      // when
      const session = await requireSession();

      // then
      expect(session).toBeNull();
      expect(location.replace).toHaveBeenCalledWith('/login?returnTo=%2Findex%3Fpractice%3D1');
      expect(location.href).toBe('');
      expect(clearStoredSession).toHaveBeenCalled();
    });

    it('재발급이 503이면 로그인 화면으로 보내지 않고 세션 정보를 지우지 않는다', async () => {
      // given
      stubFetch({ '/api/auth/me': () => status(401), '/api/auth/refresh': () => status(503) });

      // when
      const session = await requireSession();

      // then
      expect(session).toBeNull();
      expect(location.href).toBe('');
      expect(location.replace).not.toHaveBeenCalled();
      expect(clearStoredSession).not.toHaveBeenCalled();
      expect(showServiceNotice).toHaveBeenCalledWith(expect.any(String), { reload: true });
    });

    it('네트워크 오류여도 로그인 화면으로 보내지 않고 안내를 띄운다', async () => {
      // given
      stubFetch({ '/api/auth/me': () => { throw new TypeError('Failed to fetch'); } });

      // when
      await requireSession();

      // then
      expect(location.href).toBe('');
      expect(location.replace).not.toHaveBeenCalled();
      expect(showServiceNotice).toHaveBeenCalled();
    });
  });

  describe('logout', () => {
    it('서버가 세션을 폐기하면 세션 정보를 지우고, 이 화면을 방문 기록에 남기지 않고 로그인 화면으로 바꾼다', async () => {
      // given
      stubFetch({ '/api/auth/logout': () => status(204) });

      // when
      const done = await logout();

      // then
      expect(done).toBe(true);
      expect(location.replace).toHaveBeenCalledWith('/login');
      expect(location.href).toBe('');
      expect(clearStoredSession).toHaveBeenCalled();
    });

    it('돌아갈 경로를 주면 로그아웃 뒤 그 경로로 바꾼다', async () => {
      // given
      stubFetch({ '/api/auth/logout': () => status(204) });

      // when
      await logout({ redirectTo: '/docs' });

      // then
      expect(location.replace).toHaveBeenCalledWith('/docs');
    });

    it('버튼 클릭 이벤트가 그대로 넘어와도 로그인 화면으로 바꾼다', async () => {
      // given
      stubFetch({ '/api/auth/logout': () => status(204) });

      // when
      await logout({ type: 'click', target: {} });

      // then
      expect(location.replace).toHaveBeenCalledWith('/login');
    });

    it('서버가 503이면 로그아웃한 것처럼 이동하지 않고 다시 시도하도록 안내한다', async () => {
      // given
      stubFetch({ '/api/auth/logout': () => status(503) });

      // when
      const done = await logout();

      // then
      expect(done).toBe(false);
      expect(location.href).toBe('');
      expect(location.replace).not.toHaveBeenCalled();
      expect(clearStoredSession).not.toHaveBeenCalled();
      expect(showServiceNotice).toHaveBeenCalled();
    });
  });
});
