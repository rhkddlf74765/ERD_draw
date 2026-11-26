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

const DEFAULT_CURVE_SPACING = 36;

/**
 * 같은 두 노드를 잇는 연결선마다 곡선이 휘는 정도를 정한다.
 * 선이 하나뿐인 노드 쌍은 0(직선)이다. 여러 개면 가운데를 기준으로 양쪽에 번갈아 벌린다.
 * 묶음 안의 순서는 가운데 라벨(반복 참여 순번) → id 순이라, 다시 불러와도 같은 곡선이 그려진다.
 * 휨 방향은 노드 쌍의 방향을 하나로 맞춰 계산하므로, 방향이 반대인 선끼리도 겹치지 않는다.
 *
 * @param {Array<{id: string, from: string, to: string, label?: {middle?: string}}>} edges 연결선
 * @param {number} [spacing] 이웃한 곡선 사이의 간격
 * @returns {Map<string, number>} 연결선 id별 휨 정도. 양수와 음수는 서로 반대쪽이다
 */
export function resolveEdgeCurveOffsets(edges, spacing = DEFAULT_CURVE_SPACING) {
  const groups = new Map();

  for (const edge of edges ?? []) {
    const key = nodePairKey(edge.from, edge.to);
    if (!groups.has(key)) {
      groups.set(key, []);
    }
    groups.get(key).push(edge);
  }

  const offsets = new Map();

  for (const group of groups.values()) {
    const sorted = [...group].sort(compareEdgesInPair);
    const center = (sorted.length - 1) / 2;

    sorted.forEach((edge, index) => {
      const direction = String(edge.from) <= String(edge.to) ? 1 : -1;
      offsets.set(edge.id, (index - center) * spacing * direction);
    });
  }

  return offsets;
}

/**
 * 두 점을 잇는 곡선의 제어점을 구한다. 곡선의 꼭대기가 두 점의 가운데에서 offset만큼 수직으로 떨어진다.
 *
 * @param {{x: number, y: number}} from 시작점
 * @param {{x: number, y: number}} to 끝점
 * @param {number} offset 휨 정도 ({@link resolveEdgeCurveOffsets})
 * @returns {{x: number, y: number}} 2차 곡선의 제어점
 */
export function resolveCurveControlPoint(from, to, offset) {
  const middle = { x: (from.x + to.x) / 2, y: (from.y + to.y) / 2 };
  const normal = unitNormal(from, to);

  // 2차 곡선의 꼭대기는 가운데와 제어점의 중간이므로, 꼭대기를 offset만큼 띄우려면 제어점은 두 배 떨어져야 한다
  return {
    x: middle.x + normal.x * offset * 2,
    y: middle.y + normal.y * offset * 2,
  };
}

/**
 * 2차 곡선 위에서 t 위치(0~1)의 점을 구한다. 라벨을 곡선 가운데(t=0.5)에 둘 때 쓴다.
 *
 * @param {{x1: number, y1: number, cx: number, cy: number, x2: number, y2: number}} curve 곡선
 * @param {number} t 위치
 * @returns {{x: number, y: number}} 곡선 위의 점
 */
export function pointOnCurve(curve, t) {
  const u = 1 - t;
  return {
    x: u * u * curve.x1 + 2 * u * t * curve.cx + t * t * curve.x2,
    y: u * u * curve.y1 + 2 * u * t * curve.cy + t * t * curve.y2,
  };
}

/**
 * 2차 곡선을 SVG path의 d 값으로 바꾼다.
 *
 * @param {{x1: number, y1: number, cx: number, cy: number, x2: number, y2: number}} curve 곡선
 * @returns {string} path d 값
 */
export function curvePath(curve) {
  return `M ${curve.x1} ${curve.y1} Q ${curve.cx} ${curve.cy} ${curve.x2} ${curve.y2}`;
}

/**
 * 곡선을 양옆으로 gap/2씩 옮긴 두 곡선을 만든다. TOTAL 참여의 이중선을 곡선으로 그릴 때 쓴다.
 * 시작점·제어점·끝점을 같은 방향으로 옮기므로 완만한 곡선에서는 평행선처럼 보인다.
 *
 * @param {{x1: number, y1: number, cx: number, cy: number, x2: number, y2: number}} curve 곡선
 * @param {number} [gap] 두 선 사이의 간격
 * @returns {Array<object>} 옮긴 두 곡선
 */
export function resolveParallelCurves(curve, gap = DEFAULT_PARALLEL_LINE_GAP) {
  const normal = unitNormal({ x: curve.x1, y: curve.y1 }, { x: curve.x2, y: curve.y2 });
  const halfGap = gap / 2;

  return [halfGap, -halfGap].map((distance) => ({
    x1: curve.x1 + normal.x * distance,
    y1: curve.y1 + normal.y * distance,
    cx: curve.cx + normal.x * distance,
    cy: curve.cy + normal.y * distance,
    x2: curve.x2 + normal.x * distance,
    y2: curve.y2 + normal.y * distance,
  }));
}

function nodePairKey(from, to) {
  const [first, second] = [String(from), String(to)].sort();
  return `${first}\u0000${second}`;
}

function compareEdgesInPair(left, right) {
  const leftLabel = String(left?.label?.middle ?? '');
  const rightLabel = String(right?.label?.middle ?? '');

  if (leftLabel !== rightLabel) {
    return leftLabel.localeCompare(rightLabel, undefined, { numeric: true });
  }

  return String(left.id).localeCompare(String(right.id));
}

function unitNormal(from, to) {
  const dx = to.x - from.x;
  const dy = to.y - from.y;
  const length = Math.hypot(dx, dy);

  if (length === 0) {
    return { x: 0, y: -1 };
  }

  return { x: -dy / length, y: dx / length };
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
