import { describe, expect, it } from 'vitest';
import {
  resolveEdgeRendering,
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
