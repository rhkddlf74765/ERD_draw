import { fetchCurrentSession } from '../services/authApi.js';

/**
 * 공개 화면(첫 화면, 문서) 상단 헤더를 로그인 상태에 맞춘다.
 * 로그인했으면 로그인·회원가입 링크를 없애고, 로그인이 필요한 목적지로 가는 링크를 목적지로 바로 보낸다.
 */
export async function showSignedInHeader() {
  const session = await fetchCurrentSession();
  if (!session) {
    return;
  }

  // 작업 공간으로 가는 길은 상단 Workspaces 링크가 맡는다
  document.getElementById('landing-actions')?.remove();

  // 로그인이 필요한 목적지로 가는 링크는 HTML에서 /login?returnTo=<목적지>로 적혀 있다.
  // 이미 로그인했으면 로그인 화면을 거치지 않고 목적지로 바로 보낸다
  document.querySelectorAll('[data-signed-in-href]').forEach((link) => {
    link.setAttribute('href', link.dataset.signedInHref);
  });
}
