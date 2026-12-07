import { describe, expect, it } from 'vitest';
import { legacyDocsUrl } from '../legacyDocsHash.js';

describe('옛 문서 절 주소', () => {
  it('/docs#entity는 문법 페이지의 같은 절로 간다', () => {
    // when & then
    expect(legacyDocsUrl('/docs', '#entity')).toBe('/docs/syntax#entity');
  });

  it('/docs#common-errors는 별도 페이지가 된 Common errors로 간다', () => {
    // when & then
    expect(legacyDocsUrl('/docs', '#common-errors')).toBe('/docs/common-errors');
  });

  it('해시가 없거나 모르는 절이면 Introduction에 머문다', () => {
    // when & then
    expect(legacyDocsUrl('/docs', '')).toBeNull();
    expect(legacyDocsUrl('/docs', '#start-here')).toBeNull();
  });

  it('다른 문서 페이지의 해시는 건드리지 않는다', () => {
    // when & then
    expect(legacyDocsUrl('/docs/syntax', '#entity')).toBeNull();
  });
});
