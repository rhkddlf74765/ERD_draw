import { requestJson } from './httpClient.js';
import {
  normalizeWorkspace,
  normalizeWorkspaces,
} from './adapters/workspaceAdapter.js';

export async function fetchWorkspaces(options = {}) {
  const payload = await requestJson('/api/workspaces', {
    signal: options.signal,
  });

  return normalizeWorkspaces(payload);
}

export async function createWorkspace(request, options = {}) {
  const payload = await requestJson('/api/workspaces', {
    method: 'POST',
    body: request,
    signal: options.signal,
  });

  return normalizeWorkspace(payload);
}

export async function updateWorkspace(workspaceId, request, options = {}) {
  const payload = await requestJson(`/api/workspaces/${encodeURIComponent(workspaceId)}`, {
    method: 'PUT',
    body: request,
    signal: options.signal,
  });

  return normalizeWorkspace(payload);
}

export async function selectWorkspace(workspaceId, options = {}) {
  const payload = await requestJson(`/api/workspaces/${encodeURIComponent(workspaceId)}/select`, {
    method: 'POST',
    signal: options.signal,
  });

  return normalizeWorkspace(payload);
}

export async function fetchWorkspaceEditorState(workspaceId, options = {}) {
  const payload = await requestJson(`/api/workspaces/${encodeURIComponent(workspaceId)}/editor-state`, {
    signal: options.signal,
  });

  return normalizeWorkspace(payload);
}

export function deleteWorkspace(workspaceId, options = {}) {
  return requestJson(`/api/workspaces/${encodeURIComponent(workspaceId)}`, {
    method: 'DELETE',
    signal: options.signal,
  });
}
