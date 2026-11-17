import { requestJson } from './httpClient.js';
import { normalizeRelationalDiagramResponse } from './adapters/relationalDiagramAdapter.js';

export async function generateRelationalDiagram(workspaceId, options = {}) {
  const payload = await requestJson(`/api/workspaces/${encodeURIComponent(workspaceId)}/diagrams/relational`, {
    method: 'POST',
    signal: options.signal,
  });

  return normalizeRelationalDiagramResponse(payload);
}

export function moveRelationalDiagramNode(workspaceId, nodeId, position, options = {}) {
  return requestJson(`/api/workspaces/${encodeURIComponent(workspaceId)}/diagrams/relational/nodes/${encodeURIComponent(nodeId)}/position`, {
    method: 'PATCH',
    body: {
      x: position.x,
      y: position.y,
    },
    signal: options.signal,
  });
}

export function saveRelationalDiagramLayout(workspaceId, diagram, options = {}) {
  const nodes = Array.isArray(diagram?.nodes) ? diagram.nodes : [];

  return Promise.all(nodes.map((node) => moveRelationalDiagramNode(
    workspaceId,
    node.id,
    { x: node.x, y: node.y },
    options,
  )));
}

export function saveRelationalCanvasViewport(workspaceId, viewport, options = {}) {
  return requestJson(`/api/workspaces/${encodeURIComponent(workspaceId)}/diagrams/relational/canvas/viewport`, {
    method: 'PATCH',
    body: {
      x: viewport.x,
      y: viewport.y,
      width: viewport.width,
      height: viewport.height,
    },
    signal: options.signal,
  });
}
