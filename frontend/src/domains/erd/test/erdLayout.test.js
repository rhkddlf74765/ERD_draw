import { describe, expect, it } from 'vitest';
import { calculateAutoLayout } from '../erdLayout.js';

describe('erdLayout domain', () => {
  it('assigns non-overlapping initial positions to nodes without coordinates', () => {
    const erdData = {
      nodes: [
        { id: 'node-1', label: 'User' },
        { id: 'node-2', label: 'Order' },
        { id: 'node-3', label: 'Payment' },
      ],
      edges: [],
    };

    const result = calculateAutoLayout(erdData, {
      startX: 10,
      startY: 20,
      columnGap: 100,
      rowGap: 80,
      columns: 2,
    });

    expect(result).not.toBe(erdData);
    expect(result.nodes).toEqual([
      { id: 'node-1', label: 'User', x: 10, y: 20 },
      { id: 'node-2', label: 'Order', x: 110, y: 20 },
      { id: 'node-3', label: 'Payment', x: 10, y: 100 },
    ]);

    const coordinateKeys = new Set(result.nodes.map((node) => `${node.x}:${node.y}`));
    expect(coordinateKeys.size).toBe(result.nodes.length);
  });

  it('preserves existing node positions when auto layout is calculated', () => {
    const existingNode = {
      id: 'node-1',
      label: 'User',
      x: 500,
      y: 300,
    };

    const erdData = {
      nodes: [
        existingNode,
        { id: 'node-2', label: 'Order' },
      ],
      edges: [
        { id: 'edge-1', from: 'node-1', to: 'node-2' },
      ],
    };

    const result = calculateAutoLayout(erdData, {
      startX: 10,
      startY: 20,
      columnGap: 100,
      rowGap: 80,
      columns: 2,
    });

    expect(result.nodes[0]).toBe(existingNode);
    expect(result.nodes[1]).toEqual({
      id: 'node-2',
      label: 'Order',
      x: 10,
      y: 20,
    });
    expect(result.edges).toBe(erdData.edges);
  });
});
