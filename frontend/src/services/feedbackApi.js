import { requestJson } from './httpClient.js';

export const FEEDBACK_PATH = '/api/feedback';

/** 의견 종류. 문서 페이지의 "Was this page helpful?"은 page로 보낸다 */
export const FEEDBACK_TYPES = Object.freeze(['bug', 'question', 'idea', 'docs', 'page']);

/**
 * 화면에서 모은 값으로 서버에 보낼 의견 본문을 만든다. 빈 값은 null로 바꾸고, 없는 항목(dsl, helpful)은 넣지 않는다.
 *
 * @param {object} input
 * @param {string} input.type FEEDBACK_TYPES 중 하나
 * @param {string} [input.message] 사용자가 쓴 내용
 * @param {string} [input.email] 답장 받을 이메일
 * @param {string} input.pageUrl 의견을 보낸 화면(또는 보고 대상 문서)의 주소
 * @param {string} input.userAgent 브라우저와 운영체제
 * @param {string|null} [input.appVersion] 앱 버전. 아직 알 방법이 없어 null
 * @param {string} [input.dsl] 첨부한 작업 공간의 DSL 줄 (줄바꿈으로 이은 것)
 * @param {boolean} [input.helpful] 문서 페이지 의견일 때 Yes면 true, No면 false
 * @returns {object} POST /api/feedback 본문
 * @throws {Error} 알 수 없는 종류인 경우
 */
export function buildFeedbackPayload(input) {
  if (!FEEDBACK_TYPES.includes(input.type)) {
    throw new Error(`unknown feedback type: ${input.type}`);
  }

  const payload = {
    type: input.type,
    message: blankToNull(input.message),
    email: blankToNull(input.email),
    pageUrl: input.pageUrl,
    userAgent: input.userAgent,
    appVersion: input.appVersion ?? null,
  };

  if (typeof input.dsl === 'string') {
    payload.dsl = input.dsl;
  }
  if (typeof input.helpful === 'boolean') {
    payload.helpful = input.helpful;
  }
  return payload;
}

/**
 * 의견을 서버에 보낸다. 모든 화면(페이지 의견 위젯, /feedback)이 이 함수 하나로 보낸다.
 *
 * @param {object} payload buildFeedbackPayload가 만든 본문
 * @returns {Promise<unknown>} 서버 응답
 * @throws {HttpError} 서버가 받지 않은 경우
 */
export function sendFeedback(payload) {
  return requestJson(FEEDBACK_PATH, { method: 'POST', body: payload });
}

/**
 * 앞뒤 공백을 지우고, 비었으면 null로 바꾼다.
 *
 * @param {string|undefined|null} value
 * @returns {string|null}
 */
function blankToNull(value) {
  const trimmed = String(value ?? '').trim();
  return trimmed === '' ? null : trimmed;
}
