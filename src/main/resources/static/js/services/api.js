const API_BASE = '';

async function request(path, { method = 'GET', body } = {}) {
  const response = await fetch(API_BASE + path, {
    method,
    credentials: 'include',
    headers: body ? { 'Content-Type': 'application/json' } : undefined,
    body: body ? JSON.stringify(body) : undefined,
  });

  const data = await response.json().catch(() => null);
  if (!response.ok) {
    throw new Error(data?.message || 'Server request failed.');
  }
  return data;
}

export function createLine({ workspaceId, lineNumber, content, displayMode }) {
  return request(`/api/workspaces/${encodeURIComponent(workspaceId)}/lines`, {
    method: 'POST',
    body: { lineNumber, content, displayMode },
  });
}

export function deleteLine({ workspaceId, lineNumber, displayMode }) {
  const query = new URLSearchParams({ displayMode });
  return request(`/api/workspaces/${encodeURIComponent(workspaceId)}/lines/${lineNumber}?${query.toString()}`, {
    method: 'DELETE',
  });
}

export function insertLineSlot({ workspaceId, lineNumber, displayMode }) {
  const query = new URLSearchParams({ displayMode });
  return request(`/api/workspaces/${encodeURIComponent(workspaceId)}/lines/${lineNumber}/insert?${query.toString()}`, {
    method: 'POST',
  });
}

export function fetchWorkspaces() {
  return request('/api/workspaces');
}

export function createWorkspace(body) {
  return request('/api/workspaces', {
    method: 'POST',
    body,
  });
}

export function updateWorkspace(workspaceId, body) {
  return request(`/api/workspaces/${encodeURIComponent(workspaceId)}`, {
    method: 'PUT',
    body,
  });
}

export function saveWorkspaceDiagram({ workspaceId, diagramType, nodes, edges }) {
  return request(`/api/workspaces/${encodeURIComponent(workspaceId)}/diagrams/${encodeURIComponent(diagramType)}`, {
    method: 'PUT',
    body: {
      nodes: Array.isArray(nodes) ? nodes : [],
      edges: Array.isArray(edges) ? edges : [],
    },
  });
}

export function deleteWorkspace(workspaceId) {
  return request(`/api/workspaces/${encodeURIComponent(workspaceId)}`, {
    method: 'DELETE',
  });
}

export function selectWorkspace(workspaceId) {
  return request(`/api/workspaces/${encodeURIComponent(workspaceId)}/select`, {
    method: 'POST',
    body: {},
  });
}
