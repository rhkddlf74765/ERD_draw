import { createEmptyRelationalDiagram, normalizeRelationalDiagram } from './relationalDiagram.js';

const DEFAULT_OPTIONS = {
  startX: 80,
  startY: 72,
  columnGap: 250,
  rowGap: 170,
  columns: 3,
};

export function calculateRelationalAutoLayout(diagram, options = {}) {
  if (!diagram || typeof diagram !== 'object') {
    return createEmptyRelationalDiagram();
  }

  const normalized = normalizeRelationalDiagram(diagram);
  const layoutOptions = normalizeOptions({
    ...DEFAULT_OPTIONS,
    ...options,
  });

  let nextSlotIndex = 0;

  return {
    ...normalized,
    nodes: normalized.nodes.map((node) => {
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
  };
}

export function updateRelationalNodePosition(diagram, nodeId, newX, newY) {
  const normalized = normalizeRelationalDiagram(diagram);
  const x = Number(newX);
  const y = Number(newY);

  if (!Number.isFinite(x) || !Number.isFinite(y)) {
    return diagram;
  }

  const targetIndex = normalized.nodes.findIndex((node) => node.id === nodeId);

  if (targetIndex < 0) {
    return diagram;
  }

  const targetNode = normalized.nodes[targetIndex];

  if (targetNode.x === x && targetNode.y === y) {
    return diagram;
  }

  return {
    ...normalized,
    // 화면 위치(viewport)는 노드 이동과 관계없으므로 원래 객체를 그대로 둔다.
    // 정규화하며 새 객체를 만들면 캔버스가 화면 위치를 저장된 값으로 되돌려, 클릭할 때 화면이 튀었다
    viewport: diagram?.viewport ?? normalized.viewport,
    nodes: normalized.nodes.map((node, index) => (
      index === targetIndex
        ? { ...node, x, y }
        : node
    )),
  };
}

function hasFinitePosition(node) {
  return Number.isFinite(Number(node?.x)) && Number.isFinite(Number(node?.y));
}

function normalizeOptions(options) {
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
