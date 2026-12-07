import { fetchCurrentSession, signup } from '../services/authApi.js';

// 회원가입 뒤에는 로그인 화면으로 간다. 이 화면이 받은 returnTo를 로그인 화면에 그대로 넘겨,
// 로그인 뒤 원래 화면으로 돌아가게 한다. 값의 검증은 로그인 화면(서버)이 한다
const loginUrl = buildLoginUrl(new URLSearchParams(window.location.search).get('returnTo'));
// 카드 아래 링크와 상단 메뉴의 Log in 모두 같은 주소로 보낸다
document.querySelectorAll('#signup-login-link, [data-login-link]').forEach((link) => link.setAttribute('href', loginUrl));

const existingSession = await fetchCurrentSession();
if (existingSession) {
  // 이미 로그인했으면 로그인 화면이 returnTo로 바로 보낸다
  window.location.replace(loginUrl);
}

const form = document.getElementById('signup-form');
const message = document.getElementById('signup-message');

form?.addEventListener('submit', async (event) => {
  event.preventDefault();
  setMessage('Creating your account.', false);

  try {
    const session = await signup({
      name: readInputValue('signup-name'),
      email: readInputValue('signup-email'),
      password: readInputValue('signup-password', false),
    });

    setMessage(`${session.name} account has been created. Redirecting to login.`, false);
    window.setTimeout(() => {
      window.location.href = loginUrl;
    }, 400);
  } catch (error) {
    setMessage(error.message || 'Sign up failed.', true);
  }
});

/**
 * 로그인 화면 주소를 만든다.
 *
 * @param {string|null} returnTo 로그인 뒤 돌아갈 경로
 * @returns {string} returnTo가 있으면 붙인 로그인 화면 주소
 */
function buildLoginUrl(returnTo) {
  if (!returnTo) {
    return '/login';
  }
  return `/login?returnTo=${encodeURIComponent(returnTo)}`;
}

function readInputValue(id, trim = true) {
  const value = document.getElementById(id)?.value ?? '';
  return trim ? value.trim() : value;
}

function setMessage(text, isError) {
  if (!message) {
    return;
  }

  message.textContent = text;
  message.className = `auth-message visible${isError ? ' error' : ''}`;
}
