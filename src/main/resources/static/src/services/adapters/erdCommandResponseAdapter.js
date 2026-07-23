import { createLineObject } from '../../domains/editor/line.js';
import { createEmptyDiagram } from '../../domains/erd/erdDiagram.js';

export function adaptErdCommandResponse(rawResponse) {
  const source = rawResponse && typeof rawResponse === 'object' ? rawResponse : {};
  const erdSource = resolveErdSource(source);

  return {
    lines: normalizeLines(source.lines),
    lineMappings: normalizeLineMappings(source.lineMappings),
    erdPatch: {
      nodes: normalizeArray(erdSource.nodes),
      edges: normalizeArray(erdSource.edges),
      removedNodeIds: normalizeIdArray(
        source.removedNodeIds ??
        source.removedDiagramNodeIds ??
        erdSource.removedNodeIds,
      ),
      removedEdgeIds: normalizeIdArray(
        source.removedEdgeIds ??
        source.removedDiagramEdgeIds ??
        erdSource.removedEdgeIds,
      ),
    },
  };
}

function normalizeLines(lines) {
  if (!Array.isArray(lines)) {
    return [];
  }

  const result = [];

  for (let index = 0; index < lines.length; index += 1) {
    const line = lines[index];
    const source = line && typeof line === 'object' ? line : {};

    result.push(createLineObject(
      source.id ?? source.lineId,
      source.sortKey ?? source.sortkey,
      source.text ?? source.content,
    ));
  }

  return result;
}

function normalizeLineMappings(lineMappings) {
  if (!lineMappings) {
    return {};
  }

  if (Array.isArray(lineMappings)) {
    const result = {};

    for (let index = 0; index < lineMappings.length; index += 1) {
      const mapping = lineMappings[index];

      if (!mapping || typeof mapping !== 'object') {
        continue;
      }

      const lineId = mapping.lineId ?? mapping.id;

      if (lineId == null) {
        continue;
      }

      result[String(lineId)] = mapping;
    }

    return result;
  }

  if (typeof lineMappings === 'object') {
    return lineMappings;
  }

  return {};
}

function resolveErdSource(source) {
  if (source.erdState && typeof source.erdState === 'object') {
    return source.erdState;
  }

  if (source.erdDiagram?.diagramData && typeof source.erdDiagram.diagramData === 'object') {
    return source.erdDiagram.diagramData;
  }

  if (source.diagram && typeof source.diagram === 'object') {
    return source.diagram;
  }

  return createEmptyDiagram();
}

function normalizeArray(value) {
  if (!Array.isArray(value)) {
    return [];
  }

  const result = [];

  for (let index = 0; index < value.length; index += 1) {
    const item = value[index];

    if (item && typeof item === 'object') {
      result.push(item);
    }
  }

  return result;
}

function normalizeIdArray(value) {
  if (!Array.isArray(value)) {
    return [];
  }

  const result = [];

  for (let index = 0; index < value.length; index += 1) {
    const id = value[index];

    if (id == null) {
      continue;
    }

    result.push(String(id));
  }

  return result;
}
