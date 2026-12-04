import { fetchCurrentSession } from '../services/authApi.js';

const actions = document.getElementById('landing-actions');
const loginLink = document.getElementById('landing-login-link');
const signupLink = document.getElementById('landing-signup-link');
const session = await fetchCurrentSession();

if (session && actions && loginLink && signupLink) {
  loginLink.textContent = 'Select workspace';
  loginLink.setAttribute('href', '/workspace/select');
  signupLink.remove();
}

// 로그인했으면 실습 버튼은 로그인 화면을 거치지 않고 실습을 바로 시작하는 주소로 보낸다.
// 로그인하지 않았으면 HTML에 적힌 대로 로그인 화면(next=practice)으로 가고, 로그인 뒤 같은 주소로 이어진다
if (session) {
  document.querySelectorAll('.landing-practice-link').forEach((link) => {
    link.setAttribute('href', '/workspace/select?start=practice');
  });
}
