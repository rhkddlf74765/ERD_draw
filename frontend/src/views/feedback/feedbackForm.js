/**
 * 의견 보내기 화면(/feedback)의 양식을 움직인다.
 * 종류마다 내용 칸의 예시 문구를 바꾸고, 편집기에서 온 버그 신고일 때만 DSL 첨부를 보인다.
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
 * DSL 첨부 칸을 보일지 정한다. 편집기에서 온(?from=editor) 버그 신고이고, 로그인해서 작업 공간을 읽을 수 있을 때만이다.
 *
 * @param {{type: string, fromEditor: boolean, signedIn: boolean}} state
 * @returns {boolean}
 */
export function canAttachDsl({ type, fromEditor, signedIn }) {
  return type === 'bug' && fromEditor && signedIn;
}

/**
 * 양식에 동작을 붙인다.
 *
 * @param {Document} doc
 * @param {object} deps
 * @param {URLSearchParams} deps.params 주소의 검색 값
 * @param {boolean} deps.signedIn 로그인했는지
 * @param {(input: object) => Promise<unknown>} deps.send 양식 값을 받아 보내는 함수
 * @param {() => Promise<string>} deps.loadDsl 지금 작업 공간의 DSL 줄을 읽는 함수
 */
export function initFeedbackForm(doc, { params, signedIn, send, loadDsl }) {
  const form = doc.getElementById('feedback-form');
  if (!form) {
    return;
  }
  const message = doc.getElementById('feedback-message');
  const email = doc.getElementById('feedback-email');
  const attach = doc.getElementById('feedback-attach');
  const attachDsl = doc.getElementById('feedback-attach-dsl');
  const error = doc.getElementById('feedback-error');
  const submit = doc.getElementById('feedback-submit');
  const done = doc.getElementById('feedback-done');
  const fromEditor = params.get('from') === 'editor';
  const typeInputs = [...form.querySelectorAll('input[name="type"]')];

  const currentType = () => typeInputs.find((input) => input.checked)?.value ?? DEFAULT_TYPE;
  const refresh = () => {
    const type = currentType();
    message.placeholder = MESSAGE_PLACEHOLDERS[type];
    attach.hidden = !canAttachDsl({ type, fromEditor, signedIn });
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
      const withDsl = !attach.hidden && attachDsl.checked;
      await send({
        type: currentType(),
        message: message.value,
        email: email.value,
        page: params.get('page'),
        dsl: withDsl ? await loadDsl() : undefined,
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
