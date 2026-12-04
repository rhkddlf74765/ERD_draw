/**
 * 단계별 실습의 진행 규칙. 화면과 저장소를 모르는 순수 함수만 둔다.
 *
 * 상태: { index, feedback, finished }
 * - index: 지금 단계의 위치(0부터)
 * - feedback: 지금 단계에서 보여 줄 알림. null 또는 { kind: 'error' | 'mismatch', message }
 * - finished: 마지막 단계까지 끝났는지
 */

/**
 * 비교용으로 줄을 정리한다. 앞뒤 공백을 지우고 연속된 공백을 하나로 맞춘다.
 * 대소문자는 그대로 비교한다. DSL 키워드가 대소문자를 구분하기 때문이다.
 *
 * @param {string} text 입력한 줄
 * @returns {string} 정리한 줄
 */
export function normalizeLine(text) {
  return String(text ?? '').trim().replace(/\s+/g, ' ');
}

/**
 * 실습을 시작하거나 이어 갈 상태를 만든다.
 * 저장해 둔 위치가 있어도, 그 앞 단계의 줄이 작업 공간에 없으면 그 줄을 입력할 단계부터 시작한다.
 * 다른 브라우저에서 이어 하거나 줄을 지운 경우에도 단계와 작업 공간 내용이 어긋나지 않게 하기 위해서다.
 *
 * @param {Array<object>} steps 단계 정의
 * @param {{ savedIndex?: number, existingLines?: string[] }} [options] 저장해 둔 위치, 작업 공간에 이미 있는 줄
 * @returns {{ index: number, feedback: null, finished: boolean }} 시작 상태
 */
export function startTour(steps, { savedIndex, existingLines = [] } = {}) {
  const present = new Set(existingLines.map(normalizeLine));
  const firstMissing = findFirstMissingLineStep(steps, present);

  if (!Number.isInteger(savedIndex)) {
    return { index: firstMissing === -1 ? stepAfterLastLine(steps) : firstMissing, feedback: null, finished: false };
  }

  const saved = clampIndex(steps, savedIndex);
  const missingBeforeSaved = firstMissing !== -1 && firstMissing < saved;

  return { index: missingBeforeSaved ? firstMissing : saved, feedback: null, finished: false };
}

/**
 * 사건 하나를 반영한 다음 상태를 돌려준다. 원래 상태는 바꾸지 않는다.
 *
 * 사건 종류:
 * - lineSaved { text }: 줄이 정상 저장됨. 지금 단계의 줄과 같으면 다음 단계로, 다르면 안내만 한다
 * - lineFailed { message }: 줄 저장이 실패함(문법 오류 등). 단계는 그대로다
 * - conditionMet { condition }: 화면 상태 조건 충족(relationalGenerated, sqlGenerated)
 * - next, skip: 다음 단계로. 마지막 단계에서는 끝낸다
 * - back: 이전 단계로
 * - restart: 처음 단계로
 *
 * @param {Array<object>} steps 단계 정의
 * @param {{ index: number, feedback: object|null, finished: boolean }} state 지금 상태
 * @param {{ type: string, text?: string, message?: string, condition?: string }} event 사건
 * @returns {{ index: number, feedback: object|null, finished: boolean }} 다음 상태
 */
export function reduceTour(steps, state, event) {
  const step = steps[state.index];

  switch (event?.type) {
    case 'lineSaved':
      return onLineSaved(steps, state, step, event.text);
    case 'lineFailed':
      return onLineFailed(state, step, event.message);
    case 'conditionMet':
      return step?.completeWhen && step.completeWhen === event.condition ? advance(steps, state) : state;
    case 'next':
    case 'skip':
      return advance(steps, state);
    case 'back':
      return { index: clampIndex(steps, state.index - 1), feedback: null, finished: false };
    case 'restart':
      return { index: 0, feedback: null, finished: false };
    default:
      return state;
  }
}

/**
 * 지금 단계와 진행 정도를 화면이 쓰기 좋은 형태로 돌려준다.
 *
 * @param {Array<object>} steps 단계 정의
 * @param {{ index: number, feedback: object|null, finished: boolean }} state 지금 상태
 * @returns {{ step: object, number: number, total: number, waitsForLine: boolean, waitsForCondition: boolean, isLast: boolean, isFirst: boolean }} 화면용 정보
 */
export function describeTour(steps, state) {
  const step = steps[state.index];

  return {
    step,
    number: state.index + 1,
    total: steps.length,
    waitsForLine: Boolean(step?.line),
    waitsForCondition: Boolean(step?.completeWhen),
    isFirst: state.index === 0,
    isLast: state.index === steps.length - 1,
  };
}

/**
 * 줄이 정상 저장되었을 때의 다음 상태를 정한다.
 * 줄을 기다리지 않는 단계에서는 아무것도 바꾸지 않는다. 사용자가 실습과 상관없는 줄을 고칠 수도 있기 때문이다.
 *
 * @param {Array<object>} steps 단계 정의
 * @param {object} state 지금 상태
 * @param {object|undefined} step 지금 단계
 * @param {string} text 저장된 줄
 * @returns {object} 다음 상태
 */
function onLineSaved(steps, state, step, text) {
  if (!step?.line) {
    return state;
  }

  if (normalizeLine(text) === normalizeLine(step.line)) {
    return advance(steps, state);
  }

  return {
    ...state,
    feedback: { kind: 'mismatch', message: `That line was saved, but this step expects: ${step.line}` },
  };
}

/**
 * 줄 저장이 실패했을 때의 다음 상태를 정한다. 단계는 그대로 두고 서버가 준 오류 문구를 보여 준다.
 *
 * @param {object} state 지금 상태
 * @param {object|undefined} step 지금 단계
 * @param {string} message 오류 문구
 * @returns {object} 다음 상태
 */
function onLineFailed(state, step, message) {
  if (!step?.line) {
    return state;
  }

  return {
    ...state,
    feedback: { kind: 'error', message: String(message || 'The line could not be saved.') },
  };
}

/**
 * 다음 단계로 넘어간다. 마지막 단계면 끝난 상태로 둔다.
 *
 * @param {Array<object>} steps 단계 정의
 * @param {object} state 지금 상태
 * @returns {object} 다음 상태
 */
function advance(steps, state) {
  if (state.index >= steps.length - 1) {
    return { index: steps.length - 1, feedback: null, finished: true };
  }

  return { index: state.index + 1, feedback: null, finished: false };
}

/**
 * 작업 공간에 아직 없는 줄을 입력해야 하는 첫 단계의 위치를 찾는다.
 *
 * @param {Array<object>} steps 단계 정의
 * @param {Set<string>} present 작업 공간에 있는 줄(정리한 형태)
 * @returns {number} 단계 위치. 모두 있으면 -1
 */
function findFirstMissingLineStep(steps, present) {
  return steps.findIndex((step) => step.line && !present.has(normalizeLine(step.line)));
}

/**
 * 마지막 줄 입력 단계의 바로 다음 단계 위치를 돌려준다.
 * 줄을 모두 입력한 작업 공간이면 다이어그램·관계 모델·SQL 보기부터 이어 가게 하기 위해서다.
 *
 * @param {Array<object>} steps 단계 정의
 * @returns {number} 단계 위치
 */
function stepAfterLastLine(steps) {
  const lastLineStep = steps.reduce((last, step, position) => (step.line ? position : last), -1);
  return clampIndex(steps, lastLineStep + 1);
}

/**
 * 단계 위치를 0부터 마지막 단계 사이로 맞춘다.
 *
 * @param {Array<object>} steps 단계 정의
 * @param {number} index 위치
 * @returns {number} 맞춘 위치
 */
function clampIndex(steps, index) {
  return Math.max(0, Math.min(steps.length - 1, index));
}
