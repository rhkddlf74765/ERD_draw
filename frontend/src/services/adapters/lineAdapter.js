import { createLineObject } from '../../domains/editor/line.js';

export function normalizeLineDto(line) {
  const source = line && typeof line === 'object' ? line : {};

  return createLineObject(
    source.id ?? source.lineId,
    source.sortKey ?? source.sortkey ?? source.sortKeyValue,
    source.text ?? source.content,
  );
}

export function normalizeLinesDto(lines) {
  if (!Array.isArray(lines)) {
    return [];
  }

  return lines.map(normalizeLineDto);
}

export function adaptLineCommandResult(lineResult) {
  const source = lineResult && typeof lineResult === 'object' ? lineResult : {};

  return {
    isSuccess: source.isSuccess === true,
    nextBlankLine: normalizeBlankLine(source.nextBlankLine),
    createdBlankLine: normalizeBlankLine(source.createdBlankLine),
    deletedLineIds: normalizeIdArray(source.deletedLineIds),
    rebalancedLines: normalizeRebalancedLines(source.rebalancedLines),
  };
}

function normalizeBlankLine(blankLine) {
  if (!blankLine || typeof blankLine !== 'object') {
    return null;
  }

  return {
    id: String(blankLine.id ?? blankLine.lineId ?? ''),
    sortKey: normalizeSortKey(
      blankLine.sortKey ??
      blankLine.sortkey ??
      blankLine.sortKeyValue,
    ),
    text: String(blankLine.text ?? blankLine.content ?? ''),
    rebalancedLines: normalizeRebalancedLines(blankLine.rebalancedLines),
  };
}

function normalizeRebalancedLines(rebalancedLines) {
  if (!Array.isArray(rebalancedLines)) {
    return [];
  }

  const result = [];

  for (let index = 0; index < rebalancedLines.length; index += 1) {
    const item = rebalancedLines[index];
    const source = item && typeof item === 'object' ? item : {};
    const lineId = source.id ?? source.lineId;
    const sortKey = source.sortKey ?? source.newSortKey ?? source.sortKeyValue;

    if (lineId == null || !Number.isFinite(Number(sortKey))) {
      continue;
    }

    result.push({
      lineId: String(lineId),
      newSortKey: Number(sortKey),
    });
  }

  return result;
}

function normalizeIdArray(value) {
  if (!Array.isArray(value)) {
    return [];
  }

  const result = [];

  for (let index = 0; index < value.length; index += 1) {
    const id = value[index];

    if (id != null) {
      result.push(String(id));
    }
  }

  return result;
}

function normalizeSortKey(sortKey) {
  const normalized = Number(sortKey);
  return Number.isFinite(normalized) ? normalized : 0;
}
