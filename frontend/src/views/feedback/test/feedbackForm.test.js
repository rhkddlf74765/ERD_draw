import { describe, expect, it } from 'vitest';
import { canAttachDsl, initialType, MESSAGE_PLACEHOLDERS } from '../feedbackForm.js';

describe('의견 양식', () => {
  it('주소의 type으로 종류를 미리 고르고, 모르는 값이면 Bug다', () => {
    // when & then
    expect(initialType('docs')).toBe('docs');
    expect(initialType('other')).toBe('bug');
    expect(initialType(null)).toBe('bug');
  });

  it('네 종류마다 다른 예시 문구가 있다', () => {
    // when
    const placeholders = ['bug', 'question', 'idea', 'docs'].map((type) => MESSAGE_PLACEHOLDERS[type]);

    // then
    expect(new Set(placeholders).size).toBe(4);
  });

  it('DSL 첨부는 편집기에서 온 로그인한 사용자의 버그 신고에만 보인다', () => {
    // when & then
    expect(canAttachDsl({ type: 'bug', fromEditor: true, signedIn: true })).toBe(true);
    expect(canAttachDsl({ type: 'idea', fromEditor: true, signedIn: true })).toBe(false);
    expect(canAttachDsl({ type: 'bug', fromEditor: false, signedIn: true })).toBe(false);
    expect(canAttachDsl({ type: 'bug', fromEditor: true, signedIn: false })).toBe(false);
  });
});
