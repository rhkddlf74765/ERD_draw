import { buildFeedbackPayload, sendFeedback } from '../services/feedbackApi.js';
import { initFeedbackForm } from '../views/feedback/feedbackForm.js';
import { showSessionHeader } from '../views/siteHeader.js';

const params = new URLSearchParams(window.location.search);

initFeedbackForm(document, {
  params,
  send: (input) => sendFeedback(buildFeedbackPayload({
    type: input.type,
    message: input.message,
    email: input.email,
    pageUrl: input.page || referrerPath() || window.location.pathname,
    userAgent: navigator.userAgent,
    // TODO(confirm): 앱 버전을 알 수 있는 값(빌드 정보)이 아직 없다
    appVersion: null,
  })),
});
await showSessionHeader();

/**
 * 같은 사이트에서 왔으면 그 화면의 경로를 돌려준다. 다른 사이트 주소는 보내지 않는다.
 *
 * @returns {string|null}
 */
function referrerPath() {
  try {
    const referrer = new URL(document.referrer);
    return referrer.origin === window.location.origin ? referrer.pathname + referrer.search : null;
  } catch {
    return null;
  }
}
