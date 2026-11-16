export function createEmptyDiagram() {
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

export function validateDiagram(erdData) {
  if (!erdData || typeof erdData !== 'object') {
    return false;
  }

  if (!Array.isArray(erdData.nodes) || !Array.isArray(erdData.edges)) {
    return false;
  }

  const hasValidNodes = erdData.nodes.every((node) => (
    node &&
    typeof node === 'object' &&
    typeof node.id === 'string' &&
    node.id.trim().length > 0
  ));

  if (!hasValidNodes) {
    return false;
  }

  const nodeIdSet = new Set(erdData.nodes.map((node) => node.id));

  return erdData.edges.every((edge) => (
    edge &&
    typeof edge === 'object' &&
    typeof edge.id === 'string' &&
    edge.id.trim().length > 0 &&
    typeof edge.from === 'string' &&
    edge.from.trim().length > 0 &&
    typeof edge.to === 'string' &&
    edge.to.trim().length > 0 &&
    nodeIdSet.has(edge.from) &&
    nodeIdSet.has(edge.to)
  ));
}

export function findNodeById(erdData, nodeId) {
  if (!erdData || !Array.isArray(erdData.nodes)) {
    return null;
  }

  return erdData.nodes.find((node) => node?.id === nodeId) ?? null;
}

export function applyNodeTypeStyle(erdData, nodeType, nextStyle) {
  if (!erdData || !Array.isArray(erdData.nodes) || !nextStyle || typeof nextStyle !== 'object') {
    return erdData;
  }

  const normalizedType = normalizeNodeType(nodeType);

  if (!normalizedType) {
    return erdData;
  }

  let changed = false;
  const nextNodes = erdData.nodes.map((node) => {
    if (normalizeNodeType(node?.type) !== normalizedType) {
      return node;
    }

    const mergedStyle = {
      ...(node.style ?? {}),
      ...nextStyle,
    };

    if (areStylesEquivalent(node.style, mergedStyle)) {
      return node;
    }

    changed = true;
    return {
      ...node,
      style: mergedStyle,
    };
  });

  if (!changed) {
    return erdData;
  }

  return {
    ...erdData,
    nodes: nextNodes,
  };
}

function normalizeNodeType(type) {
  if (type == null) {
    return '';
  }

  return String(type).trim().toUpperCase();
}

function areStylesEquivalent(currentStyle, nextStyle) {
  const current = currentStyle ?? {};
  const next = nextStyle ?? {};
  const keys = new Set([
    ...Object.keys(current),
    ...Object.keys(next),
  ]);

  for (const key of keys) {
    if (current[key] !== next[key]) {
      return false;
    }
  }

  return true;
}
