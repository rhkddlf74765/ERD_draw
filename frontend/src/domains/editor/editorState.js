 
export function sortLines(lines) {
  const safeLines = Array.isArray(lines) ? lines : [];

  return safeLines
    .map((line, index) => ({ line, index }))
    .sort((left, right) => {
      const diff = normalizeSortKey(left.line?.sortKey) - normalizeSortKey(right.line?.sortKey);
      return diff !== 0 ? diff : left.index - right.index;
    })
    .map((entry) => entry.line);
}

export function calculateLineNumbers(sortedLines) {
  const safeLines = Array.isArray(sortedLines) ? sortedLines : [];
  const lineNumberMap = {};

  for (let index = 0; index < safeLines.length; index += 1) {
    const line = safeLines[index];
    if (line?.id) {
      lineNumberMap[line.id] = index + 1;
    }
  }

  return lineNumberMap;
}

function normalizeSortKey(sortKey) {
  const normalized = Number(sortKey);
  return Number.isFinite(normalized) ? normalized : 0;
}
