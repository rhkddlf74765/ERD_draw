const DEFAULT_PARALLEL_LINE_GAP = 6;

export function resolveEdgeRendering(sourceEndpoint, targetEndpoint) {
  return {
    doubleLine: isTotalEndpoint(sourceEndpoint) || isTotalEndpoint(targetEndpoint),
    markerStart: isOneEndpoint(sourceEndpoint),
    markerEnd: isOneEndpoint(targetEndpoint),
  };
}

export function resolveParallelLines(
  line,
  gap = DEFAULT_PARALLEL_LINE_GAP,
) {
  const dx = line.x2 - line.x1;
  const dy = line.y2 - line.y1;
  const length = Math.hypot(dx, dy);

  if (length === 0) {
    return [line, line];
  }

  const halfGap = gap / 2;
  const offsetX = (-dy / length) * halfGap;
  const offsetY = (dx / length) * halfGap;

  return [
    offsetLine(line, offsetX, offsetY),
    offsetLine(line, -offsetX, -offsetY),
  ];
}

function offsetLine(line, offsetX, offsetY) {
  return {
    x1: line.x1 + offsetX,
    y1: line.y1 + offsetY,
    x2: line.x2 + offsetX,
    y2: line.y2 + offsetY,
  };
}

function isTotalEndpoint(endpoint) {
  return normalizeEndpointValue(endpoint?.participation) === 'TOTAL';
}

function isOneEndpoint(endpoint) {
  return normalizeEndpointValue(endpoint?.cardinality) === 'ONE';
}

function normalizeEndpointValue(value) {
  return String(value ?? '').trim().toUpperCase();
}
