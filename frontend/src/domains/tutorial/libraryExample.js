// 튜토리얼의 "예제로 시작하기": 도서관 예제 작업 공간을 기존 API로 만든다.
// 줄 내용은 튜토리얼 화면(templates/tutorial.html)의 예제와 같아야 한다.

export const LIBRARY_EXAMPLE_NAME = 'Example - Library';

export const LIBRARY_EXAMPLE_LINES = Object.freeze([
  'Entity Member',
  'id INT PK',
  'name VARCHAR NOT NULL',
  'email VARCHAR UNIQUE NOT NULL',
  'COMPOSITE Address',
  'Address.city VARCHAR',
  'Address.street VARCHAR',
  'phones VARCHAR[]',
  'Entity Book',
  'isbn VARCHAR PK',
  'title VARCHAR NOT NULL',
  'pages INT DEFAULT 0',
  'Entity Author',
  'id INT PK',
  'name VARCHAR NOT NULL',
  'Relation Writes [Author MANY PARTIAL] -- [Book MANY TOTAL]',
  'Relation Borrows [Member ONE PARTIAL] -- [Book MANY PARTIAL]',
  'borrowedAt DATE',
]);

/**
 * 도서관 예제 작업 공간을 열 수 있게 준비하고, 선택된 작업 공간으로 만든다.
 * 같은 이름의 작업 공간이 이미 있으면 새로 만들지 않고 그것을 선택한다(버튼을 여러 번 눌러도 하나만 생긴다).
 * 없으면 만들고 예제 줄을 위에서부터 한 줄씩 입력한다. 속성은 바로 앞 엔티티 줄에 속하므로 순서가 중요하다.
 * 중간에 실패하면 예외를 그대로 던진다. 그때까지 입력된 줄은 작업 공간에 남는다.
 *
 * @param {object} api 작업 공간·줄 API (fetchWorkspaces, createWorkspace, fetchWorkspaceEditorState, upsertLine, selectWorkspace)
 * @returns {Promise<{workspaceId: *, created: boolean}>} 연 작업 공간 id와 새로 만들었는지 여부
 */
export async function startLibraryExample(api) {
  const workspaces = await api.fetchWorkspaces();
  const existing = workspaces.find((workspace) => workspace.name === LIBRARY_EXAMPLE_NAME);

  if (existing) {
    await api.selectWorkspace(existing.id);
    return { workspaceId: existing.id, created: false };
  }

  const workspace = await api.createWorkspace({ name: LIBRARY_EXAMPLE_NAME });
  const editorState = await api.fetchWorkspaceEditorState(workspace.id);
  let lineId = editorState.lines[0]?.id;

  if (!lineId) {
    throw new Error('The new workspace has no line to write into.');
  }

  for (let index = 0; index < LIBRARY_EXAMPLE_LINES.length; index += 1) {
    const response = await api.upsertLine(workspace.id, {
      lineId,
      lineNumber: index + 1,
      content: LIBRARY_EXAMPLE_LINES[index],
      indent: 0,
    });
    // 서버는 입력한 줄 아래에 빈 줄을 만들어 돌려준다. 다음 줄은 그 빈 줄에 쓴다
    lineId = response?.lineResult?.nextBlankLine?.lineId ?? response?.lineResult?.nextBlankLine?.id;

    if (!lineId && index < LIBRARY_EXAMPLE_LINES.length - 1) {
      throw new Error('The server did not return the next line.');
    }
  }

  await api.selectWorkspace(workspace.id);
  return { workspaceId: workspace.id, created: true };
}
