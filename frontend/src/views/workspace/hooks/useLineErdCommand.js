import { useCallback, useMemo, useRef, useState } from 'react';
import { adaptErdCommandResponse } from '../../../services/adapters/erdCommandResponseAdapter.js';
import {
  deleteLine as requestDeleteLine,
  upsertLine as requestUpsertLine,
} from '../../../services/lineApi.js';
import { applyLineCommandResult, updateLine } from '../../../domains/editor/lineCommands.js';
import { calculateLineNumbers, sortLines } from '../../../domains/editor/editorState.js';
import { createEmptyDiagram } from '../../../domains/erd/erdDiagram.js';
import { applyDiagramStructureChanged } from '../../../domains/erd/erdDiagramPatch.js';

const DEFAULT_LINE_API = {
  upsertLine: requestUpsertLine,
  deleteLine: requestDeleteLine,
};

export function useLineErdCommand({
  workspaceId,
  initialLines = [],
  initialErdData = createEmptyDiagram(),
  lineApi = DEFAULT_LINE_API,
  onError,
} = {}) {
  const [lines, setLines] = useState(() => sortLines(initialLines));
  const [erdData, setErdData] = useState(initialErdData);
  const [pendingLineIds, setPendingLineIds] = useState(() => new Set());
  const [lastError, setLastError] = useState(null);
  const queueRef = useRef(Promise.resolve());

  const lineNumbers = useMemo(() => calculateLineNumbers(lines), [lines]);

  const applyServerResponse = useCallback((rawResponse) => {
    const adapted = adaptErdCommandResponse(rawResponse);

    setLines((currentLines) => {
      const nextLines = resolveNextLines(currentLines, adapted);
      return areLinesEquivalent(currentLines, nextLines) ? currentLines : nextLines;
    });

    setErdData((currentDiagram) => {
      const nextDiagram = applyDiagramStructureChanged(currentDiagram, adapted.erdPatch);
      return areDiagramsEquivalent(currentDiagram, nextDiagram) ? currentDiagram : nextDiagram;
    });

    setLastError(null);

    return adapted;
  }, []);

  const submitLine = useCallback((request, options = {}) => enqueueCommand(queueRef, async () => {
    assertWorkspaceSelected(workspaceId);
    markPendingLine(setPendingLineIds, request?.lineId, true);

    try {
      applyOptimisticLine(setLines, options.optimisticLine);
      const response = await lineApi.upsertLine(workspaceId, request, options);
      return applyServerResponse(response);
    } catch (error) {
      setLastError(error);
      onError?.(error);
      throw error;
    } finally {
      markPendingLine(setPendingLineIds, request?.lineId, false);
    }
  }), [applyServerResponse, lineApi, onError, workspaceId]);

  const removeLine = useCallback((request, options = {}) => enqueueCommand(queueRef, async () => {
    assertWorkspaceSelected(workspaceId);
    markPendingLine(setPendingLineIds, request?.lineId, true);

    try {
      const response = await lineApi.deleteLine(workspaceId, request, options);
      return applyServerResponse(response);
    } catch (error) {
      setLastError(error);
      onError?.(error);
      throw error;
    } finally {
      markPendingLine(setPendingLineIds, request?.lineId, false);
    }
  }), [applyServerResponse, lineApi, onError, workspaceId]);

  const replaceWorkspaceState = useCallback((nextState = {}) => {
    setLines((currentLines) => {
      const nextLines = sortLines(nextState.lines);
      return areLinesEquivalent(currentLines, nextLines) ? currentLines : nextLines;
    });

    setErdData((currentDiagram) => {
      const nextDiagram = nextState.erdData ?? createEmptyDiagram();
      return areDiagramsEquivalent(currentDiagram, nextDiagram) ? currentDiagram : nextDiagram;
    });
  }, []);

  const replaceErdData = useCallback((nextDiagram) => {
    setErdData((currentDiagram) => resolveChangedDiagram(currentDiagram, nextDiagram));
  }, []);

  return {
    lines,
    lineNumbers,
    erdData,
    pendingLineIds,
    lastError,
    submitLine,
    removeLine,
    applyServerResponse,
    replaceWorkspaceState,
    replaceErdData,
  };
}

function enqueueCommand(queueRef, task) {
  const run = queueRef.current.then(task, task);
  queueRef.current = run.catch(() => {});
  return run;
}

function resolveNextLines(currentLines, adapted) {
  if (adapted.lines.length > 0) {
    return sortLines(updateLine(currentLines, adapted.lines));
  }

  return applyLineCommandResult(currentLines, adapted.lineCommand);
}

function applyOptimisticLine(setLines, optimisticLine) {
  if (!optimisticLine) {
    return;
  }

  setLines((currentLines) => {
    const nextLines = sortLines(updateLine(currentLines, [optimisticLine]));
    return areLinesEquivalent(currentLines, nextLines) ? currentLines : nextLines;
  });
}

function markPendingLine(setPendingLineIds, lineId, pending) {
  if (lineId == null) {
    return;
  }

  setPendingLineIds((currentIds) => {
    const id = String(lineId);
    const alreadyPending = currentIds.has(id);

    if (pending && alreadyPending) {
      return currentIds;
    }

    if (!pending && !alreadyPending) {
      return currentIds;
    }

    const nextIds = new Set(currentIds);

    if (pending) {
      nextIds.add(id);
    } else {
      nextIds.delete(id);
    }

    return nextIds;
  });
}

function assertWorkspaceSelected(workspaceId) {
  if (workspaceId == null || String(workspaceId).trim().length === 0) {
    throw new Error('workspaceId is required');
  }
}

function areLinesEquivalent(leftLines, rightLines) {
  const left = Array.isArray(leftLines) ? leftLines : [];
  const right = Array.isArray(rightLines) ? rightLines : [];

  if (left.length !== right.length) {
    return false;
  }

  for (let index = 0; index < left.length; index += 1) {
    if (!areLineValuesEquivalent(left[index], right[index])) {
      return false;
    }
  }

  return true;
}

function areLineValuesEquivalent(left, right) {
  return (
    left?.id === right?.id &&
    left?.sortKey === right?.sortKey &&
    left?.text === right?.text
  );
}

function areDiagramsEquivalent(leftDiagram, rightDiagram) {
  const left = normalizeDiagram(leftDiagram);
  const right = normalizeDiagram(rightDiagram);

  return (
    areCollectionEquivalent(left.nodes, right.nodes) &&
    areCollectionEquivalent(left.edges, right.edges) &&
    areViewportsEquivalent(left.viewport, right.viewport)
  );
}

function resolveChangedDiagram(currentDiagram, nextDiagram) {
  if (areDiagramsEquivalent(currentDiagram, nextDiagram)) {
    return currentDiagram;
  }

  return nextDiagram;
}

function normalizeDiagram(diagram) {
  if (!diagram || typeof diagram !== 'object') {
    return createEmptyDiagram();
  }

  return {
    nodes: Array.isArray(diagram.nodes) ? diagram.nodes : [],
    edges: Array.isArray(diagram.edges) ? diagram.edges : [],
    viewport: diagram.viewport,
  };
}

function areViewportsEquivalent(left, right) {
  if (left === right) {
    return true;
  }

  if (!left || !right || typeof left !== 'object' || typeof right !== 'object') {
    return false;
  }

  return (
    Number(left.x) === Number(right.x) &&
    Number(left.y) === Number(right.y) &&
    Number(left.width) === Number(right.width) &&
    Number(left.height) === Number(right.height)
  );
}

function areCollectionEquivalent(leftItems, rightItems) {
  if (leftItems.length !== rightItems.length) {
    return false;
  }

  for (let index = 0; index < leftItems.length; index += 1) {
    if (!areObjectsEquivalent(leftItems[index], rightItems[index])) {
      return false;
    }
  }

  return true;
}

function areObjectsEquivalent(left, right) {
  if (left === right) {
    return true;
  }

  if (!left || !right || typeof left !== 'object' || typeof right !== 'object') {
    return false;
  }

  const leftKeys = Object.keys(left);
  const rightKeys = Object.keys(right);

  if (leftKeys.length !== rightKeys.length) {
    return false;
  }

  for (let index = 0; index < leftKeys.length; index += 1) {
    const key = leftKeys[index];

    if (left[key] !== right[key]) {
      return false;
    }
  }

  return true;
}
