export function applyLineCommandResult(currentLines, commandResult) {
  const source = commandResult && typeof commandResult === 'object'
    ? commandResult
    : {};

  let nextLines = Array.isArray(currentLines) ? currentLines : [];

  nextLines = removeLines(nextLines, source.deletedLineIds);
  nextLines = insertLine(nextLines, compactLines([
    source.nextBlankLine,
    source.createdBlankLine,
  ]));
  nextLines = applyRebalancedLines(nextLines, source.rebalancedLines);

  if (source.nextBlankLine) {
    nextLines = applyRebalancedLines(
      nextLines,
      source.nextBlankLine.rebalancedLines,
    );
  }

  if (source.createdBlankLine) {
    nextLines = applyRebalancedLines(
      nextLines,
      source.createdBlankLine.rebalancedLines,
    );
  }

  return stableSortBySortKey(nextLines);
}

export function updateLine(currentLines, updatedLinesFromServer) {
  const current = Array.isArray(currentLines) ? currentLines : [];
  const updates = Array.isArray(updatedLinesFromServer) ? updatedLinesFromServer : [];

  const updateMap = new Map();
  for (let index = 0; index < updates.length; index += 1) {
    const line = updates[index];
    if (hasValidId(line)) {
      updateMap.set(line.id, line);
    }
  }

  const currentIdSet = new Set();
  const updatedCurrent = current.map((line) => {
    if (hasValidId(line)) {
      currentIdSet.add(line.id);
    }

    const updatedLine = updateMap.get(line?.id);
    if (!updatedLine) {
      return line;
    }

    return {
      ...line,
      ...updatedLine,
    };
  });

  const insertedLines = [];
  for (let index = 0; index < updates.length; index += 1) {
    const line = updates[index];
    if (hasValidId(line) && !currentIdSet.has(line.id)) {
      insertedLines.push(line);
    }
  }

  return insertLine(updatedCurrent, insertedLines);
}

export function insertLine(currentLines, newLinesFromServer) {
  const current = Array.isArray(currentLines) ? currentLines : [];
  const newLines = compactLines(newLinesFromServer);

  if (newLines.length === 0) {
    return current;
  }

  const existingIdSet = new Set();
  for (let index = 0; index < current.length; index += 1) {
    const line = current[index];
    if (hasValidId(line)) {
      existingIdSet.add(line.id);
    }
  }

  const dedupedNewLines = [];
  for (let index = 0; index < newLines.length; index += 1) {
    const line = newLines[index];
    if (hasValidId(line) && !existingIdSet.has(line.id)) {
      existingIdSet.add(line.id);
      dedupedNewLines.push(line);
    }
  }

  if (dedupedNewLines.length === 0) {
    return current;
  }

  return stableSortBySortKey([...current, ...dedupedNewLines]);
}

export function removeLine(currentLines, lineId) {
  return removeLines(currentLines, [lineId]);
}

export function removeLines(currentLines, lineIds) {
  const current = Array.isArray(currentLines) ? currentLines : [];
  const idSet = new Set(
    (Array.isArray(lineIds) ? lineIds : [])
      .filter((id) => id != null)
      .map(String),
  );

  if (idSet.size === 0) {
    return current;
  }

  return current.filter((line) => !idSet.has(line?.id));
}

export function applyRebalancedLines(currentLines, rebalancedLines) {
  const current = Array.isArray(currentLines) ? currentLines : [];
  const rebalances = Array.isArray(rebalancedLines) ? rebalancedLines : [];

  if (rebalances.length === 0) {
    return current;
  }

  const sortKeyMap = new Map();
  for (let index = 0; index < rebalances.length; index += 1) {
    const item = rebalances[index];
    const lineId = item?.id ?? item?.lineId;
    const sortKey = item?.sortKey ?? item?.newSortKey ?? item?.sortKeyValue;

    if (lineId != null && Number.isFinite(Number(sortKey))) {
      sortKeyMap.set(String(lineId), Number(sortKey));
    }
  }

  if (sortKeyMap.size === 0) {
    return current;
  }

  return current.map((line) => {
    if (!hasValidId(line) || !sortKeyMap.has(line.id)) {
      return line;
    }

    const nextSortKey = sortKeyMap.get(line.id);
    if (line.sortKey === nextSortKey) {
      return line;
    }

    return {
      ...line,
      sortKey: nextSortKey,
    };
  });
}

function compactLines(lines) {
  const source = Array.isArray(lines) ? lines : [lines];

  return source
    .filter((line) => line && typeof line === 'object')
    .map(normalizeLine)
    .filter(hasValidId);
}

function normalizeLine(line) {
  return {
    id: String(line.id ?? line.lineId ?? ''),
    sortKey: normalizeSortKey(line.sortKey ?? line.sortkey ?? line.sortKeyValue),
    text: String(line.text ?? line.content ?? ''),
  };
}

function stableSortBySortKey(lines) {
  return lines
    .map((line, index) => ({ line, index }))
    .sort((left, right) => {
      const diff = normalizeSortKey(left.line?.sortKey) - normalizeSortKey(right.line?.sortKey);
      return diff !== 0 ? diff : left.index - right.index;
    })
    .map((entry) => entry.line);
}

function hasValidId(line) {
  return (
    line &&
    typeof line.id === 'string' &&
    line.id.trim().length > 0
  );
}

function normalizeSortKey(sortKey) {
  const normalized = Number(sortKey);
  return Number.isFinite(normalized) ? normalized : 0;
}
