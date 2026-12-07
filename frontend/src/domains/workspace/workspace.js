const DEFAULT_WORKSPACE_NAME = 'Untitled Workspace';
// 방언 기본값은 서버가 정한다. 값이 없으면 비워 두고 화면에서 지어내지 않는다
const DEFAULT_SQL_DIALECT = '';

export function createWorkspace(raw = {}) {
  const source = raw && typeof raw === 'object' ? raw : {};

  if (isNormalizedWorkspace(source)) {
    return {
      ...source,
      settings: source.settings,
      editorState: source.editorState,
      erdState: source.erdState,
    };
  }

  const detailsLoaded = hasDetails(source);

  return {
    id: source.id,
    name: normalizeName(source.name),
    selected: Boolean(source.selected),
    sqlDialect: normalizeSqlDialect(source.sqlDialect),
    isLoaded: Boolean(source.isLoaded) || detailsLoaded,
    settings: normalizeSettings(source.settings),
    editorState: source.editorState ?? (detailsLoaded ? createEditorState(source) : null),
    erdState: source.erdState ?? (detailsLoaded ? createErdState(source) : null),
  };
}

export function isFetchRequired(workspace) {
  return !workspace || workspace.isLoaded !== true;
}

export function loadDetails(workspace, details = {}) {
  const base = isNormalizedWorkspace(workspace)
    ? workspace
    : createWorkspace(workspace);
  const source = details && typeof details === 'object' ? details : {};

  return {
    ...base,
    isLoaded: true,
    editorState: source.editorState ?? createEditorState(source),
    erdState: source.erdState ?? createErdState(source),
  };
}

export function toggleSelect(workspace, selected) {
  if (!workspace || typeof workspace !== 'object') {
    return createWorkspace({ selected });
  }

  const nextSelected = Boolean(selected);

  if (workspace.selected === nextSelected) {
    return workspace;
  }

  return {
    ...workspace,
    selected: nextSelected,
    editorState: workspace.editorState,
    erdState: workspace.erdState,
  };
}

export function changeDialect(workspace, sqlDialect) {
  if (!workspace || typeof workspace !== 'object') {
    return createWorkspace({ sqlDialect });
  }

  const nextDialect = normalizeSqlDialect(sqlDialect);

  if (workspace.sqlDialect === nextDialect) {
    return workspace;
  }

  return {
    ...workspace,
    sqlDialect: nextDialect,
    editorState: workspace.editorState,
    erdState: workspace.erdState,
  };
}

/**
 * 설정 메뉴의 방언 선택지를 만든다. 고를 수 있는 방언은 서버가 준 목록뿐이다.
 * 저장된 방언이 그 목록에 없으면(예: 생성기가 구현되기 전에 저장된 MYSQL) 선택할 수 없는 항목으로 앞에 보여 주어,
 * 사용자가 현재 값을 확인하고 지원하는 방언으로 바꿀 수 있게 한다.
 *
 * @param {string[]} supportedDialects 서버가 준 지원 방언 목록
 * @param {string} currentDialect 작업 공간에 저장된 방언
 * @returns {{ value: string, label: string, disabled: boolean }[]} 선택지
 */
export function resolveDialectChoices(supportedDialects, currentDialect) {
  const supported = Array.isArray(supportedDialects) ? supportedDialects.map(String) : [];
  const choices = supported.map((dialect) => ({ value: dialect, label: dialect, disabled: false }));
  const current = String(currentDialect ?? '').trim();

  if (current && !supported.includes(current)) {
    choices.unshift({ value: current, label: `${current} (not supported)`, disabled: true });
  }

  return choices;
}

export function updateSettings(workspace, nextSettings) {
  if (!workspace || typeof workspace !== 'object') {
    return createWorkspace({ settings: nextSettings });
  }

  const patch = nextSettings && typeof nextSettings === 'object' ? nextSettings : {};

  return {
    ...workspace,
    settings: {
      ...(workspace.settings && typeof workspace.settings === 'object' ? workspace.settings : {}),
      ...patch,
    },
    editorState: workspace.editorState,
    erdState: workspace.erdState,
  };
}

function isNormalizedWorkspace(value) {
  return (
    value &&
    typeof value === 'object' &&
    'id' in value &&
    'name' in value &&
    'selected' in value &&
    'sqlDialect' in value &&
    'isLoaded' in value &&
    'settings' in value &&
    'editorState' in value &&
    'erdState' in value
  );
}

function normalizeName(name) {
  if (typeof name !== 'string') {
    return DEFAULT_WORKSPACE_NAME;
  }

  const trimmed = name.trim();
  return trimmed.length > 0 ? trimmed : DEFAULT_WORKSPACE_NAME;
}

function normalizeSqlDialect(sqlDialect) {
  if (typeof sqlDialect !== 'string') {
    return DEFAULT_SQL_DIALECT;
  }

  const normalized = sqlDialect.trim().toUpperCase();
  return normalized.length > 0 ? normalized : DEFAULT_SQL_DIALECT;
}

function normalizeSettings(settings) {
  if (!settings || typeof settings !== 'object') {
    return {};
  }

  return {
    ...settings,
  };
}

function hasDetails(source) {
  return (
    Array.isArray(source.lines) ||
    Array.isArray(source.nodes) ||
    Array.isArray(source.edges) ||
    source.editorState != null ||
    source.erdState != null ||
    source.erdDiagram != null
  );
}

function createEditorState(source) {
  return {
    lines: Array.isArray(source.lines) ? source.lines : [],
    lineMappings: Array.isArray(source.lineMappings) ? source.lineMappings : [],
  };
}

function createErdState(source) {
  if (source.erdState && typeof source.erdState === 'object') {
    return source.erdState;
  }

  if (source.erdDiagram?.diagramData && typeof source.erdDiagram.diagramData === 'object') {
    return source.erdDiagram.diagramData;
  }

  return {
    nodes: Array.isArray(source.nodes) ? source.nodes : [],
    edges: Array.isArray(source.edges) ? source.edges : [],
  };
}
