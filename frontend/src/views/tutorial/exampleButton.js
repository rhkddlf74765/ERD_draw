import { fetchCurrentSession } from '../../services/authApi.js';
import { upsertLine } from '../../services/lineApi.js';
import {
  createWorkspace,
  fetchWorkspaceEditorState,
  fetchWorkspaces,
  selectWorkspace,
} from '../../services/workspaceApi.js';
import { LIBRARY_EXAMPLE_NAME, startLibraryExample } from '../../domains/tutorial/libraryExample.js';

const EXAMPLE_API = {
  fetchWorkspaces,
  createWorkspace,
  fetchWorkspaceEditorState,
  upsertLine,
  selectWorkspace,
};

/**
 * "Start with this example" 버튼을 연결한다. 튜토리얼 화면과 작업 공간 선택 화면이 함께 쓴다.
 * 로그인하지 않았으면 로그인 화면으로 보낸다(튜토리얼 화면은 공개라 로그인 전에도 누를 수 있다).
 * 성공하면 편집기로 이동하고, 실패하면 메시지 칸에 알리고 버튼을 다시 누를 수 있게 한다.
 *
 * @param {HTMLButtonElement|null} button 누를 버튼
 * @param {(text: string, isError: boolean) => void} showMessage 진행·오류 문구를 보여 줄 함수
 */
export function bindExampleButton(button, showMessage) {
  if (!button) {
    return;
  }

  button.addEventListener('click', async () => {
    button.disabled = true;
    showMessage('Preparing the example workspace.', false);

    try {
      const session = await fetchCurrentSession();

      if (!session) {
        window.location.href = '/login';
        return;
      }

      await startLibraryExample(EXAMPLE_API);
      window.location.href = '/index';
    } catch (error) {
      showMessage(
        `Could not finish the example: ${error.message || 'unknown error'}. `
          + `You can open or delete "${LIBRARY_EXAMPLE_NAME}" from your workspaces.`,
        true,
      );
      button.disabled = false;
    }
  });
}
