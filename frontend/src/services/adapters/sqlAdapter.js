import { normalizeSqlDocument } from '../../domains/sql/sqlDocument.js';

export function normalizeSqlResponse(payload) {
  return normalizeSqlDocument(payload);
}
