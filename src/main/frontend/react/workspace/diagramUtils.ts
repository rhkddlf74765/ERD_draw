import type { DiagramData } from '../../types';

export function cloneDiagram(diagram: DiagramData): DiagramData {
  return {
    nodes: diagram.nodes.map((node) => ({ ...node })),
    edges: diagram.edges.map((edge) => ({ ...edge })),
  };
}

export function autoLayoutErd(diagram: DiagramData): DiagramData {
  const next = cloneDiagram(diagram);
  const nodes = next.nodes;
  const edges = next.edges;
  const nodeMap = new Map(nodes.map((node) => [node.id, node]));
  const attributeNodes = nodes.filter((node) => String(node.shape ?? '') === 'ELLIPSE');
  const coreNodes = nodes.filter((node) => String(node.shape ?? '') !== 'ELLIPSE');
  const coreNodeIds = new Set(coreNodes.map((node) => node.id));
  const coreEdges = edges.filter((edge) => coreNodeIds.has(edge.from) && coreNodeIds.has(edge.to));
  const layers = buildLayers(coreNodes.map((node) => node.id), coreEdges);

  layers.forEach((layer, layerIndex) => {
    layer.forEach((nodeId, rowIndex) => {
      const node = nodeMap.get(nodeId);
      if (!node) {
        return;
      }
      node.x = 60 + layerIndex * 240;
      node.y = 60 + rowIndex * 180;
    });
  });

  const attributesByOwner = new Map<string, typeof attributeNodes>();
  attributeNodes.forEach((node) => {
    const ownerEdge = edges.find((edge) => edge.to === node.id);
    if (!ownerEdge) {
      return;
    }
    const list = attributesByOwner.get(ownerEdge.from) ?? [];
    list.push(node);
    attributesByOwner.set(ownerEdge.from, list);
  });

  attributesByOwner.forEach((attributes, ownerId) => {
    const owner = nodeMap.get(ownerId);
    if (!owner) {
      return;
    }
    attributes.forEach((attributeNode, index) => {
      attributeNode.x = Number(owner.x ?? 0) - 20 + (index % 2) * 150;
      attributeNode.y = Number(owner.y ?? 0) + 120 + Math.floor(index / 2) * 90;
    });
  });

  return next;
}

export function autoLayoutRelational(diagram: DiagramData): DiagramData {
  const next = cloneDiagram(diagram);
  const layers = buildLayers(next.nodes.map((node) => node.id), next.edges);
  const nodeMap = new Map(next.nodes.map((node) => [node.id, node]));

  layers.forEach((layer, layerIndex) => {
    layer.forEach((nodeId, rowIndex) => {
      const node = nodeMap.get(nodeId);
      if (!node) {
        return;
      }
      node.x = 60 + layerIndex * 360;
      node.y = 60 + rowIndex * 240;
    });
  });

  return next;
}

function buildLayers(nodeIds: string[], edges: Array<{ from: string; to: string }>): string[][] {
  if (nodeIds.length === 0) {
    return [];
  }

  const outgoing = new Map<string, string[]>();
  const indegree = new Map<string, number>();
  nodeIds.forEach((nodeId) => {
    outgoing.set(nodeId, []);
    indegree.set(nodeId, 0);
  });

  edges.forEach((edge) => {
    if (!outgoing.has(edge.from) || !indegree.has(edge.to)) {
      return;
    }
    outgoing.get(edge.from)?.push(edge.to);
    indegree.set(edge.to, (indegree.get(edge.to) ?? 0) + 1);
  });

  const queue = nodeIds.filter((nodeId) => (indegree.get(nodeId) ?? 0) === 0);
  const ordered: string[] = [];
  while (queue.length > 0) {
    const current = queue.shift()!;
    ordered.push(current);
    for (const nextNode of outgoing.get(current) ?? []) {
      indegree.set(nextNode, (indegree.get(nextNode) ?? 0) - 1);
      if ((indegree.get(nextNode) ?? 0) === 0) {
        queue.push(nextNode);
      }
    }
  }

  const remaining = nodeIds.filter((nodeId) => !ordered.includes(nodeId));
  ordered.push(...remaining);

  const depth = new Map<string, number>();
  ordered.forEach((nodeId) => {
    const incoming = edges.filter((edge) => edge.to === nodeId).map((edge) => edge.from);
    const nextDepth = incoming.length === 0
      ? 0
      : Math.max(...incoming.map((from) => depth.get(from) ?? 0)) + 1;
    depth.set(nodeId, nextDepth);
  });

  const layers: string[][] = [];
  ordered.forEach((nodeId) => {
    const layerIndex = depth.get(nodeId) ?? 0;
    if (!layers[layerIndex]) {
      layers[layerIndex] = [];
    }
    layers[layerIndex].push(nodeId);
  });

  return layers.filter((layer) => layer.length > 0);
}
