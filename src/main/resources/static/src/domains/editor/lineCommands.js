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
  const newLines = Array.isArray(newLinesFromServer) ? newLinesFromServer : [];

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
  const current = Array.isArray(currentLines) ? currentLines : [];
  return current.filter((line) => line?.id !== lineId);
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
