import { normalizeLinesDto } from './lineAdapter.js';

export function normalizeWorkspace(rawWorkspace) {
  const source = rawWorkspace && typeof rawWorkspace === 'object' ? rawWorkspace : {};

  return {
    id: source.id,
    name: String(source.name ?? 'Untitled Workspace'),
    selected: source.selected === true,
    sqlDialect: String(source.sqlDialect ?? 'MYSQL'),
    createdAt: source.createdAt ?? null,
    updatedAt: source.updatedAt ?? null,
    lines: normalizeLinesDto(source.lines),
    lineMappings: normalizeLineMappings(source.lineMappings),
    erdDiagram: normalizeDiagramView(source.erdDiagram),
    relationalDiagram: normalizeDiagramView(source.relationalDiagram),
  };
}

export function normalizeWorkspaces(rawWorkspaces) {
  if (!Array.isArray(rawWorkspaces)) {
    return [];
  }

  return rawWorkspaces.map(normalizeWorkspace);
}

function normalizeLineMappings(lineMappings) {
  if (!Array.isArray(lineMappings)) {
    return [];
  }

  return lineMappings.filter((mapping) => mapping && typeof mapping === 'object');
}

function normalizeDiagramView(diagram) {
  if (!diagram || typeof diagram !== 'object') {
    return null;
  }

  const diagramData = diagram.diagramData && typeof diagram.diagramData === 'object'
    ? diagram.diagramData
    : diagram;

  return {
    ...diagram,
    diagramData: {
      nodes: Array.isArray(diagramData.nodes) ? diagramData.nodes : [],
      edges: Array.isArray(diagramData.edges) ? diagramData.edges : [],
      viewport: normalizeViewport(diagramData.viewport ?? diagram.viewport),
    },
  };
}

function normalizeViewport(viewport) {
  const source = viewport && typeof viewport === 'object' ? viewport : {};

  return {
    x: normalizeFiniteNumber(source.x, 0),
    y: normalizeFiniteNumber(source.y, 0),
    width: normalizePositiveNumber(source.width, 960),
    height: normalizePositiveNumber(source.height, 540),
  };
}

function normalizeFiniteNumber(value, fallback) {
  const number = Number(value);
  return Number.isFinite(number) ? number : fallback;
}

function normalizePositiveNumber(value, fallback) {
  const number = Number(value);
  return Number.isFinite(number) && number > 0 ? number : fallback;
}
