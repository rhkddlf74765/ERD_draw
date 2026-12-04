/**
 * 단계별 실습의 안내 팝업. 지금 단계의 설명, 입력할 줄, 오류 안내와 이동 버튼을 보여 준다.
 * 화면의 어느 부분을 가리키는지는 편집기 전체에 붙는 data-practice-target과 CSS가 맡는다.
 * 끝냈을 때와 중간에 나갈 때는 홈(작업 공간 선택 화면)으로 돌아간다.
 */
export function PracticeGuide({
  view,
  feedback,
  finished = false,
  busy = false,
  onInsert,
  onNext,
  onBack,
  onSkip,
  onRestart,
  onExit,
}) {
  const { step, number, total, waitsForLine, waitsForCondition, isFirst, isLast } = view;
  const placement = resolvePlacement(step?.target);

  if (finished) {
    return (
      <section className="practice-guide practice-center" role="dialog" aria-label="Practice guide">
        <span className="practice-kind">Done · {total} / {total}</span>
        <h2 className="practice-title">Practice complete</h2>
        <p className="practice-body">Go back to your workspaces and start your own design, or run the practice again from the beginning.</p>
        <div className="practice-actions">
          <button type="button" className="practice-secondary" onClick={onRestart} disabled={busy}>Start over</button>
          <button type="button" className="practice-primary" onClick={onExit}>Back to home</button>
        </div>
      </section>
    );
  }

  return (
    <section className={`practice-guide practice-${placement}`} role="dialog" aria-label="Practice guide" aria-live="polite">
      <div className="practice-header">
        <span className="practice-kind">{step.kind} · {number} / {total}</span>
        <button type="button" className="practice-link" onClick={onExit}>Exit to home</button>
      </div>
      <div className="practice-progress" aria-hidden="true">
        <div className="practice-progress-bar" style={{ width: `${Math.round((number / total) * 100)}%` }} />
      </div>
      <h2 className="practice-title">{step.title}</h2>
      <p className="practice-body">{step.body}</p>

      {waitsForLine ? (
        <>
          <code className="practice-code">{step.line}</code>
          <span className="practice-hint">Type it in the empty line and press Enter. The guide moves on once the line is saved.</span>
        </>
      ) : null}

      {waitsForCondition ? (
        <span className="practice-hint">The guide moves on once the panel shows its result.</span>
      ) : null}

      {feedback ? (
        <p className={feedback.kind === 'error' ? 'practice-error' : 'practice-notice'} role="status">{feedback.message}</p>
      ) : null}

      <div className="practice-actions">
        <button type="button" className="practice-secondary" onClick={onBack} disabled={isFirst || busy}>Back</button>
        <button type="button" className="practice-secondary" onClick={onRestart} disabled={busy}>Start over</button>
        {renderForward({ waitsForLine, waitsForCondition, isLast, busy, onInsert, onNext, onSkip })}
      </div>
    </section>
  );
}

/**
 * 앞으로 가는 버튼을 단계 종류에 맞게 고른다.
 * 줄 입력 단계는 대신 입력해 주는 버튼과 건너뛰기, 조건 단계는 건너뛰기, 읽기 단계는 다음(마지막이면 끝내기)이다.
 */
function renderForward({ waitsForLine, waitsForCondition, isLast, busy, onInsert, onNext, onSkip }) {
  if (waitsForLine) {
    return (
      <>
        <button type="button" className="practice-secondary" onClick={onSkip} disabled={busy}>Skip</button>
        <button type="button" className="practice-primary" onClick={onInsert} disabled={busy}>Insert for me</button>
      </>
    );
  }

  if (waitsForCondition) {
    return <button type="button" className="practice-primary" onClick={onSkip} disabled={busy}>Skip</button>;
  }

  return (
    <button type="button" className="practice-primary" onClick={onNext} disabled={busy}>
      {isLast ? 'Finish' : 'Next'}
    </button>
  );
}

/**
 * 팝업 위치를 정한다. 입력 단계는 편집기를 가리지 않게 오른쪽 위, 결과를 보는 단계는 결과를 가리지 않게 왼쪽 아래에 둔다.
 */
function resolvePlacement(target) {
  if (target === 'editor') {
    return 'right';
  }

  if (target === 'none') {
    return 'center';
  }

  return 'left';
}
