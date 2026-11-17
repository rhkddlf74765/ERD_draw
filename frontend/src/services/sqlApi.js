import { requestJson } from './httpClient.js';
import { normalizeSqlResponse } from './adapters/sqlAdapter.js';

export async function generateSql(workspaceId, options = {}) {
  const payload = await requestJson(`/api/workspaces/${encodeURIComponent(workspaceId)}/sql`, {
    method: 'POST',
    signal: options.signal,
  });

  return normalizeSqlResponse(payload);
}
