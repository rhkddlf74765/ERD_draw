import { createEmptyDiagram } from './erdDiagram.js';

export function applyPatch(currentErd, delta, removedNodeIds = []) {
  const current = normalizeDiagram(currentErd);
  const patch = normalizeDiagram(delta);
  const removedIdSet = new Set(Array.isArray(removedNodeIds) ? removedNodeIds : []);

  const currentNodes = current.nodes.filter((node) => !removedIdSet.has(node.id));
  const deltaNodes = patch.nodes.filter((node) => !removedIdSet.has(node.id));
  const nextNodes = mergeNodes(currentNodes, deltaNodes);

  const nextNodeIdSet = new Set(nextNodes.map((node) => node.id));

  const currentEdges = current.edges.filter((edge) => (
    !removedIdSet.has(edge.from) &&
    !removedIdSet.has(edge.to) &&
    nextNodeIdSet.has(edge.from) &&
    nextNodeIdSet.has(edge.to)
  ));

  const deltaEdges = patch.edges.filter((edge) => (
    !removedIdSet.has(edge.from) &&
    !removedIdSet.has(edge.to) &&
    nextNodeIdSet.has(edge.from) &&
    nextNodeIdSet.has(edge.to)
  ));

  return {
    nodes: nextNodes,
    edges: mergeEdges(currentEdges, deltaEdges),
  };
}

export function mergeNodes(currentNodes, deltaNodes) {
  const safeCurrentNodes = Array.isArray(currentNodes) ? currentNodes : [];
  const safeDeltaNodes = Array.isArray(deltaNodes) ? deltaNodes : [];
  const deltaNodeMap = new Map();

  for (let index = 0; index < safeDeltaNodes.length; index += 1) {
    const node = safeDeltaNodes[index];
    if (hasValidId(node)) {
      deltaNodeMap.set(node.id, node);
    }
  }

  const currentNodeIdSet = new Set();
  const mergedNodes = [];

  for (let index = 0; index < safeCurrentNodes.length; index += 1) {
    const node = safeCurrentNodes[index];

    if (!hasValidId(node)) {
      continue;
    }

    currentNodeIdSet.add(node.id);

    const deltaNode = deltaNodeMap.get(node.id);
    mergedNodes.push(deltaNode ? { ...node, ...deltaNode } : node);
  }

  for (let index = 0; index < safeDeltaNodes.length; index += 1) {
    const node = safeDeltaNodes[index];

    if (hasValidId(node) && !currentNodeIdSet.has(node.id)) {
      currentNodeIdSet.add(node.id);
      mergedNodes.push({ ...node });
    }
  }

  return mergedNodes;
}

export function mergeEdges(currentEdges, deltaEdges) {
  const safeCurrentEdges = Array.isArray(currentEdges) ? currentEdges : [];
  const safeDeltaEdges = Array.isArray(deltaEdges) ? deltaEdges : [];
  const deltaEdgeMap = new Map();

  for (let index = 0; index < safeDeltaEdges.length; index += 1) {
    const edge = safeDeltaEdges[index];
    if (hasValidEdge(edge)) {
      deltaEdgeMap.set(edge.id, edge);
    }
  }

  const currentEdgeIdSet = new Set();
  const mergedEdges = [];

  for (let index = 0; index < safeCurrentEdges.length; index += 1) {
    const edge = safeCurrentEdges[index];

    if (!hasValidEdge(edge)) {
      continue;
    }

    currentEdgeIdSet.add(edge.id);

    const deltaEdge = deltaEdgeMap.get(edge.id);
    mergedEdges.push(deltaEdge ? { ...edge, ...deltaEdge } : edge);
  }

  for (let index = 0; index < safeDeltaEdges.length; index += 1) {
    const edge = safeDeltaEdges[index];

    if (hasValidEdge(edge) && !currentEdgeIdSet.has(edge.id)) {
      currentEdgeIdSet.add(edge.id);
      mergedEdges.push({ ...edge });
    }
  }

  return mergedEdges;
}

function normalizeDiagram(value) {
  if (!value || typeof value !== 'object') {
    return createEmptyDiagram();
  }

  return {
    nodes: Array.isArray(value.nodes)
      ? value.nodes.filter((node) => node && typeof node === 'object')
      : [],
    edges: Array.isArray(value.edges)
      ? value.edges.filter((edge) => edge && typeof edge === 'object')
      : [],
  };
}

function hasValidId(value) {
  return (
    value &&
    typeof value.id === 'string' &&
    value.id.trim().length > 0
  );
}

function hasValidEdge(edge) {
  return (
    hasValidId(edge) &&
    typeof edge.from === 'string' &&
    edge.from.trim().length > 0 &&
    typeof edge.to === 'string' &&
    edge.to.trim().length > 0
  );
}
