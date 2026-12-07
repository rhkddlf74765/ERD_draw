import { initDocsToc } from '../views/docs/docsToc.js';
import { legacyDocsUrl } from '../views/docs/legacyDocsHash.js';
import { initPageFeedback } from '../views/docs/pageFeedback.js';
import { showSessionHeader } from '../views/siteHeader.js';
import { buildFeedbackPayload, sendFeedback } from '../services/feedbackApi.js';

// 옛 한 페이지 문서의 절 주소(/docs#entity)로 왔으면 새 주소로 보낸다. 뒤로 가기에 옛 주소가 남지 않게 replace한다
const movedTo = legacyDocsUrl(window.location.pathname, window.location.hash);
if (movedTo) {
  window.location.replace(movedTo);
} else {
  initDocsToc(document, window);
  initPageFeedback(document, {
    send: (answer) => sendFeedback(buildFeedbackPayload({
      type: 'page',
      message: answer.message,
      helpful: answer.helpful,
      pageUrl: window.location.pathname,
      userAgent: navigator.userAgent,
      appVersion: null,
    })),
  });
  await showSessionHeader();
}
