const DEFAULT_WORKSPACE_NAME = 'Untitled Workspace';
const DEFAULT_SQL_DIALECT = 'MYSQL';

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
