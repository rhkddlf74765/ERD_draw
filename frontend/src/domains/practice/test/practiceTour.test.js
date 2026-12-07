import { describe, expect, it } from 'vitest';
import { describeTour, normalizeLine, reduceTour, startTour } from '../practiceTour.js';
import { PRACTICE_STEPS } from '../practiceSteps.js';

const STEPS = [
  { id: 'entity', target: 'editor', title: 'Entity', line: 'Entity Student' },
  { id: 'key', target: 'editor', title: 'Key', line: 'id INT PK' },
  { id: 'look', target: 'erd', title: 'Look' },
  { id: 'relational', target: 'relational', title: 'Relational', completeWhen: 'relationalGenerated' },
  { id: 'done', target: 'none', title: 'Done' },
];

function stateAt(index) {
  return { index, feedback: null, finished: false };
}

describe('실습 진행 규칙', () => {
  describe('줄 입력 단계', () => {
    it('기대한 줄이 정상 저장되면 다음 단계로 넘어간다', () => {
      // given
      const state = stateAt(0);

      // when
      const next = reduceTour(STEPS, state, { type: 'lineSaved', text: 'Entity Student' });

      // then
      expect(next).toEqual({ index: 1, feedback: null, finished: false });
    });

    it('앞뒤 공백과 연속 공백이 달라도 같은 줄로 본다', () => {
      // given
      const state = stateAt(1);

      // when
      const next = reduceTour(STEPS, state, { type: 'lineSaved', text: '  id   INT  PK ' });

      // then
      expect(next.index).toBe(2);
    });

    it('대소문자가 다르면 같은 줄로 보지 않는다', () => {
      // given
      const state = stateAt(0);

      // when
      const next = reduceTour(STEPS, state, { type: 'lineSaved', text: 'entity Student' });

      // then
      expect(next.index).toBe(0);
    });

    it('다른 줄이 저장되면 단계는 그대로이고 기대하는 줄을 알려 준다', () => {
      // given
      const state = stateAt(0);

      // when
      const next = reduceTour(STEPS, state, { type: 'lineSaved', text: 'Entity Course' });

      // then
      expect(next.index).toBe(0);
      expect(next.feedback).toEqual({
        kind: 'mismatch',
        message: 'That line was saved, but this step expects: Entity Student',
      });
    });

    it('저장이 실패하면 단계는 그대로이고 오류 문구를 보여 준다', () => {
      // given
      const state = stateAt(1);
      const message = "[Line 2] 'INTT': read as the data type of attribute 'name', but it is not a supported data type";

      // when
      const next = reduceTour(STEPS, state, { type: 'lineFailed', message });

      // then
      expect(next).toEqual({ index: 1, feedback: { kind: 'error', message }, finished: false });
    });

    it('오류 뒤에 기대한 줄이 저장되면 알림이 사라지고 다음 단계로 넘어간다', () => {
      // given
      const failed = reduceTour(STEPS, stateAt(1), { type: 'lineFailed', message: 'error' });

      // when
      const next = reduceTour(STEPS, failed, { type: 'lineSaved', text: 'id INT PK' });

      // then
      expect(next).toEqual({ index: 2, feedback: null, finished: false });
    });
  });

  describe('줄을 기다리지 않는 단계', () => {
    it('읽기 단계에서는 줄이 저장되어도 단계가 바뀌지 않는다', () => {
      // given
      const state = stateAt(2);

      // when
      const next = reduceTour(STEPS, state, { type: 'lineSaved', text: 'Entity Course' });

      // then
      expect(next).toBe(state);
    });

    it('읽기 단계에서는 저장 실패를 알리지 않는다', () => {
      // given
      const state = stateAt(2);

      // when
      const next = reduceTour(STEPS, state, { type: 'lineFailed', message: 'error' });

      // then
      expect(next).toBe(state);
    });

    it('기다리던 화면 조건이 충족되면 다음 단계로 넘어간다', () => {
      // given
      const state = stateAt(3);

      // when
      const next = reduceTour(STEPS, state, { type: 'conditionMet', condition: 'relationalGenerated' });

      // then
      expect(next.index).toBe(4);
    });

    it('다른 화면 조건은 단계를 바꾸지 않는다', () => {
      // given
      const state = stateAt(3);

      // when
      const next = reduceTour(STEPS, state, { type: 'conditionMet', condition: 'sqlGenerated' });

      // then
      expect(next).toBe(state);
    });
  });

  describe('직접 이동', () => {
    it('건너뛰기는 줄을 입력하지 않아도 다음 단계로 넘긴다', () => {
      // given
      const state = stateAt(0);

      // when
      const next = reduceTour(STEPS, state, { type: 'skip' });

      // then
      expect(next.index).toBe(1);
    });

    it('이전으로 가면 알림이 사라진다', () => {
      // given
      const state = { index: 1, feedback: { kind: 'error', message: 'error' }, finished: false };

      // when
      const next = reduceTour(STEPS, state, { type: 'back' });

      // then
      expect(next).toEqual({ index: 0, feedback: null, finished: false });
    });

    it('첫 단계에서 이전으로 가도 첫 단계에 머문다', () => {
      // given
      const state = stateAt(0);

      // when
      const next = reduceTour(STEPS, state, { type: 'back' });

      // then
      expect(next.index).toBe(0);
    });

    it('마지막 단계에서 다음으로 가면 실습이 끝난다', () => {
      // given
      const state = stateAt(4);

      // when
      const next = reduceTour(STEPS, state, { type: 'next' });

      // then
      expect(next).toEqual({ index: 4, feedback: null, finished: true });
    });

    it('처음부터 다시 하면 첫 단계로 돌아간다', () => {
      // given
      const state = { index: 3, feedback: null, finished: true };

      // when
      const next = reduceTour(STEPS, state, { type: 'restart' });

      // then
      expect(next).toEqual({ index: 0, feedback: null, finished: false });
    });
  });

  describe('시작과 이어 하기', () => {
    it('빈 작업 공간이면 첫 단계부터 시작한다', () => {
      // given
      const options = { existingLines: [] };

      // when
      const state = startTour(STEPS, options);

      // then
      expect(state).toEqual({ index: 0, feedback: null, finished: false });
    });

    it('저장해 둔 위치에서 이어 간다', () => {
      // given
      const options = { savedIndex: 3, existingLines: ['Entity Student', 'id INT PK'] };

      // when
      const state = startTour(STEPS, options);

      // then
      expect(state.index).toBe(3);
    });

    it('저장해 둔 위치보다 앞의 줄이 작업 공간에 없으면 그 줄을 입력할 단계부터 시작한다', () => {
      // given
      const options = { savedIndex: 3, existingLines: ['Entity Student'] };

      // when
      const state = startTour(STEPS, options);

      // then
      expect(state.index).toBe(1);
    });

    it('저장해 둔 위치가 없으면 작업 공간에 없는 첫 줄의 단계부터 시작한다', () => {
      // given
      const options = { existingLines: ['Entity Student'] };

      // when
      const state = startTour(STEPS, options);

      // then
      expect(state.index).toBe(1);
    });

    it('모든 줄이 이미 있으면 마지막 줄 입력 단계의 다음 단계부터 시작한다', () => {
      // given
      const options = { existingLines: ['Entity Student', 'id INT PK'] };

      // when
      const state = startTour(STEPS, options);

      // then
      expect(state.index).toBe(2);
    });

    it('범위를 벗어난 저장 위치는 마지막 단계로 맞춘다', () => {
      // given
      const options = { savedIndex: 99, existingLines: ['Entity Student', 'id INT PK'] };

      // when
      const state = startTour(STEPS, options);

      // then
      expect(state.index).toBe(4);
    });
  });

  describe('화면용 정보', () => {
    it('줄 입력 단계는 몇 번째인지와 줄을 기다린다는 것을 알려 준다', () => {
      // given
      const state = stateAt(1);

      // when
      const view = describeTour(STEPS, state);

      // then
      expect(view).toMatchObject({ number: 2, total: 5, waitsForLine: true, waitsForCondition: false, isFirst: false, isLast: false });
    });

    it('화면 조건 단계는 조건을 기다린다는 것을 알려 준다', () => {
      // given
      const state = stateAt(3);

      // when
      const view = describeTour(STEPS, state);

      // then
      expect(view).toMatchObject({ waitsForLine: false, waitsForCondition: true });
    });
  });

  describe('줄 정리', () => {
    it('앞뒤 공백을 지우고 연속 공백을 하나로 맞춘다', () => {
      // given
      const text = '  Relation  Enroll   [Student MANY TOTAL] ';

      // when
      const normalized = normalizeLine(text);

      // then
      expect(normalized).toBe('Relation Enroll [Student MANY TOTAL]');
    });
  });

  describe('실습 단계 정의', () => {
    it('엔티티, 단일·복합·다중값 속성, 이항·N항 관계, 관계 속성을 모두 한 번 이상 입력한다', () => {
      // given
      const kinds = new Set(PRACTICE_STEPS.filter((step) => step.line).map((step) => step.kind));

      // when
      const required = ['Entity', 'Single attribute', 'Composite attribute', 'Multivalued attribute', 'Binary relationship', 'N-ary relationship', 'Relationship attribute'];

      // then
      expect([...kinds]).toEqual(expect.arrayContaining(required));
    });

    it('모든 단계는 줄, 화면 조건, 읽기 중 하나로 끝나고 가리킬 곳이 정해져 있다', () => {
      // given
      const targets = ['editor', 'erd', 'relational', 'sql', 'none'];

      // when
      const invalid = PRACTICE_STEPS.filter((step) => (step.line && step.completeWhen) || !targets.includes(step.target));

      // then
      expect(invalid).toEqual([]);
    });

    it('단계 id는 겹치지 않는다', () => {
      // given
      const ids = PRACTICE_STEPS.map((step) => step.id);

      // when
      const unique = new Set(ids);

      // then
      expect(unique.size).toBe(ids.length);
    });
  });
});
