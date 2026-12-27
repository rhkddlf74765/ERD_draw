import { sortLines } from '../editor/editorState.js';
import { workspaceEditorUrl } from '../workspace/workspaceAddress.js';

export const PRACTICE_WORKSPACE_NAME = 'Tutorial - Practice';
// 실습 버튼이 가는 주소. 편집기가 실습 작업 공간을 준비한 뒤 주소를 그 작업 공간의 실습 안내 주소로 바꾼다
export const PRACTICE_START_URL = '/index?practice=start';
// 편집기에서 실습 준비에 실패하면 돌아가는 주소. 작업 공간 선택 화면이 안내를 띄우고 다시 시작할 버튼을 보여 준다
export const PRACTICE_FAILED_URL = '/workspace/select?practice=failed';

/**
 * 편집기 주소에서 실습을 준비해야 하는지 읽는다.
 *
 * @param {string} search location.search (예: "?practice=start")
 * @returns {boolean} 실습 작업 공간을 준비한 뒤 열어야 하면 true
 */
export function isPracticeStartRequested(search) {
  return new URLSearchParams(search).get('practice') === 'start';
}

/**
 * 지금 연 작업 공간에서 실습 안내를 띄울지 정한다.
 * 실습은 실습을 시작한 작업 공간에서만 진행한다. 편집기 안에서 다른 작업 공간으로 옮겨도 주소의 practice 표시는 남기 때문에,
 * 주소만 보면 실습과 관계없는 작업 공간에서 실습이 이어지고 그 작업 공간의 줄로 단계가 다시 계산된다.
 *
 * @param {string|number|null|undefined} practiceWorkspaceId 실습을 시작한 작업 공간 id. 실습 중이 아니면 null
 * @param {string|number|null|undefined} workspaceId 지금 연 작업 공간 id
 * @returns {boolean} 실습 작업 공간이면 true
 */
export function isPracticeWorkspace(practiceWorkspaceId, workspaceId) {
  if (practiceWorkspaceId == null || workspaceId == null) {
    return false;
  }
  return String(practiceWorkspaceId) === String(workspaceId);
}

/**
 * 편집기에서 실습 작업 공간을 준비하고, 주소를 그 작업 공간의 실습 안내 주소(?workspace=<id>&practice=1)로 바꾼다.
 * 주소를 바꿔 두는 이유: 새로 고치거나 뒤로 왔을 때 준비(줄 비우기)가 다시 돌지 않고, 같은 작업 공간에서 안내만 이어서 보이게 하기 위해서다.
 *
 * @param {object} api startPractice와 같은 작업 공간·줄 API
 * @param {{replaceState: Function}} history 브라우저 방문 기록
 * @returns {Promise<boolean>} 준비했으면 true, 실패했으면 false
 */
export async function prepareEditorPractice(api, history) {
  let prepared;
  try {
    prepared = await startPractice(api);
  } catch {
    return false;
  }
  history.replaceState(null, '', workspaceEditorUrl(prepared.workspaceId, { practice: true }));
  return true;
}

/**
 * 단계별 실습을 빈 작업 공간에서 시작할 준비를 한다.
 * 실습용 작업 공간이 없으면 새로 만들고, 있으면 그 안의 줄을 모두 지워 비운 뒤 선택한다.
 * 실습은 시작할 때마다 첫 단계, 빈 작업 공간에서 시작해야 하기 때문이다.
 * 작업 공간을 지우고 새로 만들지 않는 이유는, 작업 공간을 지워도 딸린 데이터가 남는 문제 때문에 누를 때마다 데이터가 쌓이기 때문이다.
 *
 * @param {object} api 작업 공간·줄 API
 * @param {Function} api.fetchWorkspaces 작업 공간 목록
 * @param {Function} api.createWorkspace 작업 공간 만들기
 * @param {Function} api.selectWorkspace 작업 공간 선택
 * @param {Function} api.fetchWorkspaceEditorState 작업 공간의 줄 목록
 * @param {Function} api.deleteLine 줄 지우기
 * @returns {Promise<{workspaceId: string|number, created: boolean}>} 선택한 작업 공간과 새로 만들었는지
 * @throws {Error} 줄을 다 지우지 못해 빈 작업 공간을 만들 수 없는 경우
 */
export async function startPractice(api) {
  const workspaces = await api.fetchWorkspaces();
  const existing = workspaces.find((workspace) => workspace.name === PRACTICE_WORKSPACE_NAME);

  if (!existing) {
    const created = await api.createWorkspace({ name: PRACTICE_WORKSPACE_NAME });
    await api.selectWorkspace(created.id);
    return { workspaceId: created.id, created: true };
  }

  await clearLines(api, existing.id);
  await api.selectWorkspace(existing.id);
  return { workspaceId: existing.id, created: false };
}

/**
 * 작업 공간의 내용이 있는 줄을 아래부터 모두 지우고, 다 지워졌는지 다시 확인한다.
 * 관계·복합 속성 줄을 지우면 그 아래 딸린 줄도 함께 지워지므로, 위에서부터 지우면 이미 없는 줄을 지우려다 실패한다.
 * 그래서 하나하나의 실패는 넘기고, 마지막에 남은 줄이 있는지로 성공 여부를 판단한다.
 *
 * @param {object} api 작업 공간·줄 API
 * @param {string|number} workspaceId 비울 작업 공간
 * @throws {Error} 지운 뒤에도 내용이 있는 줄이 남은 경우
 */
async function clearLines(api, workspaceId) {
  const filled = await fetchFilledLines(api, workspaceId);

  for (const line of filled.reverse()) {
    try {
      await api.deleteLine(workspaceId, { lineId: line.id });
    } catch {
      // 이미 함께 지워진 줄일 수 있다. 남았는지는 아래에서 확인한다
    }
  }

  const remaining = await fetchFilledLines(api, workspaceId);

  if (remaining.length > 0) {
    throw new Error('The practice workspace could not be cleared. Please try again.');
  }
}

/**
 * 작업 공간에서 내용이 있는 줄만 순서대로 가져온다. 빈 줄은 서버가 입력 자리로 남겨 두는 것이라 지우지 않는다.
 *
 * @param {object} api 작업 공간·줄 API
 * @param {string|number} workspaceId 작업 공간
 * @returns {Promise<Array<{id: string, text: string}>>} 내용이 있는 줄
 */
async function fetchFilledLines(api, workspaceId) {
  const editorState = await api.fetchWorkspaceEditorState(workspaceId);
  return sortLines(editorState?.lines).filter((line) => String(line?.text ?? '').trim().length > 0);
}
