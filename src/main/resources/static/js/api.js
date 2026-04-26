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
    throw new Error(data?.message || '서버 요청에 실패했습니다.');
  }
  return data;
}

export function createLine({ workspaceId, lineNumber, content, displayMode, executionPolicy }) {
  return request(`/api/workspaces/${encodeURIComponent(workspaceId)}/lines`, {
    method: 'POST',
    body: { lineNumber, content, displayMode, executionPolicy },
  });
}

export function patchLine({ workspaceId, lineNumber, content, displayMode, executionPolicy }) {
  return request(`/api/workspaces/${encodeURIComponent(workspaceId)}/lines/${lineNumber}`, {
    method: 'PATCH',
    body: { lineNumber, content, displayMode, executionPolicy },
  });
}

export function deleteLine({ workspaceId, lineNumber, displayMode, executionPolicy }) {
  const query = new URLSearchParams({ displayMode, executionPolicy });
  return request(`/api/workspaces/${encodeURIComponent(workspaceId)}/lines/${lineNumber}?${query.toString()}`, {
    method: 'DELETE',
  });
}

export function drawDiagram({ workspaceId, displayMode }) {
  return request(`/api/workspaces/${encodeURIComponent(workspaceId)}/draw`, {
    method: 'POST',
    body: {
      displayMode,
      executionPolicy: 'MANUAL',
    },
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
