import { describe, expect, it } from 'vitest';
import { createLineObject, isEmpty } from '../line.js';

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
});
