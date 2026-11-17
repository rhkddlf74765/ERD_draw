import { createEmptyDiagram } from '../../domains/erd/erdDiagram.js';
import {
  adaptLineCommandResult,
  normalizeLinesDto,
} from './lineAdapter.js';

export function adaptErdCommandResponse(rawResponse) {
  const source = rawResponse && typeof rawResponse === 'object' ? rawResponse : {};
  const erdSource = resolveErdSource(source);
  const diagramSource = resolveDiagramResult(source);
  const erdPatch = normalizeErdPatch(erdSource, diagramSource, source);

  return {
    lines: normalizeLinesDto(source.lines),
    lineMappings: normalizeLineMappings(source.lineMappings),
    lineCommand: adaptLineCommandResult(source.lineResult),
    erdPatch,
  };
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

function resolveDiagramResult(source) {
  if (source.diagramResult && typeof source.diagramResult === 'object') {
    return source.diagramResult;
  }

  return {};
}

function normalizeErdPatch(erdSource, diagramSource, responseSource) {
  const addedNodes = normalizeArray(diagramSource.addedNodes);
  const changedNodes = normalizeArray(diagramSource.changedNodes);
  const connectedEdges = normalizeArray(diagramSource.connectedEdges);
  const changedEdges = normalizeArray(diagramSource.changedEdges);
  const removedNodeIds = normalizeIdArray(
    diagramSource.removedNodeIds ??
    responseSource.removedNodeIds ??
    responseSource.removedDiagramNodeIds ??
    erdSource.removedNodeIds,
  );
  const disconnectedEdgeIds = normalizeIdArray(
    diagramSource.disconnectedEdgeIds ??
    responseSource.disconnectedEdgeIds ??
    responseSource.removedEdgeIds ??
    responseSource.removedDiagramEdgeIds ??
    erdSource.removedEdgeIds,
  );

  return {
    nodes: normalizeArray(erdSource.nodes),
    edges: normalizeArray(erdSource.edges),
    removedNodeIds,
    removedEdgeIds: disconnectedEdgeIds,
    addedNodes,
    changedNodes,
    connectedEdges,
    changedEdges,
    disconnectedEdgeIds,
  };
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
