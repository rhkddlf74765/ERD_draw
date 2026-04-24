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

export function createLine({ userId, lineNumber, content, displayMode, executionPolicy }) {
  return request(`/api/users/${encodeURIComponent(userId)}/lines`, {
    method: 'POST',
    body: { lineNumber, content, displayMode, executionPolicy },
  });
}

export function patchLine({ userId, lineNumber, content, displayMode, executionPolicy }) {
  return request(`/api/users/${encodeURIComponent(userId)}/lines/${lineNumber}`, {
    method: 'PATCH',
    body: { lineNumber, content, displayMode, executionPolicy },
  });
}

export function deleteLine({ userId, lineNumber, displayMode, executionPolicy }) {
  const query = new URLSearchParams({ displayMode, executionPolicy });
  return request(`/api/users/${encodeURIComponent(userId)}/lines/${lineNumber}?${query.toString()}`, {
    method: 'DELETE',
  });
}

export function drawDiagram({ userId, displayMode }) {
  return request(`/api/users/${encodeURIComponent(userId)}/draw`, {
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
