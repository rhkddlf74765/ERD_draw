import { describe, expect, it } from 'vitest';
import { applyPatch } from '../erdDiagramPatch.js';

describe('erdDiagramPatch domain', () => {
  it('merges delta nodes into current ERD state', () => {
    const currentNode = {
      id: 'node-1',
      label: 'User',
      x: 120,
      y: 80,
    };
    const currentEdge = {
      id: 'edge-1',
      from: 'node-1',
      to: 'node-2',
      label: 'owns',
    };
    const currentErd = {
      nodes: [
        currentNode,
        { id: 'node-2', label: 'Order', x: 300, y: 80 },
      ],
      edges: [currentEdge],
    };

    const result = applyPatch(currentErd, {
      nodes: [
        { id: 'node-1', label: 'Customer' },
        { id: 'node-3', label: 'Payment', x: 480, y: 80 },
      ],
      edges: [
        { id: 'edge-2', from: 'node-2', to: 'node-3', label: 'paid by' },
      ],
    });

    expect(result).not.toBe(currentErd);
    expect(result.nodes.map((node) => node.id)).toEqual(['node-1', 'node-2', 'node-3']);
    expect(result.edges.map((edge) => edge.id)).toEqual(['edge-1', 'edge-2']);
    expect(result.nodes.find((node) => node.id === 'node-1')).toEqual({
      id: 'node-1',
      label: 'Customer',
      x: 120,
      y: 80,
    });
    expect(result.nodes.find((node) => node.id === 'node-2')).toBe(currentErd.nodes[1]);
  });

  it('preserves existing node coordinates when delta does not include x and y', () => {
    const currentErd = {
      nodes: [
        {
          id: 'entity-user',
          label: 'User',
          x: 240,
          y: 160,
          fields: ['id', 'name'],
        },
      ],
      edges: [],
    };

    const result = applyPatch(currentErd, {
      nodes: [
        {
          id: 'entity-user',
          label: 'Customer',
          fields: ['id', 'name', 'email'],
        },
      ],
      edges: [],
    });

    expect(result.nodes[0]).toEqual({
      id: 'entity-user',
      label: 'Customer',
      x: 240,
      y: 160,
      fields: ['id', 'name', 'email'],
    });
    expect(currentErd.nodes[0]).toEqual({
      id: 'entity-user',
      label: 'User',
      x: 240,
      y: 160,
      fields: ['id', 'name'],
    });
  });

  it('removes deleted nodes and immediately removes edges connected to them', () => {
    const currentErd = {
      nodes: [
        { id: 'node-1', label: 'User' },
        { id: 'node-2', label: 'Order' },
        { id: 'node-3', label: 'Payment' },
      ],
      edges: [
        { id: 'edge-1', from: 'node-1', to: 'node-2' },
        { id: 'edge-2', from: 'node-2', to: 'node-3' },
        { id: 'edge-3', from: 'node-1', to: 'node-3' },
      ],
    };

    const result = applyPatch(currentErd, { nodes: [], edges: [] }, ['node-2']);

    expect(result.nodes.map((node) => node.id)).toEqual(['node-1', 'node-3']);
    expect(result.edges.map((edge) => edge.id)).toEqual(['edge-3']);
    expect(currentErd.nodes).toHaveLength(3);
    expect(currentErd.edges).toHaveLength(3);
  });
});
