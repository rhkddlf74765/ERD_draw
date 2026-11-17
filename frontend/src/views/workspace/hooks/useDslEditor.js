import { useCallback, useMemo, useState } from 'react';
import { sortLines } from '../../../domains/editor/editorState.js';

export function useDslEditor({
  lines = [],
  lineNumbers = {},
  submitLine,
  removeLine,
} = {}) {
  const editableLines = useMemo(() => sortLines(lines), [lines]);
  const [focusRequest, setFocusRequest] = useState(null);

  const handleLineSubmit = useCallback((line, nextText) => {
    if (!submitLine || !line) {
      return Promise.resolve(null);
    }

    const request = {
      lineId: line.id,
      lineNumber: lineNumbers[line.id],
      content: String(nextText ?? ''),
      sortKey: line.sortKey,
    };

    return submitLine(request, {
      optimisticLine: {
        ...line,
        text: request.content,
      },
    }).then((result) => {
      requestNextLineFocus(result, line.id, editableLines, setFocusRequest);
      return result;
    });
  }, [editableLines, lineNumbers, submitLine]);

  const handleLineDelete = useCallback((line) => {
    if (!removeLine || !line) {
      return Promise.resolve(null);
    }

    return removeLine({ lineId: line.id });
  }, [removeLine]);

  const getLineNumber = useCallback((lineId) => {
    return lineNumbers[lineId] ?? '';
  }, [lineNumbers]);

  const getFocusSequence = useCallback((lineId) => {
    if (!focusRequest || String(lineId) !== focusRequest.lineId) {
      return 0;
    }

    return focusRequest.sequence;
  }, [focusRequest]);

  return {
    lines: editableLines,
    handleLineSubmit,
    handleLineDelete,
    getLineNumber,
    getFocusSequence,
  };
}

function findNextLineId(lines, currentLineId) {
  const currentId = String(currentLineId ?? '');

  if (!currentId) {
    return null;
  }

  for (let index = 0; index < lines.length; index += 1) {
    if (String(lines[index]?.id) !== currentId) {
      continue;
    }

    return lines[index + 1]?.id ? String(lines[index + 1].id) : null;
  }

  return null;
}

function requestNextLineFocus(result, currentLineId, editableLines, setFocusRequest) {
  const nextLineId = resolveNextFocusLineId(result, currentLineId, editableLines);

  if (!nextLineId) {
    return;
  }

  setFocusRequest((currentRequest) => ({
    lineId: nextLineId,
    sequence: (currentRequest?.sequence ?? 0) + 1,
  }));
}

function resolveNextFocusLineId(result, currentLineId, editableLines) {
  const blankLineId = resolveCreatedBlankLineId(result?.lineCommand);

  if (blankLineId) {
    return blankLineId;
  }

  return findNextLineId(editableLines, currentLineId);
}

function resolveCreatedBlankLineId(lineCommand) {
  const nextBlankLineId = normalizeLineId(lineCommand?.nextBlankLine?.id);

  if (nextBlankLineId) {
    return nextBlankLineId;
  }

  return normalizeLineId(lineCommand?.createdBlankLine?.id);
}

function normalizeLineId(lineId) {
  const normalized = String(lineId ?? '');
  return normalized.trim().length > 0 ? normalized : null;
}
