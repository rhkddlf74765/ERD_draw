import { describe, expect, it, vi } from 'vitest';

vi.mock('../httpClient.js', () => ({ requestJson: vi.fn(async () => ({})) }));
const { requestJson } = await import('../httpClient.js');
const { buildFeedbackPayload, sendFeedback, FEEDBACK_PATH } = await import('../feedbackApi.js');

const base = { pageUrl: '/docs/sql', userAgent: 'test-agent' };

describe('의견 본문', () => {
  it('빈 내용과 이메일은 null로 보내고 앱 버전이 없으면 null이다', () => {
    // when
    const payload = buildFeedbackPayload({ ...base, type: 'idea', message: '  ', email: '' });

    // then
    expect(payload).toEqual({
      type: 'idea', message: null, email: null, pageUrl: '/docs/sql', userAgent: 'test-agent', appVersion: null,
    });
  });

  it('페이지 의견은 helpful을 함께 보낸다', () => {
    // when
    const payload = buildFeedbackPayload({ ...base, type: 'page', helpful: false, message: 'missing example' });

    // then
    expect(payload.helpful).toBe(false);
    expect(payload.message).toBe('missing example');
  });

  it('첨부한 DSL이 있을 때만 dsl을 넣는다', () => {
    // when
    const withDsl = buildFeedbackPayload({ ...base, type: 'bug', message: 'x', dsl: 'Entity A' });
    const withoutDsl = buildFeedbackPayload({ ...base, type: 'bug', message: 'x' });

    // then
    expect(withDsl.dsl).toBe('Entity A');
    expect(withoutDsl).not.toHaveProperty('dsl');
  });

  it('모르는 종류는 보내지 않는다', () => {
    // when & then
    expect(() => buildFeedbackPayload({ ...base, type: 'spam' })).toThrow();
  });
});

describe('의견 보내기', () => {
  it('POST /api/feedback으로 본문을 보낸다', async () => {
    // given
    const payload = buildFeedbackPayload({ ...base, type: 'bug', message: 'x' });

    // when
    await sendFeedback(payload);

    // then
    expect(requestJson).toHaveBeenCalledWith(FEEDBACK_PATH, { method: 'POST', body: payload });
  });
});
