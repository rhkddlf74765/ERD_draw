import { normalizeRelationalDiagram } from '../../domains/relational/relationalDiagram.js';

export function normalizeRelationalDiagramResponse(payload) {
  return normalizeRelationalDiagram(payload);
}
