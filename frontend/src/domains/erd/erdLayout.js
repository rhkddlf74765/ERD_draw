import { createEmptyDiagram } from './erdDiagram.js';

const DEFAULT_OPTIONS = {
  startX: 80,
  startY: 80,
  columnGap: 220,
  rowGap: 140,
  columns: 4,
};

export function calculateAutoLayout(erdData, options = {}) {
  if (!erdData || typeof erdData !== 'object') {
    return createEmptyDiagram();
  }

  const nodes = Array.isArray(erdData.nodes) ? erdData.nodes : [];
  const edges = Array.isArray(erdData.edges) ? erdData.edges : [];
  const layoutOptions = normalizeLayoutOptions({
    ...DEFAULT_OPTIONS,
    ...options,
  });
  let nextSlotIndex = 0;

  return {
    ...erdData,
    nodes: nodes.map((node) => {
      if (!node || typeof node !== 'object') {
        return node;
      }

      if (hasFinitePosition(node)) {
        return node;
      }

      const column = nextSlotIndex % layoutOptions.columns;
      const row = Math.floor(nextSlotIndex / layoutOptions.columns);
      nextSlotIndex += 1;

      return {
        ...node,
        x: layoutOptions.startX + column * layoutOptions.columnGap,
        y: layoutOptions.startY + row * layoutOptions.rowGap,
      };
    }),
    edges,
  };
}

export function updateNodePosition(erdData, nodeId, newX, newY) {
  if (!erdData || !Array.isArray(erdData.nodes)) {
    return erdData;
  }

  const x = Number(newX);
  const y = Number(newY);

  if (!Number.isFinite(x) || !Number.isFinite(y)) {
    return erdData;
  }

  const targetIndex = erdData.nodes.findIndex((node) => node?.id === nodeId);

  if (targetIndex < 0) {
    return erdData;
  }

  const targetNode = erdData.nodes[targetIndex];

  if (targetNode.x === x && targetNode.y === y) {
    return erdData;
  }

  return {
    ...erdData,
    nodes: erdData.nodes.map((node, index) => (
      index === targetIndex
        ? { ...node, x, y }
        : node
    )),
    edges: erdData.edges,
  };
}

function hasFinitePosition(node) {
  return Number.isFinite(Number(node?.x)) && Number.isFinite(Number(node?.y));
}

function normalizeLayoutOptions(options) {
  return {
    startX: normalizeNumber(options.startX, DEFAULT_OPTIONS.startX),
    startY: normalizeNumber(options.startY, DEFAULT_OPTIONS.startY),
    columnGap: normalizeNumber(options.columnGap, DEFAULT_OPTIONS.columnGap),
    rowGap: normalizeNumber(options.rowGap, DEFAULT_OPTIONS.rowGap),
    columns: Math.max(1, Math.floor(normalizeNumber(options.columns, DEFAULT_OPTIONS.columns))),
  };
}

function normalizeNumber(value, fallback) {
  const normalized = Number(value);
  return Number.isFinite(normalized) ? normalized : fallback;
}
