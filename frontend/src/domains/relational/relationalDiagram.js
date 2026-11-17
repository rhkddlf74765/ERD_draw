export function createEmptyRelationalDiagram() {
  return {
    nodes: [],
    edges: [],
    viewport: {
      x: 0,
      y: 0,
      width: 960,
      height: 540,
    },
  };
}

export function normalizeRelationalDiagram(diagram) {
  if (!diagram || typeof diagram !== 'object') {
    return createEmptyRelationalDiagram();
  }

  return {
    nodes: normalizeItems(diagram.nodes),
    edges: normalizeItems(diagram.edges),
    viewport: normalizeViewport(diagram.viewport),
  };
}

export function validateRelationalDiagram(diagram) {
  const normalized = normalizeRelationalDiagram(diagram);

  if (normalized.nodes.length === 0) {
    return false;
  }

  const nodeIds = new Set(normalized.nodes.map((node) => node.id));

  return normalized.edges.every((edge) => (
    typeof edge.from === 'string' &&
    typeof edge.to === 'string' &&
    nodeIds.has(edge.from) &&
    nodeIds.has(edge.to)
  ));
}

function normalizeItems(items) {
  if (!Array.isArray(items)) {
    return [];
  }

  return items
    .filter((item) => item && typeof item === 'object')
    .map((item) => ({
      ...item,
      id: String(item.id ?? ''),
    }))
    .filter((item) => item.id.trim().length > 0);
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
