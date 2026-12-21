/**
 * 의견 보내기 화면(/feedback)의 양식을 움직인다.
 * 종류마다 내용 칸의 예시 문구를 바꾼다.
 */

/** 종류별 내용 칸 예시 문구 */
export const MESSAGE_PLACEHOLDERS = Object.freeze({
  bug: 'What did you type, what did you expect, and what happened instead?',
  question: 'What are you trying to do, and where did you get stuck?',
  idea: 'What would you like to do that you cannot do today?',
  docs: 'Which page, and what is wrong or unclear?',
});

const DEFAULT_TYPE = 'bug';

/**
 * 주소의 ?type=를 양식의 종류로 바꾼다. 모르는 값이면 기본(bug)이다.
 *
 * @param {string|null} value
 * @returns {string}
 */
export function initialType(value) {
  if (value && Object.hasOwn(MESSAGE_PLACEHOLDERS, value)) {
    return value;
  }
  return DEFAULT_TYPE;
}

/**
 * 양식에 동작을 붙인다.
 *
 * @param {Document} doc
 * @param {object} deps
 * @param {URLSearchParams} deps.params 주소의 검색 값
 * @param {(input: object) => Promise<unknown>} deps.send 양식 값을 받아 보내는 함수
 */
export function initFeedbackForm(doc, { params, send }) {
  const form = doc.getElementById('feedback-form');
  if (!form) {
    return;
  }
  const message = doc.getElementById('feedback-message');
  const email = doc.getElementById('feedback-email');
  const error = doc.getElementById('feedback-error');
  const submit = doc.getElementById('feedback-submit');
  const done = doc.getElementById('feedback-done');
  const typeInputs = [...form.querySelectorAll('input[name="type"]')];

  const currentType = () => typeInputs.find((input) => input.checked)?.value ?? DEFAULT_TYPE;
  const refresh = () => {
    message.placeholder = MESSAGE_PLACEHOLDERS[currentType()];
  };

  const selected = initialType(params.get('type'));
  typeInputs.forEach((input) => {
    input.checked = input.value === selected;
    input.addEventListener('change', refresh);
  });
  refresh();

  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    error.hidden = true;
    if (message.value.trim() === '') {
      showError(error, 'Please write a message.');
      message.focus();
      return;
    }
    submit.disabled = true;
    try {
      await send({
        type: currentType(),
        message: message.value,
        email: email.value,
        page: params.get('page'),
      });
      form.hidden = true;
      done.hidden = false;
    } catch {
      showError(error, 'Could not send your feedback. Please try again.');
    } finally {
      submit.disabled = false;
    }
  });
}

/**
 * 양식 아래에 오류 문구를 보인다.
 *
 * @param {HTMLElement} element
 * @param {string} text
 */
function showError(element, text) {
  element.textContent = text;
  element.hidden = false;
}
