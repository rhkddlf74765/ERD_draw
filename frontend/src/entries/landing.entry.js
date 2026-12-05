import { fetchCurrentSession } from '../services/authApi.js';

const actions = document.getElementById('landing-actions');
const session = await fetchCurrentSession();

if (session) {
  // 로그인했으면 로그인·회원가입 링크는 필요 없다. 작업 공간으로 가는 길은 상단 Workspaces 링크가 맡는다
  actions?.remove();

  // 로그인이 필요한 목적지로 가는 링크는 HTML에서 /login?returnTo=<목적지>로 적혀 있다.
  // 이미 로그인했으면 로그인 화면을 거치지 않고 목적지로 바로 보낸다
  document.querySelectorAll('[data-signed-in-href]').forEach((link) => {
    link.setAttribute('href', link.dataset.signedInHref);
  });
}
