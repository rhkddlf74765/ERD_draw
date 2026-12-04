import { useCallback, useEffect, useMemo, useReducer, useState } from 'react';
import { PRACTICE_STEPS } from '../../../domains/practice/practiceSteps.js';
import { describeTour, reduceTour, startTour } from '../../../domains/practice/practiceTour.js';

const STORAGE_PREFIX = 'erd-practice:';

/**
 * 편집기에서 단계별 실습을 진행한다. 진행 규칙은 practiceTour.js에 있고, 이 훅은 화면 사건을 규칙에 전달하고 위치를 기억한다.
 *
 * @param {object} options
 * @param {boolean} options.enabled 실습 중인지. false면 아무 사건도 반영하지 않는다
 * @param {string|number} options.workspaceId 작업 공간 id. 진행 위치를 작업 공간마다 따로 기억한다
 * @param {Array<{text: string}>} options.initialLines 처음 열 때 작업 공간에 있던 줄. 이어 할 위치를 정하는 데 쓴다
 * @param {{relationalGenerated: boolean, sqlGenerated: boolean}} options.conditions 화면 상태 조건
 * @returns {object} 실습 상태와 조작 함수
 */
export function usePracticeTour({
  enabled = false,
  workspaceId,
  initialLines = [],
  conditions = {},
  steps = PRACTICE_STEPS,
} = {}) {
  const storageKey = `${STORAGE_PREFIX}${workspaceId}`;
  const [open, setOpen] = useState(enabled);
  const [state, dispatch] = useReducer(
    (current, event) => reduceTour(steps, current, event),
    undefined,
    () => startTour(steps, {
      savedIndex: readSavedIndex(storageKey),
      existingLines: initialLines.map((line) => line?.text ?? ''),
    }),
  );

  const view = useMemo(() => describeTour(steps, state), [state, steps]);
  const active = enabled && open;

  useEffect(() => {
    if (active) {
      writeSavedIndex(storageKey, state.index);
    }
  }, [active, state.index, storageKey]);

  // 관계 모델·SQL 단계는 사용자가 생성 버튼을 누른 결과로 끝난다
  const awaited = view.step?.completeWhen;
  const awaitedMet = Boolean(awaited && conditions[awaited]);
  useEffect(() => {
    if (active && awaitedMet) {
      dispatch({ type: 'conditionMet', condition: awaited });
    }
  }, [active, awaited, awaitedMet]);

  const notifyLineSaved = useCallback((text) => {
    if (active) {
      dispatch({ type: 'lineSaved', text });
    }
  }, [active]);

  const notifyLineFailed = useCallback((message) => {
    if (active) {
      dispatch({ type: 'lineFailed', message });
    }
  }, [active]);

  const next = useCallback(() => dispatch({ type: 'next' }), []);
  const back = useCallback(() => dispatch({ type: 'back' }), []);
  const skip = useCallback(() => dispatch({ type: 'skip' }), []);
  const restart = useCallback(() => dispatch({ type: 'restart' }), []);
  const close = useCallback(() => {
    setOpen(false);
    removePracticeQuery();
  }, []);

  return {
    active,
    state,
    view,
    notifyLineSaved,
    notifyLineFailed,
    next,
    back,
    skip,
    restart,
    close,
  };
}

/**
 * 저장해 둔 실습 위치를 읽는다. 저장소를 쓸 수 없거나 값이 없으면 undefined다.
 *
 * @param {string} key 저장 키
 * @returns {number|undefined} 단계 위치
 */
function readSavedIndex(key) {
  try {
    const raw = window.localStorage.getItem(key);
    const value = raw === null ? Number.NaN : Number(raw);
    return Number.isInteger(value) ? value : undefined;
  } catch {
    return undefined;
  }
}

/**
 * 실습 위치를 저장한다. 사생활 보호 모드처럼 저장소를 쓸 수 없으면 조용히 넘어간다(이어 하기만 안 될 뿐이다).
 *
 * @param {string} key 저장 키
 * @param {number} index 단계 위치
 */
function writeSavedIndex(key, index) {
  try {
    window.localStorage.setItem(key, String(index));
  } catch {
    // 저장하지 못해도 실습은 계속한다
  }
}

/**
 * 주소의 practice 표시를 지운다. 실습을 닫은 뒤 새로고침해도 다시 열리지 않게 하기 위해서다.
 */
function removePracticeQuery() {
  const url = new URL(window.location.href);

  if (!url.searchParams.has('practice')) {
    return;
  }

  url.searchParams.delete('practice');
  window.history.replaceState(null, '', `${url.pathname}${url.search}${url.hash}`);
}
