/**
 * 문서 페이지 아래의 "Was this page helpful?" 위젯을 움직인다.
 * Yes는 바로 보내고 감사 문구를 보인다. No는 한 줄 의견 칸을 열고, Send를 누르면 함께 보낸다.
 * 의견 칸의 X 버튼이나 입력 칸의 Esc는 아무것도 보내지 않고 처음 질문으로 되돌린다.
 * 보내는 동안에는 Yes, No, Send를 막는다. 빠르게 여러 번 눌러 같은 의견이 여러 건 저장되지 않게 하기 위해서다.
 * 마크업은 templates/fragments/docs-parts.html의 pageFeedback 조각이다.
 */

/**
 * 위젯에 동작을 붙인다. 위젯이 없는 화면이면 아무것도 하지 않는다.
 *
 * @param {Document} doc
 * @param {object} deps
 * @param {(answer: {helpful: boolean, message?: string}) => Promise<unknown>} deps.send 의견을 보내는 함수
 */
export function initPageFeedback(doc, { send }) {
  const root = doc.querySelector('[data-page-feedback]');
  if (!root) {
    return;
  }
  const ask = root.querySelector('[data-feedback-step="ask"]');
  const form = root.querySelector('[data-feedback-step="comment"]');
  const thanks = root.querySelector('[data-feedback-step="thanks"]');
  const error = root.querySelector('[data-feedback-error]');
  const input = form?.querySelector('input');
  const yesButton = root.querySelector('[data-feedback-answer="yes"]');
  const noButton = root.querySelector('[data-feedback-answer="no"]');
  const sendButton = form?.querySelector('[type="submit"]');
  let sending = false;

  const showOnly = (step) => {
    [ask, form, thanks].forEach((element) => {
      if (element) {
        element.hidden = element !== step;
      }
    });
  };

  // 보내는 중인지 기록하고 버튼을 막거나 푼다
  const setSending = (value) => {
    sending = value;
    [yesButton, noButton, sendButton].forEach((button) => {
      if (button) {
        button.disabled = value;
      }
    });
  };

  const submit = async (answer) => {
    // 막힌 버튼이 아니어도(Enter 키 등) 보내는 중이면 다시 보내지 않는다
    if (sending) {
      return;
    }
    setSending(true);
    if (error) {
      error.hidden = true;
    }
    try {
      await send(answer);
      showOnly(thanks);
    } catch {
      if (error) {
        error.hidden = false;
      }
    } finally {
      setSending(false);
    }
  };

  // 의견 칸을 닫고 처음 질문으로 돌아간다. 쓰던 내용과 오류 문구도 지워 다시 열면 처음 상태다
  const cancel = () => {
    if (input) {
      input.value = '';
    }
    if (error) {
      error.hidden = true;
    }
    showOnly(ask);
    noButton?.focus();
  };

  yesButton?.addEventListener('click', () => submit({ helpful: true }));
  noButton?.addEventListener('click', () => {
    showOnly(form);
    input?.focus();
  });
  root.querySelector('[data-feedback-cancel]')?.addEventListener('click', cancel);
  input?.addEventListener('keydown', (event) => {
    if (event.key === 'Escape') {
      cancel();
    }
  });
  form?.addEventListener('submit', (event) => {
    event.preventDefault();
    submit({ helpful: false, message: input?.value ?? '' });
  });
}
