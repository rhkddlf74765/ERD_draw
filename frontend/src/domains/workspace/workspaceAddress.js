// 편집기 주소. 어느 작업 공간을 열지는 서버에 저장하지 않고 주소의 workspace 값으로 정한다. 탭마다 다른 작업 공간을 열기 위해서다
export const EDITOR_PATH = '/index';
const WORKSPACE_PARAM = 'workspace';
const PRACTICE_PARAM = 'practice';

/**
 * 편집기 주소에서 열 작업 공간 id를 읽는다.
 * 숫자가 아닌 값은 열 수 없는 id로 보고 null을 돌려준다. 서버에 그대로 보내면 400이 나기 때문이다.
 *
 * @param {string} search location.search (예: "?workspace=12&practice=1")
 * @returns {string|null} 작업 공간 id. 없거나 형식이 맞지 않으면 null
 */
export function readWorkspaceId(search) {
  const value = new URLSearchParams(search).get(WORKSPACE_PARAM);

  if (value == null || !/^[1-9][0-9]*$/.test(value)) {
    return null;
  }
  return value;
}

/**
 * 작업 공간을 여는 편집기 주소를 만든다.
 *
 * @param {string|number} workspaceId 열 작업 공간 id
 * @param {{practice?: boolean}} [options] practice가 true면 실습 안내를 띄우는 표시(practice=1)를 붙인다
 * @returns {string} 예: "/index?workspace=12"
 */
export function workspaceEditorUrl(workspaceId, { practice = false } = {}) {
  const params = new URLSearchParams();
  params.set(WORKSPACE_PARAM, String(workspaceId));

  if (practice) {
    params.set(PRACTICE_PARAM, '1');
  }
  return `${EDITOR_PATH}?${params.toString()}`;
}

// 주소의 작업 공간을 열 수 없을 때(없는 id, 다른 사람의 작업 공간, 지워진 작업 공간) 보내는 곳
export const WORKSPACE_SELECT_URL = '/workspace/select';
const UNAVAILABLE_STATUSES = new Set([400, 403, 404]);

/**
 * 연 작업 공간을 주소에 반영한다.
 * 편집기 안에서 다른 작업 공간으로 옮길 때는 방문 기록을 쌓아 뒤로 가기로 이전 작업 공간에 돌아갈 수 있게 한다.
 * 열린 작업 공간을 지우고 다음 작업 공간으로 옮길 때는 기록을 바꿔치기해, 뒤로 가기가 지운 작업 공간을 가리키지 않게 한다.
 *
 * @param {{pushState: Function, replaceState: Function}} history 브라우저 방문 기록
 * @param {string|number} workspaceId 연 작업 공간 id
 * @param {{practice?: boolean, replace?: boolean}} [options] practice: 실습 안내 표시를 붙일지, replace: 기록을 쌓지 않고 바꿀지
 */
export function showWorkspaceInAddress(history, workspaceId, { practice = false, replace = false } = {}) {
  const url = workspaceEditorUrl(workspaceId, { practice });

  if (replace) {
    history.replaceState(null, '', url);
    return;
  }
  history.pushState(null, '', url);
}

/**
 * 뒤로·앞으로 가기로 주소가 바뀔 때마다 주소의 작업 공간 id를 알려 준다.
 * 이때는 기록을 새로 쌓지 않고 주소에 있는 작업 공간을 다시 열기만 해야 한다.
 *
 * @param {EventTarget} target popstate가 오는 곳(window)
 * @param {{search: string}} location 현재 주소
 * @param {(workspaceId: string|null) => void} onChange 주소의 작업 공간 id를 받는 함수. 열 수 있는 id가 없으면 null
 * @returns {() => void} 듣기를 멈추는 함수
 */
export function listenWorkspaceAddress(target, location, onChange) {
  const handlePopState = () => onChange(readWorkspaceId(location.search));
  target.addEventListener('popstate', handlePopState);
  return () => target.removeEventListener('popstate', handlePopState);
}

/**
 * 작업 공간을 불러오다 난 오류가 "이 작업 공간은 열 수 없다"는 뜻인지 판단한다.
 * 서버는 없는 작업 공간과 다른 사람의 작업 공간을 4xx로 거절한다. 그 밖의 오류(서버 오류, 연결 끊김)는 다시 시도하면 열릴 수 있어 선택 화면으로 보내지 않는다.
 *
 * @param {{status?: number}} error 요청 오류
 * @returns {boolean} 선택 화면으로 보내야 하면 true
 */
export function isWorkspaceUnavailable(error) {
  return UNAVAILABLE_STATUSES.has(error?.status);
}
