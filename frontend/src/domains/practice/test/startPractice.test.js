import { describe, expect, it, vi } from 'vitest';
import { PRACTICE_WORKSPACE_NAME, startPractice } from '../startPractice.js';

function fakeApi(workspaces) {
  return {
    fetchWorkspaces: vi.fn(async () => workspaces),
    createWorkspace: vi.fn(async ({ name }) => ({ id: 'new-1', name })),
    selectWorkspace: vi.fn(async () => undefined),
  };
}

describe('실습 시작', () => {
  it('실습 작업 공간이 없으면 새로 만들어 선택한다', async () => {
    // given
    const api = fakeApi([{ id: 'w1', name: 'My design' }]);

    // when
    const result = await startPractice(api);

    // then
    expect(api.createWorkspace).toHaveBeenCalledWith({ name: PRACTICE_WORKSPACE_NAME });
    expect(api.selectWorkspace).toHaveBeenCalledWith('new-1');
    expect(result).toEqual({ workspaceId: 'new-1', created: true });
  });

  it('실습 작업 공간이 이미 있으면 새로 만들지 않고 그것을 선택한다', async () => {
    // given
    const api = fakeApi([{ id: 'w1', name: 'My design' }, { id: 'w2', name: PRACTICE_WORKSPACE_NAME }]);

    // when
    const result = await startPractice(api);

    // then
    expect(api.createWorkspace).not.toHaveBeenCalled();
    expect(api.selectWorkspace).toHaveBeenCalledWith('w2');
    expect(result).toEqual({ workspaceId: 'w2', created: false });
  });

  it('이름이 조금이라도 다른 작업 공간은 실습 작업 공간으로 보지 않는다', async () => {
    // given
    const api = fakeApi([{ id: 'w1', name: 'tutorial - practice' }]);

    // when
    const result = await startPractice(api);

    // then
    expect(result.created).toBe(true);
  });

  it('작업 공간 목록을 불러오지 못하면 아무것도 만들지 않고 실패한다', async () => {
    // given
    const api = fakeApi([]);
    api.fetchWorkspaces.mockRejectedValueOnce(new Error('network'));

    // when
    const attempt = startPractice(api);

    // then
    await expect(attempt).rejects.toThrow('network');
    expect(api.createWorkspace).not.toHaveBeenCalled();
  });
});
