import { fetchCurrentSession, logout } from '../services/authApi.js';

/**
 * 공개 화면(첫 화면, 문서) 상단 헤더 오른쪽을 로그인 상태에 맞춘다.
 * HTML은 로그인 상태를 모르므로 오른쪽 영역을 "확인 중"(data-session="pending")으로 숨겨 둔 채 보낸다.
 * 확인이 끝나면 로그아웃 상태는 Log in·Sign up을, 로그인 상태는 이름과 Log out을 보여 준다.
 * 숨겨 두는 이유: 먼저 Log in·Sign up을 그렸다가 지우면 로그인한 사용자에게 버튼이 번쩍인다.
 *
 * @param {object} [deps] 테스트에서 바꿔 끼울 의존성
 * @param {Document} [deps.doc]
 * @param {() => Promise<object|null>} [deps.fetchSession] 로그인한 사용자, 없으면 null
 * @param {(options: {redirectTo: string}) => Promise<boolean>} [deps.logOut]
 * @param {{pathname: string, search: string}} [deps.location] 로그아웃 뒤 돌아올 지금 화면
 */
export async function showSessionHeader({
  doc = document,
  fetchSession = fetchCurrentSession,
  logOut = logout,
  location = window.location,
} = {}) {
  const actions = doc.getElementById('landing-actions');
  const session = await sessionOrNull(fetchSession);

  if (!session) {
    actions?.removeAttribute('data-session');
    return;
  }

  // 작업 공간으로 가는 길은 상단 Workspaces 링크가 맡는다
  actions?.remove();
  showAccount(doc, session, () => logOut({ redirectTo: location.pathname + location.search }));

  // 로그인이 필요한 목적지로 가는 링크는 HTML에서 /login?returnTo=<목적지>로 적혀 있다.
  // 이미 로그인했으면 로그인 화면을 거치지 않고 목적지로 바로 보낸다
  doc.querySelectorAll('[data-signed-in-href]').forEach((link) => {
    link.setAttribute('href', link.dataset.signedInHref);
  });
}

/**
 * 로그인한 사용자를 확인한다. 서버 장애나 네트워크 오류는 로그아웃 상태로 본다.
 * 헤더가 계속 숨어 있으면 로그인할 방법도 사라지기 때문이다.
 *
 * @param {() => Promise<object|null>} fetchSession
 * @returns {Promise<object|null>}
 */
async function sessionOrNull(fetchSession) {
  try {
    return await fetchSession();
  } catch {
    return null;
  }
}

/**
 * 숨겨 둔 계정 영역에 이름을 넣어 보여 주고 Log out 버튼을 연결한다.
 *
 * @param {Document} doc
 * @param {{name: string}} session
 * @param {() => void} onLogout
 */
function showAccount(doc, session, onLogout) {
  const account = doc.getElementById('landing-account');
  if (!account) {
    return;
  }
  const name = doc.getElementById('landing-account-name');
  if (name) {
    name.textContent = session.name;
  }
  doc.getElementById('landing-logout-btn')?.addEventListener('click', onLogout);
  account.hidden = false;
}
