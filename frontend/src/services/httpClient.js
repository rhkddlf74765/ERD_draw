const REFRESH_PATH = '/api/auth/refresh';
// 서버가 쿠키로 내려 준 CSRF 토큰을 쓰기 요청 헤더로 돌려보낸다. 다른 사이트는 이 쿠키를 읽을 수 없다.
const CSRF_COOKIE = 'XSRF-TOKEN';
const CSRF_HEADER = 'X-XSRF-TOKEN';
const SAFE_METHODS = new Set(['GET', 'HEAD', 'OPTIONS', 'TRACE']);
// 인증 없이 호출하는 API라서 401이 나와도 토큰을 재발급할 이유가 없다.
const PATHS_WITHOUT_REFRESH = new Set(['/api/auth/signup', '/api/auth/logout']);
// 다른 탭의 재발급이 끝나기를 기다리는 간격. 서버의 유예 시간(10초)보다 충분히 짧아야 한다.
const IN_PROGRESS_RETRY_DELAYS_MS = [200, 400, 800];

const RefreshOutcome = Object.freeze({
  REFRESHED: 'REFRESHED',
  IN_PROGRESS: 'IN_PROGRESS',
  REJECTED: 'REJECTED',
});

// 같은 탭의 동시 401이 Refresh 토큰을 여러 번 회전시키지 않도록 진행 중인 요청을 공유한다.
let refreshInFlight = null;

export class HttpError extends Error {
  constructor(message, { status, payload } = {}) {
    super(message);
    this.name = 'HttpError';
    this.status = status ?? 0;
    this.payload = payload ?? null;
  }
}

export async function requestJson(path, options = {}) {
  const response = await fetchWithRefresh(path, options);
  const payload = await parseResponseBody(response);

  if (!response.ok) {
    throw new HttpError(resolveErrorMessage(payload, response.statusText), {
      status: response.status,
      payload,
    });
  }

  return payload;
}

/**
 * 요청을 보내고 Access 토큰 만료(401)면 재발급한 뒤 원래 요청을 다시 보낸다.
 * 401은 컨트롤러 실행 전에 거절된 응답이므로 POST를 다시 보내도 중복 실행되지 않는다.
 *
 * @param {string} path 요청 경로
 * @param {object} options 요청 옵션
 * @returns {Promise<Response>} 최종 응답. 재발급이 거부되면 원래의 401 응답
 * @throws {HttpError} 재발급 서버 오류이거나 다른 탭의 재발급이 끝나지 않은 경우. 로그아웃으로 처리하면 안 된다
 */
async function fetchWithRefresh(path, options) {
  let response = await fetch(path, buildFetchOptions(options));

  if (response.status !== 401 || PATHS_WITHOUT_REFRESH.has(path)) {
    return response;
  }

  for (const delayMs of IN_PROGRESS_RETRY_DELAYS_MS) {
    const outcome = await refreshTokens();

    if (outcome === RefreshOutcome.REJECTED) {
      return response;
    }
    if (outcome === RefreshOutcome.REFRESHED) {
      return fetch(path, buildFetchOptions(options));
    }

    // 다른 탭이 방금 재발급했다. 새 쿠키가 저장될 시간을 준 뒤 원래 요청부터 다시 시도한다.
    await wait(delayMs, options.signal);
    response = await fetch(path, buildFetchOptions(options));

    if (response.status !== 401) {
      return response;
    }
  }

  throw new HttpError('Session refresh is still in progress', { status: 503 });
}

/**
 * 토큰을 재발급한다. 이미 진행 중이면 새로 보내지 않고 그 결과를 함께 기다린다.
 * 호출자의 취소 신호를 넘기지 않는다. 한 요청의 취소로 공유 중인 재발급이 끊기면 새 토큰을 잃기 때문이다.
 *
 * @returns {Promise<string>} RefreshOutcome 값
 */
function refreshTokens() {
  if (!refreshInFlight) {
    refreshInFlight = requestRefresh().finally(() => {
      refreshInFlight = null;
    });
  }

  return refreshInFlight;
}

/**
 * 재발급 API를 호출하고 응답을 결과로 바꾼다.
 *
 * @returns {Promise<string>} RefreshOutcome 값
 * @throws {HttpError} 204, 409, 401 외의 응답인 경우
 */
async function requestRefresh() {
  const response = await fetch(REFRESH_PATH, buildFetchOptions({ method: 'POST' }));

  if (response.ok) {
    return RefreshOutcome.REFRESHED;
  }
  if (response.status === 409) {
    return RefreshOutcome.IN_PROGRESS;
  }
  if (response.status === 401) {
    return RefreshOutcome.REJECTED;
  }

  const payload = await parseResponseBody(response);
  throw new HttpError(resolveErrorMessage(payload, response.statusText), {
    status: response.status,
    payload,
  });
}

/**
 * 지정한 시간만큼 기다린다. 요청이 취소되면 즉시 중단한다.
 *
 * @param {number} delayMs 대기 시간(밀리초)
 * @param {AbortSignal} [signal] 호출자의 취소 신호
 * @returns {Promise<void>} 대기가 끝나면 완료
 */
function wait(delayMs, signal) {
  return new Promise((resolve, reject) => {
    if (signal?.aborted) {
      reject(signal.reason);
      return;
    }

    const onAbort = () => {
      clearTimeout(timer);
      reject(signal.reason);
    };
    const timer = setTimeout(() => {
      signal?.removeEventListener('abort', onAbort);
      resolve();
    }, delayMs);

    signal?.addEventListener('abort', onAbort, { once: true });
  });
}

function buildFetchOptions(options) {
  const headers = {
    Accept: 'application/json',
    ...(options.headers ?? {}),
  };

  if (options.body !== undefined) {
    headers['Content-Type'] = headers['Content-Type'] ?? 'application/json';
  }

  const method = (options.method ?? 'GET').toUpperCase();
  const csrfToken = readCookie(CSRF_COOKIE);

  // 재시도할 때마다 다시 읽으므로 로그인·로그아웃으로 바뀐 토큰도 반영된다
  if (!SAFE_METHODS.has(method) && csrfToken) {
    headers[CSRF_HEADER] = headers[CSRF_HEADER] ?? csrfToken;
  }

  return {
    method,
    credentials: options.credentials ?? 'include',
    headers,
    signal: options.signal,
    body: options.body === undefined
      ? undefined
      : JSON.stringify(options.body),
  };
}

/**
 * 브라우저 쿠키에서 값을 읽는다. HttpOnly 쿠키(인증 토큰)는 읽을 수 없다.
 *
 * @param {string} name 쿠키 이름
 * @returns {string|null} 쿠키 값, 없으면 null
 */
function readCookie(name) {
  if (typeof document === 'undefined' || !document.cookie) {
    return null;
  }

  for (const part of document.cookie.split('; ')) {
    const separator = part.indexOf('=');

    if (part.slice(0, separator) === name) {
      return decodeURIComponent(part.slice(separator + 1));
    }
  }

  return null;
}

async function parseResponseBody(response) {
  if (response.status === 204) {
    return null;
  }

  const contentType = response.headers.get('content-type') ?? '';

  if (!contentType.includes('application/json')) {
    return response.text();
  }

  return response.json();
}

function resolveErrorMessage(payload, fallback) {
  if (payload && typeof payload === 'object') {
    return String(payload.message ?? payload.error ?? fallback);
  }

  if (typeof payload === 'string' && payload.trim().length > 0) {
    return payload;
  }

  return fallback || 'Request failed';
}
