export function normalizeLineNumber(value) {
  const numeric = Number(value);
  if (!Number.isInteger(numeric) || numeric < 0) {
    return null;
  }
  return numeric;
}

export function updateLineNumberView(item, nextLineNumber) {
  item.dataset.lineNumber = String(nextLineNumber);
  const lineNumberView = item.querySelector('.line-number');
  if (lineNumberView) {
    lineNumberView.textContent = String(nextLineNumber);
  }
}

export function updateLineIdentity(item, line) {
  if (line?.lineId) {
    item.dataset.lineId = line.lineId;
  }
  if (typeof line?.sortKey === 'number') {
    item.dataset.sortKey = String(line.sortKey);
  }
  if (typeof line?.indent === 'number') {
    item.dataset.indent = String(line.indent);
  }
}

export function findLineElementByLineId(editorRoot, lineId) {
  return editorRoot.querySelector(`.line-item[data-line-id="${lineId}"]`);
}

export function findLineMappingByLineNumber(lineMappings, lineNumber) {
  if (!Array.isArray(lineMappings)) {
    return null;
  }

  return lineMappings.find((mapping) => Number(mapping?.lineNumber) === Number(lineNumber)) ?? null;
}

export function countRemovedBeforeLine(removedLineNumbers, lineNumber) {
  return removedLineNumbers.filter((removedLineNumber) => removedLineNumber < lineNumber).length;
}

export function collectEditorLines(editorRoot) {
  const lines = [...editorRoot.querySelectorAll('.line-item')]
    .map((item) => {
      const lineNumber = normalizeLineNumber(item.dataset.lineNumber);
      if (lineNumber === null) {
        return null;
      }

      return {
        lineId: item.dataset.lineId,
        lineNumber,
        sortKey: Number(item.dataset.sortKey ?? 0),
        content: item.querySelector('.input-field')?.value ?? '',
        indent: Number(item.dataset.indent ?? 0),
      };
    })
    .filter((line) => line !== null)
    .sort((a, b) => a.lineNumber - b.lineNumber);

  return lines.length > 0 ? lines : [{ lineNumber: 0, content: '', indent: 0 }];
}

export function rehydrateEditorMappings(editorRoot, project, state) {
  const mappings = Array.isArray(project?.lineMappings) ? project.lineMappings : [];
  const mappingByLineNumber = new Map(
    mappings
      .map((mapping) => [normalizeLineNumber(mapping?.lineNumber), mapping])
      .filter(([lineNumber]) => lineNumber !== null),
  );

  state.lastSentMap.clear();

  [...editorRoot.querySelectorAll('.line-item')].forEach((item) => {
    const lineNumber = normalizeLineNumber(item.dataset.lineNumber);
    if (lineNumber === null) {
      return;
    }

    const mapping = mappingByLineNumber.get(lineNumber);
    if (mapping?.lineId) {
      item.dataset.lineId = mapping.lineId;
    }
    if (typeof mapping?.sortKey === 'number') {
      item.dataset.sortKey = String(mapping.sortKey);
    }
    if (!mapping?.elementId) {
      delete item.dataset.elementId;
      return;
    }

    item.dataset.elementId = String(mapping.elementId);
    state.lastSentMap.set(lineNumber, item.querySelector('.input-field')?.value?.trim() ?? '');
  });
}

export function syncEditorWithServerMappings(editorRoot, state, lineMappings, removedLineNumbers = [], context = {}) {
  const mappings = Array.isArray(lineMappings) ? [...lineMappings] : [];
  mappings.sort((a, b) => a.lineNumber - b.lineNumber);
  const removed = [...new Set((Array.isArray(removedLineNumbers) ? removedLineNumbers : [])
    .map((lineNumber) => normalizeLineNumber(lineNumber))
    .filter((lineNumber) => lineNumber !== null))]
    .sort((a, b) => a - b);

  if (context.submittedItem && !context.submittedItem.dataset.elementId) {
    const submittedMapping = findLineMappingByLineNumber(mappings, context.submittedLineNumber);
    if (submittedMapping?.elementId != null) {
      context.submittedItem.dataset.elementId = String(submittedMapping.elementId);
    }
  }

  const mappingByElementId = new Map(
    mappings
      .filter((mapping) => mapping?.elementId != null)
      .map((mapping) => [String(mapping.elementId), mapping]),
  );

  const items = [...editorRoot.querySelectorAll('.line-item')];

  items.forEach((item) => {
    const currentLineNumber = normalizeLineNumber(item.dataset.lineNumber);
    if (currentLineNumber !== null && removed.includes(currentLineNumber)) {
      item.remove();
      return;
    }

    if (currentLineNumber !== null) {
      updateLineNumberView(item, currentLineNumber - countRemovedBeforeLine(removed, currentLineNumber));
    }

    const elementId = item.dataset.elementId;
    if (!elementId) {
      return;
    }

    const mapping = mappingByElementId.get(elementId);
    if (!mapping) {
      item.remove();
      return;
    }

    updateLineNumberView(item, mapping.lineNumber);
  });

  const orderedItems = [...editorRoot.querySelectorAll('.line-item')]
    .sort((left, right) => normalizeLineNumber(left.dataset.lineNumber) - normalizeLineNumber(right.dataset.lineNumber));
  orderedItems.forEach((item) => editorRoot.appendChild(item));

  state.lastSentMap = new Map(
    [...editorRoot.querySelectorAll('.line-item')]
      .filter((item) => Boolean(item.dataset.elementId))
      .map((item) => [
        normalizeLineNumber(item.dataset.lineNumber),
        item.querySelector('.input-field')?.value?.trim() ?? '',
      ]),
  );
  state.lineCounter = orderedItems.reduce((max, item) => {
    const lineNumber = normalizeLineNumber(item.dataset.lineNumber);
    return lineNumber === null ? max : Math.max(max, lineNumber);
  }, -1);
}
