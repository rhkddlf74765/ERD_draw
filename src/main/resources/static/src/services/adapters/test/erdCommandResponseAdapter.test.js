import { describe, expect, it } from 'vitest';
import { adaptErdCommandResponse } from '../erdCommandResponseAdapter.js';

describe('erdCommandResponseAdapter', () => {
  it('normalizes line DTOs with sortKey and text naming fallbacks', () => {
    const rawResponse = {
      lines: [
        { id: 'line-1', sortkey: '10', text: 'entity User' },
        { lineId: 'line-2', sortKey: 20, content: 'entity Order' },
        null,
      ],
    };

    const result = adaptErdCommandResponse(rawResponse);

    expect(result.lines).toEqual([
      { id: 'line-1', sortKey: 10, text: 'entity User' },
      { id: 'line-2', sortKey: 20, text: 'entity Order' },
      { id: '', sortKey: 0, text: '' },
    ]);
  });

  it('normalizes array line mappings into an object keyed by line id', () => {
    const rawResponse = {
      lineMappings: [
        { lineId: 'line-1', elementId: 'node-1' },
        { id: 'line-2', elementId: 'node-2' },
        { elementId: 'ignored' },
        null,
      ],
    };

    const result = adaptErdCommandResponse(rawResponse);

    expect(result.lineMappings).toEqual({
      'line-1': { lineId: 'line-1', elementId: 'node-1' },
      'line-2': { id: 'line-2', elementId: 'node-2' },
    });
    expect(result.lineMappings['line-1']).toBe(rawResponse.lineMappings[0]);
  });

  it('reuses object line mappings', () => {
    const lineMappings = {
      'line-1': { elementId: 'node-1' },
    };

    const result = adaptErdCommandResponse({ lineMappings });

    expect(result.lineMappings).toEqual(lineMappings);
    expect(result.lineMappings).toBe(lineMappings);
    expect(result.lineMappings['line-1']).toBe(lineMappings['line-1']);
  });

  it('extracts ERD patch data from erdState and normalizes deleted ids', () => {
    const node = { id: 'node-1', label: 'User' };
    const edge = { id: 'edge-1', from: 'node-1', to: 'node-2' };
    const rawResponse = {
      erdState: {
        nodes: [node, null],
        edges: [edge, 'invalid'],
        removedNodeIds: [1, 'node-2', null],
        removedEdgeIds: ['edge-2', undefined, 3],
      },
    };

    const result = adaptErdCommandResponse(rawResponse);

    expect(result.erdPatch).toEqual({
      nodes: [{ id: 'node-1', label: 'User' }],
      edges: [{ id: 'edge-1', from: 'node-1', to: 'node-2' }],
      removedNodeIds: ['1', 'node-2'],
      removedEdgeIds: ['edge-2', '3'],
      addedNodes: [],
      changedNodes: [],
      connectedEdges: [],
      changedEdges: [],
      disconnectedEdgeIds: ['edge-2', '3'],
    });
    expect(result.erdPatch.nodes[0]).toBe(node);
    expect(result.erdPatch.edges[0]).toBe(edge);
  });

  it('extracts ERD patch data from legacy erdDiagram.diagramData', () => {
    const result = adaptErdCommandResponse({
      erdDiagram: {
        diagramData: {
          nodes: [{ id: 'node-1' }],
          edges: [{ id: 'edge-1', from: 'node-1', to: 'node-2' }],
        },
      },
      removedDiagramNodeIds: ['node-3'],
      removedDiagramEdgeIds: ['edge-2'],
    });

    expect(result.erdPatch).toEqual({
      nodes: [{ id: 'node-1' }],
      edges: [{ id: 'edge-1', from: 'node-1', to: 'node-2' }],
      removedNodeIds: ['node-3'],
      removedEdgeIds: ['edge-2'],
      addedNodes: [],
      changedNodes: [],
      connectedEdges: [],
      changedEdges: [],
      disconnectedEdgeIds: ['edge-2'],
    });
  });

  it('returns safe empty structures when response is missing or malformed', () => {
    expect(adaptErdCommandResponse(null)).toEqual({
      lines: [],
      lineMappings: {},
      lineCommand: {
        isSuccess: false,
        nextBlankLine: null,
        createdBlankLine: null,
        deletedLineIds: [],
        rebalancedLines: [],
      },
      erdPatch: {
        nodes: [],
        edges: [],
        removedNodeIds: [],
        removedEdgeIds: [],
        addedNodes: [],
        changedNodes: [],
        connectedEdges: [],
        changedEdges: [],
        disconnectedEdgeIds: [],
      },
    });
  });

  it('adapts the current backend lineResult and diagramResult response', () => {
    const rawResponse = {
      lineResult: {
        isSuccess: true,
        deletedLineIds: ['line-2'],
        nextBlankLine: {
          lineId: 'line-3',
          sortKeyValue: 30,
          rebalancedLines: [{ lineId: 'line-1', newSortKey: 10 }],
        },
      },
      diagramResult: {
        addedNodes: [{ id: 'node-1' }],
        changedNodes: [{ id: 'node-2' }],
        removedNodeIds: ['node-3'],
        connectedEdges: [{ id: 'edge-1', from: 'node-1', to: 'node-2' }],
        changedEdges: [{ id: 'edge-2', from: 'node-2', to: 'node-4' }],
        disconnectedEdgeIds: ['edge-3'],
      },
    };

    const result = adaptErdCommandResponse(rawResponse);

    expect(result.lineCommand).toEqual({
      isSuccess: true,
      nextBlankLine: {
        id: 'line-3',
        sortKey: 30,
        text: '',
        rebalancedLines: [{ lineId: 'line-1', newSortKey: 10 }],
      },
      createdBlankLine: null,
      deletedLineIds: ['line-2'],
      rebalancedLines: [],
    });
    expect(result.erdPatch.addedNodes).toEqual([{ id: 'node-1' }]);
    expect(result.erdPatch.changedNodes).toEqual([{ id: 'node-2' }]);
    expect(result.erdPatch.connectedEdges).toEqual([
      { id: 'edge-1', from: 'node-1', to: 'node-2' },
    ]);
    expect(result.erdPatch.changedEdges).toEqual([
      { id: 'edge-2', from: 'node-2', to: 'node-4' },
    ]);
    expect(result.erdPatch.removedNodeIds).toEqual(['node-3']);
    expect(result.erdPatch.disconnectedEdgeIds).toEqual(['edge-3']);
  });
});
