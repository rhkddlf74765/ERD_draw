import { requestJson } from './httpClient.js';

export function saveErdDiagram(workspaceId, diagram, options = {}) {
  return requestJson(`/api/workspaces/${encodeURIComponent(workspaceId)}/diagrams/erd`, {
    method: 'PUT',
    body: diagram,
    signal: options.signal,
  });
}

export function updateErdNodePosition(workspaceId, nodeId, position, options = {}) {
  return requestJson(
    `/api/workspaces/${encodeURIComponent(workspaceId)}/diagrams/erd/nodes/${encodeURIComponent(nodeId)}/position`,
    {
      method: 'PATCH',
      body: {
        x: position.x,
        y: position.y,
      },
      signal: options.signal,
    },
  );
}

export function saveErdCanvasViewport(workspaceId, viewport, options = {}) {
  return requestJson(`/api/workspaces/${encodeURIComponent(workspaceId)}/diagrams/erd/canvas/viewport`, {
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
