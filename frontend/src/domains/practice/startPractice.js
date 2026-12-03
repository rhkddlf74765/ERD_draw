export const PRACTICE_WORKSPACE_NAME = 'Tutorial - Practice';
export const PRACTICE_EDITOR_URL = '/index?practice=1';

/**
 * 단계별 실습용 작업 공간을 열 준비를 한다. 같은 이름의 작업 공간이 있으면 그것을, 없으면 새로 만들어 선택한다.
 * 이미 있는 작업 공간을 다시 쓰는 이유는, 여러 번 눌러도 실습 작업 공간이 쌓이지 않고 하던 곳부터 이어 가게 하기 위해서다.
 *
 * @param {{fetchWorkspaces: Function, createWorkspace: Function, selectWorkspace: Function}} api 작업 공간 API
 * @returns {Promise<{workspaceId: string|number, created: boolean}>} 선택한 작업 공간과 새로 만들었는지
 */
export async function startPractice(api) {
  const workspaces = await api.fetchWorkspaces();
  const existing = workspaces.find((workspace) => workspace.name === PRACTICE_WORKSPACE_NAME);

  if (existing) {
    await api.selectWorkspace(existing.id);
    return { workspaceId: existing.id, created: false };
  }

  const created = await api.createWorkspace({ name: PRACTICE_WORKSPACE_NAME });
  await api.selectWorkspace(created.id);
  return { workspaceId: created.id, created: true };
}
