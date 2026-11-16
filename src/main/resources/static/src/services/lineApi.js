import { requestJson } from './httpClient.js';

export function upsertLine(workspaceId, request, options = {}) {
  return requestJson(`/api/workspaces/${encodeURIComponent(workspaceId)}/lines`, {
    method: 'POST',
    body: request,
    signal: options.signal,
  });
}

export function deleteLine(workspaceId, request, options = {}) {
  return requestJson(`/api/workspaces/${encodeURIComponent(workspaceId)}/lines`, {
    method: 'DELETE',
    body: request,
    signal: options.signal,
  });
}
