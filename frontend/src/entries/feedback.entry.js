import { fetchCurrentSession } from '../services/authApi.js';
import { buildFeedbackPayload, sendFeedback } from '../services/feedbackApi.js';
import { fetchWorkspaceEditorState, fetchWorkspaces } from '../services/workspaceApi.js';
import { sortLines } from '../domains/editor/editorState.js';
import { initFeedbackForm } from '../views/feedback/feedbackForm.js';
import { showSessionHeader } from '../views/siteHeader.js';

const params = new URLSearchParams(window.location.search);
// 상단 메뉴와 양식이 같은 로그인 확인 결과를 쓰도록 한 번만 묻는다
const sessionRequest = fetchCurrentSession().catch(() => null);

initFeedbackForm(document, {
  params,
  signedIn: Boolean(await sessionRequest),
  loadDsl: loadSelectedWorkspaceDsl,
  send: (input) => sendFeedback(buildFeedbackPayload({
    type: input.type,
    message: input.message,
    email: input.email,
    pageUrl: input.page || referrerPath() || window.location.pathname,
    userAgent: navigator.userAgent,
    // TODO(confirm): 앱 버전을 알 수 있는 값(빌드 정보)이 아직 없다
    appVersion: null,
    dsl: input.dsl,
  })),
});
await showSessionHeader({ fetchSession: () => sessionRequest });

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

/**
 * 지금 선택한 작업 공간의 DSL 줄을 순서대로 이어 돌려준다. 버그를 재현하는 데 쓴다.
 *
 * @returns {Promise<string>} 줄바꿈으로 이은 DSL. 선택한 작업 공간이 없으면 빈 문자열
 */
async function loadSelectedWorkspaceDsl() {
  const selected = (await fetchWorkspaces()).find((workspace) => workspace.selected);
  if (!selected) {
    return '';
  }
  const state = await fetchWorkspaceEditorState(selected.id);
  return sortLines(state.lines)
    .map((line) => line.text)
    .filter((text) => text.trim() !== '')
    .join('\n');
}
