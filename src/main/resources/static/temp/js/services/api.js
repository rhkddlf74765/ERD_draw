const API_BASE = '';

async function extractResponsePayload(response) {
  const contentType = response.headers.get('content-type') ?? '';

  if (contentType.includes('application/json')) {
    return response.json().catch(() => null);
  }

  const text = await response.text().catch(() => '');
  return text ? { message: text } : null;
}

async function request(path, { method = 'GET', body } = {}) {
  const response = await fetch(API_BASE + path, {
    method,
    credentials: 'include',
    headers: body ? { 'Content-Type': 'application/json' } : undefined,
    body: body ? JSON.stringify(body) : undefined,
  });

  const data = await extractResponsePayload(response);
  if (!response.ok) {
    throw new Error(data?.message || 'Server request failed.');
  }
  return data;
}

export function createLine({ workspaceId, lineId, lineNumber, content, indent }) {
  return request(`/api/workspaces/${encodeURIComponent(workspaceId)}/lines`, {
    method: 'POST',
    body: { lineId, lineNumber, content, indent },
  });
}

export function deleteLine({ workspaceId, lineId, lineNumber }) {
  return request(`/api/workspaces/${encodeURIComponent(workspaceId)}/lines/${encodeURIComponent(lineId ?? String(lineNumber))}`, {
    method: 'DELETE',
  });
}

export function drawRelationalModel(workspaceId) {
  return request(`/api/workspaces/${encodeURIComponent(workspaceId)}/draw-relational`, {
    method: 'POST',
    body: {},
  });
}

export function getSql(workspaceId) {
  return request(`/api/workspaces/${encodeURIComponent(workspaceId)}/sql`, {
    method: 'POST',
    body: {},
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
  return request(`/api/workspaces/${encodeURIComponent(workspaceId)}/diagrams`, {
    method: 'PUT',
    body: {
      diagramType,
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
