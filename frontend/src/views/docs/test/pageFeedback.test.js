import { describe, expect, it, vi } from 'vitest';
import { initPageFeedback } from '../pageFeedback.js';

/** 위젯에 필요한 요소만 흉내 낸다. 테스트 환경에 DOM이 없다 */
function fakeWidget() {
  const make = (hidden = false) => {
    const listeners = {};
    return {
      hidden,
      value: '',
      addEventListener(type, handler) { listeners[type] = handler; },
      fire(type, event = {}) { return listeners[type]?.({ preventDefault() {}, ...event }); },
      focus: vi.fn(),
    };
  };
  const ask = make();
  const form = make(true);
  const thanks = make(true);
  const error = make(true);
  const yes = make();
  const no = make();
  const input = make();
  const cancel = make();
  const sendButton = make();
  form.querySelector = (selector) => ({ input, '[type="submit"]': sendButton })[selector] ?? null;
  const root = {
    querySelector: (selector) => ({
      '[data-feedback-step="ask"]': ask,
      '[data-feedback-step="comment"]': form,
      '[data-feedback-step="thanks"]': thanks,
      '[data-feedback-error]': error,
      '[data-feedback-answer="yes"]': yes,
      '[data-feedback-answer="no"]': no,
      '[data-feedback-cancel]': cancel,
    })[selector] ?? null,
  };
  const doc = { querySelector: () => root };
  return { doc, ask, form, thanks, error, yes, no, input, cancel, sendButton };
}

describe('페이지 의견 위젯', () => {
  it('Yes를 누르면 바로 보내고 감사 문구만 보인다', async () => {
    // given
    const widget = fakeWidget();
    const send = vi.fn(async () => ({}));
    initPageFeedback(widget.doc, { send });

    // when
    await widget.yes.fire('click');

    // then
    expect(send).toHaveBeenCalledWith({ helpful: true });
    expect(widget.thanks.hidden).toBe(false);
    expect(widget.ask.hidden).toBe(true);
  });

  it('No를 누르면 보내지 않고 의견 칸을 연다', () => {
    // given
    const widget = fakeWidget();
    const send = vi.fn();
    initPageFeedback(widget.doc, { send });

    // when
    widget.no.fire('click');

    // then
    expect(send).not.toHaveBeenCalled();
    expect(widget.form.hidden).toBe(false);
    expect(widget.ask.hidden).toBe(true);
  });

  it('의견 칸에서 Send를 누르면 쓴 내용과 함께 보낸다', async () => {
    // given
    const widget = fakeWidget();
    const send = vi.fn(async () => ({}));
    initPageFeedback(widget.doc, { send });
    widget.no.fire('click');
    widget.input.value = 'needs an example';

    // when
    await widget.form.fire('submit');

    // then
    expect(send).toHaveBeenCalledWith({ helpful: false, message: 'needs an example' });
    expect(widget.thanks.hidden).toBe(false);
  });

  it('보내지 못하면 오류 문구를 보이고 감사 문구는 보이지 않는다', async () => {
    // given
    const widget = fakeWidget();
    initPageFeedback(widget.doc, { send: vi.fn(async () => { throw new Error('404'); }) });

    // when
    await widget.yes.fire('click');

    // then
    expect(widget.error.hidden).toBe(false);
    expect(widget.thanks.hidden).toBe(true);
  });

  describe('의견 칸 닫기', () => {
    it('X를 누르면 의견 칸을 닫고 처음 질문으로 돌아간다', () => {
      // given
      const widget = fakeWidget();
      initPageFeedback(widget.doc, { send: vi.fn() });
      widget.no.fire('click');

      // when
      widget.cancel.fire('click');

      // then
      expect(widget.ask.hidden).toBe(false);
      expect(widget.form.hidden).toBe(true);
      expect(widget.no.focus).toHaveBeenCalled();
    });

    it('취소하면 쓰던 내용과 오류 문구를 지우고 아무것도 보내지 않는다', async () => {
      // given
      const widget = fakeWidget();
      const send = vi.fn(async () => { throw new Error('down'); });
      initPageFeedback(widget.doc, { send });
      widget.no.fire('click');
      widget.input.value = 'needs example';
      await widget.form.fire('submit');
      send.mockClear();

      // when
      widget.cancel.fire('click');

      // then
      expect(widget.input.value).toBe('');
      expect(widget.error.hidden).toBe(true);
      expect(send).not.toHaveBeenCalled();
    });

    it('입력 칸에서 Esc를 눌러도 처음 질문으로 돌아간다', () => {
      // given
      const widget = fakeWidget();
      initPageFeedback(widget.doc, { send: vi.fn() });
      widget.no.fire('click');

      // when
      widget.input.fire('keydown', { key: 'Escape' });

      // then
      expect(widget.ask.hidden).toBe(false);
      expect(widget.form.hidden).toBe(true);
    });

    it('Esc가 아닌 키는 의견 칸을 닫지 않는다', () => {
      // given
      const widget = fakeWidget();
      initPageFeedback(widget.doc, { send: vi.fn() });
      widget.no.fire('click');

      // when
      widget.input.fire('keydown', { key: 'a' });

      // then
      expect(widget.form.hidden).toBe(false);
    });
  });

  it('보내는 중에 Yes를 다시 눌러도 한 번만 보낸다', async () => {
    // given
    const widget = fakeWidget();
    let finish;
    const send = vi.fn(() => new Promise((resolve) => { finish = resolve; }));
    initPageFeedback(widget.doc, { send });

    // when
    const first = widget.yes.fire('click');
    widget.yes.fire('click');
    widget.yes.fire('click');
    finish({});
    await first;

    // then
    expect(send).toHaveBeenCalledTimes(1);
  });

  it('보내는 동안 Yes, No, Send 버튼을 막고 끝나면 푼다', async () => {
    // given
    const widget = fakeWidget();
    let finish;
    const send = vi.fn(() => new Promise((resolve) => { finish = resolve; }));
    initPageFeedback(widget.doc, { send });

    // when
    const sending = widget.yes.fire('click');
    const disabledWhileSending = [widget.yes.disabled, widget.no.disabled, widget.sendButton.disabled];
    finish({});
    await sending;

    // then
    expect(disabledWhileSending).toEqual([true, true, true]);
    expect([widget.yes.disabled, widget.no.disabled, widget.sendButton.disabled]).toEqual([false, false, false]);
  });

  it('보내기에 실패하면 버튼을 풀어 다시 보낼 수 있다', async () => {
    // given
    const widget = fakeWidget();
    const send = vi.fn()
      .mockRejectedValueOnce(new Error('network'))
      .mockResolvedValueOnce({});
    initPageFeedback(widget.doc, { send });
    await widget.yes.fire('click');

    // when
    await widget.yes.fire('click');

    // then
    expect(send).toHaveBeenCalledTimes(2);
    expect(widget.thanks.hidden).toBe(false);
  });
});
