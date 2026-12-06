import { HttpError, requestJson } from './httpClient.js';
import {
  clearStoredSession,
  normalizeSession,
  readStoredSession,
  storeSession,
} from './adapters/sessionAdapter.js';
import { showServiceNotice } from '../views/serviceNotice.js';

export function getSession() {
  return readStoredSession();
}

export async function fetchCurrentSession() {
  try {
    const payload = await requestJson('/api/auth/me');
    return storeSession(normalizeSession(payload));
  } catch (error) {
    if (isAnonymousResponse(error)) {
      clearStoredSession();
      return null;
    }

    throw error;
  }
}

export async function signup(request) {
  validateSignupRequest(request);
  const payload = await requestJson('/api/auth/signup', {
    method: 'POST',
    body: request,
  });

  return normalizeSession(payload);
}

/**
 * 로그인된 사용자를 확인한다. 로그인되지 않았으면 로그인 화면으로 보낸다.
 * 서버 장애(503 등)나 네트워크 오류는 로그아웃이 아니므로 세션 정보와 쿠키를 그대로 두고 안내만 띄운다.
 * 로그인 화면으로 보내면 Refresh 세션이 살아 있는데도 사용자가 비밀번호를 다시 입력하게 된다.
 *
 * @returns {Promise<object|null>} 세션. 로그인 화면으로 보내거나 장애 안내를 띄웠으면 null
 */
export async function requireSession() {
  let session;

  try {
    session = await fetchCurrentSession();
  } catch {
    showServiceNotice('The service is temporarily unavailable. Please reload in a moment.', { reload: true });
    return null;
  }

  if (!session) {
    // 이 화면을 방문 기록에서 로그인 화면으로 바꿔치기한다. 그래야 로그인 화면에서 뒤로가기를 눌렀을 때
    // 다시 이 화면으로 와서 로그인 화면으로 튕기는 일 없이 그 전 화면으로 돌아간다.
    // 지금 경로를 returnTo로 붙여, 로그인 뒤 이 화면으로 돌아오게 한다
    const { pathname, search } = window.location;
    window.location.replace(`/login?returnTo=${encodeURIComponent(pathname + search)}`);
    return null;
  }

  return session;
}

/**
 * 이 기기를 로그아웃한다. 서버가 세션을 폐기했을 때만 다음 화면으로 보낸다.
 * 실패를 성공처럼 처리하면 화면만 로그아웃되고 서버의 세션은 남는다.
 * 편집 화면처럼 로그인이 필요한 화면은 로그인 화면으로, 첫 화면·문서처럼 공개 화면은 그 화면으로 돌아간다.
 *
 * @param {{redirectTo?: string}} [options] redirectTo: 로그아웃 뒤 갈 경로. 문자열이 아니면 로그인 화면.
 *   버튼 onClick에 그대로 넘기면 클릭 이벤트가 들어오므로 문자열인지 확인한다
 * @returns {Promise<boolean>} 로그아웃했으면 true, 실패해 안내를 띄웠으면 false
 */
export async function logout(options) {
  const redirectTo = typeof options?.redirectTo === 'string' ? options.redirectTo : '/login';
  try {
    await requestJson('/api/auth/logout', { method: 'POST' });
  } catch {
    showServiceNotice('Could not log out. Please try again in a moment.');
    return false;
  }

  clearStoredSession();
  // 로그아웃한 화면을 방문 기록에 남기지 않는다. 남기면 뒤로가기로 돌아와 로그인 화면으로 다시 튕긴다
  window.location.replace(redirectTo);
  return true;
}

function validateSignupRequest(request) {
  if (!request?.name || !request?.email || !request?.password) {
    throw new Error('Name, email, and password are required.');
  }
}

function isAnonymousResponse(error) {
  return error instanceof HttpError && (error.status === 401 || error.status === 403);
}
