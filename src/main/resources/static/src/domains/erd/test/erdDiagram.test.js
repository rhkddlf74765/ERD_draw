import { describe, expect, it } from 'vitest';
import { applyNodeTypeStyle } from '../erdDiagram.js';

describe('erdDiagram domain', () => {
  it('applies style only to nodes of the requested type', () => {
    const attributeNode = {
      id: 'node-1',
      type: 'ATTRIBUTE',
      style: {
        shape: 'ELLIPSE',
        fillColor: '#ffffff',
      },
    };
    const entityNode = {
      id: 'node-2',
      type: 'ENTITY',
      style: {
        shape: 'RECTANGLE',
        fillColor: '#ffffff',
      },
    };
    const diagram = {
      nodes: [attributeNode, entityNode],
      edges: [],
    };

    const result = applyNodeTypeStyle(diagram, 'ATTRIBUTE', {
      shape: 'CIRCLE',
      fillColor: '#fef3c7',
      borderColor: '#92400e',
    });

    expect(result).not.toBe(diagram);
    expect(result.nodes[0]).toEqual({
      id: 'node-1',
      type: 'ATTRIBUTE',
      style: {
        shape: 'CIRCLE',
        fillColor: '#fef3c7',
        borderColor: '#92400e',
      },
    });
    expect(result.nodes[1]).toBe(entityNode);
  });

  it('keeps the same diagram object when style does not change', () => {
    const diagram = {
      nodes: [
        {
          id: 'node-1',
          type: 'ENTITY',
          style: {
            shape: 'RECTANGLE',
          },
        },
      ],
      edges: [],
    };

    const result = applyNodeTypeStyle(diagram, 'ENTITY', {
      shape: 'RECTANGLE',
    });

    expect(result).toBe(diagram);
  });
});
