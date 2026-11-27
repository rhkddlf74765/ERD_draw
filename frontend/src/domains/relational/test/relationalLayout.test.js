import { describe, expect, it } from 'vitest';
import { updateRelationalNodePosition } from '../relationalLayout.js';

describe('relational node position', () => {
  const diagram = {
    nodes: [{ id: 'n1', x: 10, y: 20 }],
    edges: [],
    viewport: { x: 0, y: 0, width: 960, height: 540 },
  };

  it('moves the node to the new position', () => {
    const result = updateRelationalNodePosition(diagram, 'n1', 30, 40);

    expect(result.nodes[0]).toMatchObject({ x: 30, y: 40 });
  });

  it('keeps the same viewport object so the canvas does not jump back', () => {
    const result = updateRelationalNodePosition(diagram, 'n1', 30, 40);

    expect(result.viewport).toBe(diagram.viewport);
  });
});
