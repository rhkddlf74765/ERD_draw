import { createEmptyDiagram } from './erdDiagram.js';

export function applyDiagramStructureChanged(currentDiagram, structureChanged) {
  const source = structureChanged && typeof structureChanged === 'object'
    ? structureChanged
    : {};

  return applyPatch(currentDiagram, {
    nodes: [
      ...normalizeArray(source.addedNodes),
      ...normalizeArray(source.changedNodes),
    ],
    edges: [
      ...normalizeArray(source.connectedEdges),
      ...normalizeArray(source.changedEdges),
    ],
    removedNodeIds: source.removedNodeIds,
    removedEdgeIds: source.disconnectedEdgeIds,
  });
}

export function applyPatch(currentErd, delta = {}, removedNodeIds = []) {
  const current = normalizeDiagram(currentErd);
  const patch = normalizePatch(delta, removedNodeIds);

  const removedNodeIdSet = toIdSet(patch.removedNodeIds);
  const removedEdgeIdSet = toIdSet(patch.removedEdgeIds);

  const currentNodes = current.nodes.filter((node) => !removedNodeIdSet.has(node.id));
  const deltaNodes = patch.nodes.filter((node) => !removedNodeIdSet.has(node.id));
  const nextNodes = mergeNodes(currentNodes, deltaNodes);

  const nextNodeIdSet = new Set(nextNodes.map((node) => node.id));

  const currentEdges = current.edges.filter((edge) => (
    !removedEdgeIdSet.has(edge.id) &&
    !removedNodeIdSet.has(edge.from) &&
    !removedNodeIdSet.has(edge.to) &&
    nextNodeIdSet.has(edge.from) &&
    nextNodeIdSet.has(edge.to)
  ));

  const deltaEdges = patch.edges.filter((edge) => (
    !removedEdgeIdSet.has(edge.id) &&
    !removedNodeIdSet.has(edge.from) &&
    !removedNodeIdSet.has(edge.to) &&
    nextNodeIdSet.has(edge.from) &&
    nextNodeIdSet.has(edge.to)
  ));

  return {
    ...current,
    nodes: nextNodes,
    edges: mergeEdges(currentEdges, deltaEdges),
  };
}

export function mergeNodes(currentNodes, deltaNodes) {
  return mergeById(currentNodes, deltaNodes, hasValidId);
}

export function mergeEdges(currentEdges, deltaEdges) {
  return mergeById(currentEdges, deltaEdges, hasValidEdge);
}

function mergeById(currentItems, deltaItems, isValid) {
  const safeCurrentItems = normalizeArray(currentItems).filter(isValid);
  const safeDeltaItems = normalizeArray(deltaItems).filter(isValid);

  if (safeDeltaItems.length === 0) {
    return safeCurrentItems;
  }

  const deltaEdgeMap = new Map();

  for (let index = 0; index < safeDeltaItems.length; index += 1) {
    const item = safeDeltaItems[index];
    deltaEdgeMap.set(item.id, item);
  }

  const currentEdgeIdSet = new Set();
  const mergedEdges = [];

  for (let index = 0; index < safeCurrentItems.length; index += 1) {
    const item = safeCurrentItems[index];

    currentEdgeIdSet.add(item.id);

    const deltaEdge = deltaEdgeMap.get(item.id);
    mergedEdges.push(deltaEdge ? { ...item, ...deltaEdge } : item);
  }

  for (let index = 0; index < safeDeltaItems.length; index += 1) {
    const item = safeDeltaItems[index];

    if (!currentEdgeIdSet.has(item.id)) {
      currentEdgeIdSet.add(item.id);
      mergedEdges.push({ ...item });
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
    viewport: value.viewport,
  };
}

function normalizePatch(delta, legacyRemovedNodeIds) {
  const source = delta && typeof delta === 'object' ? delta : {};

  return {
    nodes: normalizeArray(source.nodes),
    edges: normalizeArray(source.edges),
    removedNodeIds: Array.isArray(source.removedNodeIds)
      ? source.removedNodeIds
      : legacyRemovedNodeIds,
    removedEdgeIds: source.removedEdgeIds,
  };
}

function normalizeArray(value) {
  return Array.isArray(value)
    ? value.filter((item) => item && typeof item === 'object')
    : [];
}

function toIdSet(value) {
  return new Set(
    (Array.isArray(value) ? value : [])
      .filter((id) => id != null)
      .map(String),
  );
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
