import { memo, useCallback, useEffect, useRef, useState } from 'react';

export const DslLine = memo(function DslLine({
  line,
  lineNumber,
  pending = false,
  focusSequence = 0,
  onSubmit,
  onDelete,
}) {
  const [draft, setDraft] = useState(line?.text ?? '');
  const inputRef = useRef(null);

  useEffect(() => {
    setDraft(line?.text ?? '');
  }, [line?.id, line?.text]);

  useEffect(() => {
    if (!focusSequence || pending) {
      return;
    }

    focusInputAtEnd(inputRef.current);
  }, [focusSequence, pending]);

  const handleChange = useCallback((event) => {
    setDraft(event.target.value);
  }, []);

  const handleKeyDown = useCallback((event) => {
    if (event.key !== 'Enter' || event.shiftKey) {
      return;
    }

    event.preventDefault();
    onSubmit?.(line, draft);
  }, [draft, line, onSubmit]);

  const handleDelete = useCallback(() => {
    onDelete?.(line);
  }, [line, onDelete]);

  return (
    <div className="line-item" data-line-id={line?.id}>
      <div className="line-wrapper">
        <div className="line-number">{lineNumber}</div>
        <input
          ref={inputRef}
          className="input-field"
          value={draft}
          disabled={pending}
          onChange={handleChange}
          onKeyDown={handleKeyDown}
        />
        <button
          className="delete-line-btn"
          type="button"
          disabled={pending}
          aria-label="delete line"
          onClick={handleDelete}
        >
          X
        </button>
      </div>
      <div className={`response-msg${pending ? ' status-loading' : ''}`}>
        {pending ? 'Saving' : ''}
      </div>
    </div>
  );
}, arePropsEquivalent);

function arePropsEquivalent(previous, next) {
  return (
    previous.line === next.line &&
    previous.lineNumber === next.lineNumber &&
    previous.pending === next.pending &&
    previous.focusSequence === next.focusSequence &&
    previous.onSubmit === next.onSubmit &&
    previous.onDelete === next.onDelete
  );
}

function focusInputAtEnd(input) {
  if (!input) {
    return;
  }

  input.focus();

  const caretPosition = input.value.length;
  input.setSelectionRange(caretPosition, caretPosition);
}
