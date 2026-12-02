import { describe, expect, it, vi } from 'vitest';
import {
  LIBRARY_EXAMPLE_LINES,
  LIBRARY_EXAMPLE_NAME,
  startLibraryExample,
} from '../libraryExample.js';

function createApi({ workspaces = [], failAtLine = null } = {}) {
  let nextLineId = 100;

  return {
    fetchWorkspaces: vi.fn(async () => workspaces),
    createWorkspace: vi.fn(async ({ name }) => ({ id: 7, name })),
    fetchWorkspaceEditorState: vi.fn(async () => ({ lines: [{ id: 'line-1' }] })),
    upsertLine: vi.fn(async (_workspaceId, request) => {
      if (request.lineNumber === failAtLine) {
        throw new Error('parse error');
      }
      nextLineId += 1;
      return { lineResult: { nextBlankLine: { lineId: `line-${nextLineId}` } } };
    }),
    selectWorkspace: vi.fn(async () => ({})),
  };
}

describe('튜토리얼 도서관 예제 시작', () => {
  it('예제가 없으면 작업 공간을 만들고 예제 줄을 위에서부터 순서대로 입력한 뒤 선택한다', async () => {
    // given
    const api = createApi();

    // when
    const result = await startLibraryExample(api);

    // then
    expect(result).toEqual({ workspaceId: 7, created: true });
    expect(api.createWorkspace).toHaveBeenCalledWith({ name: LIBRARY_EXAMPLE_NAME });
    const contents = api.upsertLine.mock.calls.map(([, request]) => request.content);
    expect(contents).toEqual([...LIBRARY_EXAMPLE_LINES]);
    expect(api.selectWorkspace).toHaveBeenCalledWith(7);
  });

  it('각 줄은 직전 응답이 돌려준 빈 줄에 쓴다', async () => {
    // given
    const api = createApi();

    // when
    await startLibraryExample(api);

    // then
    const lineIds = api.upsertLine.mock.calls.map(([, request]) => request.lineId);
    expect(lineIds.slice(0, 3)).toEqual(['line-1', 'line-101', 'line-102']);
  });

  it('같은 이름의 예제가 이미 있으면 새로 만들지 않고 그 작업 공간을 선택한다', async () => {
    // given
    const api = createApi({ workspaces: [{ id: 3, name: LIBRARY_EXAMPLE_NAME }] });

    // when
    const result = await startLibraryExample(api);

    // then
    expect(result).toEqual({ workspaceId: 3, created: false });
    expect(api.createWorkspace).not.toHaveBeenCalled();
    expect(api.upsertLine).not.toHaveBeenCalled();
    expect(api.selectWorkspace).toHaveBeenCalledWith(3);
  });

  it('줄 입력이 중간에 실패하면 작업 공간을 선택하지 않고 오류를 그대로 알린다', async () => {
    // given
    const api = createApi({ failAtLine: 3 });

    // when & then
    await expect(startLibraryExample(api)).rejects.toThrow('parse error');
    expect(api.selectWorkspace).not.toHaveBeenCalled();
  });
});
