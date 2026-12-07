import { describe, expect, it, vi } from 'vitest';
import {
  isPracticeWorkspace,
  PRACTICE_EDITOR_URL,
  PRACTICE_WORKSPACE_NAME,
  isPracticeStartRequested,
  prepareEditorPractice,
  startPractice,
} from '../startPractice.js';

/**
 * 작업 공간 목록과 작업 공간별 줄을 메모리에 두는 가짜 API.
 * deleteLine은 지운 줄과, removesWith에 적힌 딸린 줄을 함께 지운다(관계 줄을 지우면 관계 속성 줄도 사라지는 서버 동작).
 */
function fakeApi({ workspaces = [], lines = {}, removesWith = {}, failDelete = false } = {}) {
  const store = Object.fromEntries(Object.entries(lines).map(([id, list]) => [id, [...list]]));

  return {
    fetchWorkspaces: vi.fn(async () => workspaces),
    createWorkspace: vi.fn(async ({ name }) => ({ id: 'new-1', name })),
    selectWorkspace: vi.fn(async () => undefined),
    fetchWorkspaceEditorState: vi.fn(async (id) => ({ id, lines: store[id] ?? [] })),
    deleteLine: vi.fn(async (id, { lineId }) => {
      if (failDelete) {
        throw new Error('server error');
      }
      const before = store[id].length;
      const gone = new Set([lineId, ...(removesWith[lineId] ?? [])]);
      store[id] = store[id].filter((line) => !gone.has(line.id));
      if (store[id].length === before) {
        throw new Error('line not found');
      }
    }),
    store,
  };
}

const PRACTICE = { id: 'w2', name: PRACTICE_WORKSPACE_NAME };

describe('실습 시작', () => {
  it('실습 작업 공간이 없으면 새로 만들어 선택한다', async () => {
    // given
    const api = fakeApi({ workspaces: [{ id: 'w1', name: 'My design' }] });

    // when
    const result = await startPractice(api);

    // then
    expect(api.createWorkspace).toHaveBeenCalledWith({ name: PRACTICE_WORKSPACE_NAME });
    expect(api.selectWorkspace).toHaveBeenCalledWith('new-1');
    expect(result).toEqual({ workspaceId: 'new-1', created: true });
  });

  it('실습 작업 공간이 이미 있으면 새로 만들지 않고 줄을 모두 지운 뒤 선택한다', async () => {
    // given
    const api = fakeApi({
      workspaces: [PRACTICE],
      lines: { w2: [
        { id: 'l1', sortKey: 0, text: 'Entity Student' },
        { id: 'l2', sortKey: 10, text: 'id INT PK' },
        { id: 'l3', sortKey: 20, text: '' },
      ] },
    });

    // when
    const result = await startPractice(api);

    // then
    expect(api.createWorkspace).not.toHaveBeenCalled();
    expect(api.store.w2.filter((line) => line.text)).toEqual([]);
    expect(api.selectWorkspace).toHaveBeenCalledWith('w2');
    expect(result).toEqual({ workspaceId: 'w2', created: false });
  });

  it('줄은 아래부터 지우고 빈 줄은 지우지 않는다', async () => {
    // given
    const api = fakeApi({
      workspaces: [PRACTICE],
      lines: { w2: [
        { id: 'l2', sortKey: 10, text: 'id INT PK' },
        { id: 'l1', sortKey: 0, text: 'Entity Student' },
        { id: 'l3', sortKey: 20, text: '' },
      ] },
    });

    // when
    await startPractice(api);

    // then
    expect(api.deleteLine.mock.calls.map(([, request]) => request.lineId)).toEqual(['l2', 'l1']);
    expect(api.store.w2).toEqual([{ id: 'l3', sortKey: 20, text: '' }]);
  });

  it('딸린 줄이 함께 지워져 일부 삭제가 실패해도 모두 비워졌으면 시작한다', async () => {
    // given
    const api = fakeApi({
      workspaces: [PRACTICE],
      lines: { w2: [
        { id: 'l1', sortKey: 0, text: 'Relation Enroll [Student MANY TOTAL] -- [Course MANY PARTIAL]' },
        { id: 'l2', sortKey: 10, text: 'grade VARCHAR' },
        { id: 'l3', sortKey: 20, text: 'Entity Professor' },
      ] },
      removesWith: { l3: ['l1', 'l2'] },
    });

    // when
    const result = await startPractice(api);

    // then
    expect(api.store.w2).toEqual([]);
    expect(result.created).toBe(false);
  });

  it('지운 뒤에도 줄이 남으면 선택하지 않고 실패한다', async () => {
    // given
    const api = fakeApi({
      workspaces: [PRACTICE],
      lines: { w2: [{ id: 'l1', sortKey: 0, text: 'Entity Student' }] },
      failDelete: true,
    });

    // when
    const attempt = startPractice(api);

    // then
    await expect(attempt).rejects.toThrow('The practice workspace could not be cleared');
    expect(api.selectWorkspace).not.toHaveBeenCalled();
  });

  it('이름이 조금이라도 다른 작업 공간은 실습 작업 공간으로 보지 않는다', async () => {
    // given
    const api = fakeApi({ workspaces: [{ id: 'w1', name: 'tutorial - practice' }] });

    // when
    const result = await startPractice(api);

    // then
    expect(result.created).toBe(true);
  });

  it('작업 공간 목록을 불러오지 못하면 아무것도 만들지 않고 실패한다', async () => {
    // given
    const api = fakeApi();
    api.fetchWorkspaces.mockRejectedValueOnce(new Error('network'));

    // when
    const attempt = startPractice(api);

    // then
    await expect(attempt).rejects.toThrow('network');
    expect(api.createWorkspace).not.toHaveBeenCalled();
  });
});

describe('편집기에서 실습 바로 시작', () => {
  it('주소에 practice=start가 있을 때만 실습 준비를 요청한 것으로 본다', () => {
    // given
    const searches = ['?practice=start', '?practice=1', ''];

    // when
    const requested = searches.map(isPracticeStartRequested);

    // then
    expect(requested).toEqual([true, false, false]);
  });

  it('실습 작업 공간을 준비하면 주소를 실습 안내 주소로 바꾼다', async () => {
    // given
    const api = fakeApi();
    const history = { replaceState: vi.fn() };

    // when
    const prepared = await prepareEditorPractice(api, history);

    // then
    expect(prepared).toBe(true);
    expect(api.selectWorkspace).toHaveBeenCalledWith('new-1');
    expect(history.replaceState).toHaveBeenCalledWith(null, '', PRACTICE_EDITOR_URL);
  });

  it('준비에 실패하면 주소를 바꾸지 않고 실패를 알린다', async () => {
    // given
    const api = fakeApi();
    api.fetchWorkspaces.mockRejectedValue(new Error('network'));
    const history = { replaceState: vi.fn() };

    // when
    const prepared = await prepareEditorPractice(api, history);

    // then
    expect(prepared).toBe(false);
    expect(history.replaceState).not.toHaveBeenCalled();
  });
});

describe('실습 작업 공간 판단', () => {
  it('실습을 시작한 작업 공간이면 실습을 켠다', () => {
    // given
    const practiceWorkspaceId = 7;

    // when
    const result = isPracticeWorkspace(practiceWorkspaceId, '7');

    // then
    expect(result).toBe(true);
  });

  it('다른 작업 공간으로 옮기면 실습을 켜지 않는다', () => {
    // given
    const practiceWorkspaceId = 7;

    // when
    const result = isPracticeWorkspace(practiceWorkspaceId, 8);

    // then
    expect(result).toBe(false);
  });

  it('실습 주소로 열지 않았으면 어느 작업 공간에서도 실습을 켜지 않는다', () => {
    // given
    const practiceWorkspaceId = null;

    // when
    const result = isPracticeWorkspace(practiceWorkspaceId, 7);

    // then
    expect(result).toBe(false);
  });
});
