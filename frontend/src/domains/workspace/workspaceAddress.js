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
