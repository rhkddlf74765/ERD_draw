export function createEmptyDiagram() {
  return {
    nodes: [],
    edges: [],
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
