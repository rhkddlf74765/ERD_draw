import { requestJson } from './httpClient.js';

export async function fetchSqlDialects(options = {}) {
  const payload = await requestJson('/api/sql/dialects', {
    signal: options.signal,
  });

  if (!Array.isArray(payload)) {
    return [];
  }

  return payload
    .filter((dialect) => dialect != null)
    .map((dialect) => String(dialect));
}
