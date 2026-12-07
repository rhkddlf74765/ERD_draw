import { describe, expect, it } from 'vitest';
import { formatUpdatedAt } from '../formatUpdatedAt.js';

describe('작업 공간 수정 시각 표시', () => {
  it('수정 시각을 영어 월 이름과 12시간제로 보여 준다', () => {
    // given
    const updatedAt = new Date(2026, 11, 6, 13, 39);

    // when
    const text = formatUpdatedAt(updatedAt);

    // then
    expect(text.replace(/\s/g, ' ')).toBe('Dec 6, 2026, 1:39 PM');
  });

  it('수정 시각이 없으면 하이픈을 보여 준다', () => {
    // given
    const updatedAt = null;

    // when
    const text = formatUpdatedAt(updatedAt);

    // then
    expect(text).toBe('-');
  });

  it('날짜로 읽을 수 없는 값은 그대로 보여 준다', () => {
    // given
    const updatedAt = 'not-a-date';

    // when
    const text = formatUpdatedAt(updatedAt);

    // then
    expect(text).toBe('not-a-date');
  });
});
