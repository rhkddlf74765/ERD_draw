import { describe, expect, it } from 'vitest';
import { applyDiagramStructureChanged, applyPatch } from '../erdDiagramPatch.js';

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

  it('removes disconnected edges even when related nodes remain', () => {
    const currentErd = {
      nodes: [
        { id: 'node-1', label: 'User' },
        { id: 'node-2', label: 'Order' },
      ],
      edges: [
        { id: 'edge-1', from: 'node-1', to: 'node-2' },
        { id: 'edge-2', from: 'node-2', to: 'node-1' },
      ],
    };

    const result = applyPatch(currentErd, {
      edges: [],
      removedEdgeIds: ['edge-1'],
    });

    expect(result.nodes.map((node) => node.id)).toEqual(['node-1', 'node-2']);
    expect(result.edges.map((edge) => edge.id)).toEqual(['edge-2']);
  });

  it('applies backend DiagramStructureChanged response shape', () => {
    const currentErd = {
      nodes: [
        { id: 'node-1', label: 'User' },
        { id: 'node-2', label: 'Order' },
      ],
      edges: [
        { id: 'edge-1', from: 'node-1', to: 'node-2' },
      ],
    };

    const result = applyDiagramStructureChanged(currentErd, {
      addedNodes: [
        { id: 'node-3', label: 'Payment' },
      ],
      changedNodes: [
        { id: 'node-1', label: 'Customer' },
      ],
      removedNodeIds: ['node-2'],
      connectedEdges: [],
      changedEdges: [],
      disconnectedEdgeIds: ['edge-1'],
    });

    expect(result).toEqual({
      nodes: [
        { id: 'node-1', label: 'Customer' },
        { id: 'node-3', label: 'Payment' },
      ],
      edges: [],
    });
  });

  it('updates attribute underline flag when PK constraint changes', () => {
    const currentErd = {
      nodes: [
        {
          id: 'attribute-aa',
          name: 'aa',
          type: 'ATTRIBUTE',
          labelUnderline: false,
        },
      ],
      edges: [],
    };

    const underlined = applyDiagramStructureChanged(currentErd, {
      changedNodes: [
        {
          id: 'attribute-aa',
          name: 'aa',
          type: 'ATTRIBUTE',
          labelUnderline: true,
        },
      ],
    });

    expect(underlined.nodes[0].labelUnderline).toBe(true);

    const plain = applyDiagramStructureChanged(underlined, {
      changedNodes: [
        {
          id: 'attribute-aa',
          name: 'aa',
          type: 'ATTRIBUTE',
          labelUnderline: false,
        },
      ],
    });

    expect(plain.nodes[0].labelUnderline).toBe(false);
  });
});
