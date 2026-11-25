const NOTICE_ID = 'service-notice';

/**
 * 화면 위에 일시적인 오류 안내를 띄운다. 이미 떠 있으면 문구만 바꾼다.
 * 화면 내용을 지우지 않으므로 사용자가 작업 중이던 내용을 잃지 않는다.
 * CSP(`style-src 'self'`) 때문에 스타일은 style.css의 클래스로만 지정한다.
 *
 * @param {string} message 안내 문구
 * @param {{ reload?: boolean }} [options] reload가 true면 다시 불러오기 버튼을, 아니면 닫기 버튼을 둔다
 */
export function showServiceNotice(message, { reload = false } = {}) {
  let notice = document.getElementById(NOTICE_ID);

  if (!notice) {
    notice = document.createElement('div');
    notice.id = NOTICE_ID;
    notice.className = 'service-notice';
    notice.setAttribute('role', 'alert');
    document.body.appendChild(notice);
  }

  notice.replaceChildren();

  const text = document.createElement('span');
  text.textContent = message;
  notice.appendChild(text);

  const button = document.createElement('button');
  button.type = 'button';
  button.className = 'service-notice-button';

  if (reload) {
    button.textContent = 'Reload';
    button.addEventListener('click', () => window.location.reload());
  } else {
    button.textContent = 'Close';
    button.addEventListener('click', () => notice.remove());
  }

  notice.appendChild(button);
}
