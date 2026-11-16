import { describe, expect, it } from 'vitest';
import { createLineObject, isEmpty } from '../line.js';
import {
  applyLineCommandResult,
  applyRebalancedLines,
  removeLines,
} from '../lineCommands.js';

describe('line domain', () => {
  it('normalizes null and undefined inputs into safe primitive values', () => {
    expect(createLineObject(null, undefined, null)).toEqual({
      id: '',
      sortKey: 0,
      text: '',
    });

    expect(createLineObject(undefined, '12.5', undefined)).toEqual({
      id: '',
      sortKey: 12.5,
      text: '',
    });
  });

  it('returns true when line text is blank, null, or missing', () => {
    expect(isEmpty({ id: 'line-1', sortKey: 1, text: '   ' })).toBe(true);
    expect(isEmpty({ id: 'line-2', sortKey: 2, text: null })).toBe(true);
    expect(isEmpty(null)).toBe(true);
  });

  it('returns false when line text contains non-whitespace characters', () => {
    expect(isEmpty({ id: 'line-1', sortKey: 1, text: 'entity User' })).toBe(false);
  });

  it('applies backend line result by removing, inserting, and rebalancing lines', () => {
    const currentLines = [
      { id: 'line-a', sortKey: 100, text: 'Entity User' },
      { id: 'line-b', sortKey: 200, text: 'id Long' },
      { id: 'line-c', sortKey: 300, text: 'name String' },
    ];

    const result = applyLineCommandResult(currentLines, {
      deletedLineIds: ['line-b'],
      createdBlankLine: {
        lineId: 'line-d',
        sortKeyValue: 400,
        rebalancedLines: [
          { lineId: 'line-a', newSortKey: 1000 },
          { lineId: 'line-c', newSortKey: 3000 },
        ],
      },
    });

    expect(result).toEqual([
      { id: 'line-d', sortKey: 400, text: '' },
      { id: 'line-a', sortKey: 1000, text: 'Entity User' },
      { id: 'line-c', sortKey: 3000, text: 'name String' },
    ]);
  });

  it('removes multiple lines in one command', () => {
    const currentLines = [
      { id: 'line-a', sortKey: 100, text: 'Entity User' },
      { id: 'line-b', sortKey: 200, text: 'id Long' },
      { id: 'line-c', sortKey: 300, text: 'name String' },
    ];

    expect(removeLines(currentLines, ['line-a', 'line-c'])).toEqual([
      { id: 'line-b', sortKey: 200, text: 'id Long' },
    ]);
  });

  it('updates only changed sort keys from rebalanced lines', () => {
    const unchangedLine = { id: 'line-a', sortKey: 100, text: 'Entity User' };
    const currentLines = [
      unchangedLine,
      { id: 'line-b', sortKey: 200, text: 'id Long' },
    ];

    const result = applyRebalancedLines(currentLines, [
      { lineId: 'line-a', newSortKey: 100 },
      { lineId: 'line-b', newSortKey: 500 },
    ]);

    expect(result[0]).toBe(unchangedLine);
    expect(result[1]).toEqual({ id: 'line-b', sortKey: 500, text: 'id Long' });
  });
});
