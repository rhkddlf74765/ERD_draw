import { describe, expect, it } from 'vitest';
import {
  pointOnCurve,
  resolveCurveControlPoint,
  resolveEdgeCurveOffsets,
  resolveEdgeRendering,
  resolveParallelCurves,
  resolveParallelLines,
} from '../erdEdgeRendering.js';

describe('ERD edge rendering', () => {
  it('renders MANY TOTAL participation as two lines without an arrow', () => {
    const rendering = resolveEdgeRendering(
      endpoint('MANY', 'TOTAL'),
      emptyEndpoint(),
    );

    expect(rendering).toEqual({
      doubleLine: true,
      markerStart: false,
      markerEnd: false,
    });
  });

  it('renders MANY PARTIAL participation as one line without an arrow', () => {
    const rendering = resolveEdgeRendering(
      endpoint('MANY', 'PARTIAL'),
      emptyEndpoint(),
    );

    expect(rendering).toEqual({
      doubleLine: false,
      markerStart: false,
      markerEnd: false,
    });
  });

  it('renders ONE TOTAL participation as two lines with one endpoint arrow', () => {
    const rendering = resolveEdgeRendering(
      endpoint('ONE', 'TOTAL'),
      emptyEndpoint(),
    );

    expect(rendering).toEqual({
      doubleLine: true,
      markerStart: true,
      markerEnd: false,
    });
  });

  it('renders ONE PARTIAL participation as one line with one endpoint arrow', () => {
    const rendering = resolveEdgeRendering(
      endpoint('ONE', 'PARTIAL'),
      emptyEndpoint(),
    );

    expect(rendering).toEqual({
      doubleLine: false,
      markerStart: true,
      markerEnd: false,
    });
  });

  it('creates parallel lines around the original line without moving its center', () => {
    const line = {
      x1: 10,
      y1: 20,
      x2: 110,
      y2: 20,
    };

    const [first, second] = resolveParallelLines(line, 6);

    expect(first).toEqual({ x1: 10, y1: 23, x2: 110, y2: 23 });
    expect(second).toEqual({ x1: 10, y1: 17, x2: 110, y2: 17 });
    expect((first.y1 + second.y1) / 2).toBe(line.y1);
    expect((first.y2 + second.y2) / 2).toBe(line.y2);
  });
});

describe('edge curves between the same node pair', () => {
  it('keeps a single edge between two nodes straight', () => {
    const offsets = resolveEdgeCurveOffsets([edge('e1', 'A', 'B')]);

    expect(offsets.get('e1')).toBe(0);
  });

  it('spreads two edges between the same nodes to opposite sides', () => {
    const offsets = resolveEdgeCurveOffsets([edge('e1', 'A', 'B'), edge('e2', 'A', 'B')], 36);

    expect(offsets.get('e1')).toBe(-18);
    expect(offsets.get('e2')).toBe(18);
  });

  it('keeps the middle edge straight when three edges share the same nodes', () => {
    const offsets = resolveEdgeCurveOffsets(
      [edge('e1', 'A', 'B'), edge('e2', 'A', 'B'), edge('e3', 'A', 'B')],
      36,
    );

    expect([offsets.get('e1'), offsets.get('e2'), offsets.get('e3')]).toEqual([-36, 0, 36]);
  });

  it('orders edges in a pair by the occurrence label before the id', () => {
    const offsets = resolveEdgeCurveOffsets([
      edge('a', 'A', 'B', '2'),
      edge('b', 'A', 'B', '1'),
    ]);

    expect(offsets.get('b')).toBeLessThan(offsets.get('a'));
  });

  it('does not touch edges between other node pairs', () => {
    const offsets = resolveEdgeCurveOffsets([
      edge('e1', 'A', 'B'),
      edge('e2', 'A', 'B'),
      edge('e3', 'A', 'C'),
    ]);

    expect(offsets.get('e3')).toBe(0);
  });

  it('bends edges drawn in opposite directions to different sides', () => {
    const a = { x: 0, y: 0 };
    const b = { x: 100, y: 0 };
    const offsets = resolveEdgeCurveOffsets([edge('e1', 'A', 'B'), edge('e2', 'B', 'A')]);

    const first = resolveCurveControlPoint(a, b, offsets.get('e1'));
    const second = resolveCurveControlPoint(b, a, offsets.get('e2'));

    expect(Math.sign(first.y)).toBe(-Math.sign(second.y));
  });

  it('puts the top of the curve at the offset distance from the midpoint', () => {
    const from = { x: 0, y: 0 };
    const to = { x: 100, y: 0 };
    const control = resolveCurveControlPoint(from, to, 10);

    const top = pointOnCurve({ x1: 0, y1: 0, cx: control.x, cy: control.y, x2: 100, y2: 0 }, 0.5);

    expect(top).toEqual({ x: 50, y: 10 });
  });

  it('draws a straight curve when the offset is zero', () => {
    const control = resolveCurveControlPoint({ x: 0, y: 0 }, { x: 100, y: 40 }, 0);

    expect(control).toEqual({ x: 50, y: 20 });
  });

  it('moves a curve to both sides by half the gap for a double line', () => {
    const curve = { x1: 0, y1: 0, cx: 50, cy: 20, x2: 100, y2: 0 };

    const [first, second] = resolveParallelCurves(curve, 6);

    expect(first).toEqual({ x1: 0, y1: 3, cx: 50, cy: 23, x2: 100, y2: 3 });
    expect(second).toEqual({ x1: 0, y1: -3, cx: 50, cy: 17, x2: 100, y2: -3 });
  });
});

function edge(id, from, to, middle = '') {
  return { id, from, to, label: { from: '', middle, to: '' } };
}

function endpoint(cardinality, participation) {
  return {
    cardinality,
    participation,
  };
}

function emptyEndpoint() {
  return {
    cardinality: null,
    participation: null,
  };
}
