import type { LineData, LineMappingSnapshot, WorkspaceProject } from '../../types';

export function normalizeLineNumber(value: unknown): number | null {
  const numeric = Number(value);
  if (!Number.isInteger(numeric) || numeric < 0) {
    return null;
  }
  return numeric;
}

export function updateLineNumberView(item: HTMLElement, nextLineNumber: number): void {
  item.dataset.lineNumber = String(nextLineNumber);
  const lineNumberView = item.querySelector<HTMLElement>('.line-number');
  if (lineNumberView) {
    lineNumberView.textContent = String(nextLineNumber);
  }
}

export function updateLineIdentity(item: HTMLElement, line: Partial<LineData>): void {
  if (line.lineId) {
    item.dataset.lineId = line.lineId;
  }
  if (typeof line.sortKey === 'number') {
    item.dataset.sortKey = String(line.sortKey);
  }
  if (typeof line.indent === 'number') {
    item.dataset.indent = String(line.indent);
  }
}

export function findLineElementByLineId(editorRoot: HTMLElement, lineId: string): HTMLElement | null {
  return editorRoot.querySelector<HTMLElement>(`.line-item[data-line-id="${lineId}"]`);
}

export function findLineMappingByLineNumber(
  lineMappings: LineMappingSnapshot[] | undefined,
  lineNumber: number,
): LineMappingSnapshot | null {
  if (!Array.isArray(lineMappings)) {
    return null;
  }

  return lineMappings.find((mapping) => Number(mapping.lineNumber) === Number(lineNumber)) ?? null;
}

export function countRemovedBeforeLine(removedLineNumbers: number[], lineNumber: number): number {
  return removedLineNumbers.filter((removedLineNumber) => removedLineNumber < lineNumber).length;
}

export function collectEditorLines(editorRoot: HTMLElement): LineData[] {
  const lines = [...editorRoot.querySelectorAll<HTMLElement>('.line-item')]
    .map((item) => {
      const lineNumber = normalizeLineNumber(item.dataset.lineNumber);
      if (lineNumber === null) {
        return null;
      }

      return {
        lineId: item.dataset.lineId,
        lineNumber,
        sortKey: Number(item.dataset.sortKey ?? 0),
        content: item.querySelector<HTMLInputElement>('.input-field')?.value ?? '',
        indent: Number(item.dataset.indent ?? 0),
      };
    })
    .filter((line): line is LineData => line !== null)
    .sort((a, b) => a.lineNumber - b.lineNumber);

  return lines.length > 0 ? lines : [{ lineNumber: 0, content: '', indent: 0 }];
}

export function rehydrateEditorMappings(
  editorRoot: HTMLElement,
  project: WorkspaceProject,
  state: { lastSentMap: Map<number, string> },
): void {
  const mappings = Array.isArray(project.lineMappings) ? project.lineMappings : [];
  const mappingByLineNumber = new Map<number, LineMappingSnapshot>(
    mappings
      .map((mapping) => [normalizeLineNumber(mapping.lineNumber), mapping] as const)
      .filter((entry): entry is readonly [number, LineMappingSnapshot] => entry[0] !== null),
  );

  state.lastSentMap.clear();

  [...editorRoot.querySelectorAll<HTMLElement>('.line-item')].forEach((item) => {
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
    state.lastSentMap.set(lineNumber, item.querySelector<HTMLInputElement>('.input-field')?.value.trim() ?? '');
  });
}

export function syncEditorWithServerMappings(
  editorRoot: HTMLElement,
  state: { lastSentMap: Map<number, string>; lineCounter: number },
  lineMappings: LineMappingSnapshot[] | undefined,
  removedLineNumbers: number[] = [],
  context: { submittedItem?: HTMLElement; submittedLineNumber?: number } = {},
): void {
  const mappings = Array.isArray(lineMappings) ? [...lineMappings] : [];
  mappings.sort((a, b) => a.lineNumber - b.lineNumber);
  const removed = [...new Set(removedLineNumbers
    .map((lineNumber) => normalizeLineNumber(lineNumber))
    .filter((lineNumber): lineNumber is number => lineNumber !== null))]
    .sort((a, b) => a - b);

  if (context.submittedItem && !context.submittedItem.dataset.elementId) {
    const submittedMapping = findLineMappingByLineNumber(mappings, context.submittedLineNumber ?? -1);
    if (submittedMapping?.elementId != null) {
      context.submittedItem.dataset.elementId = String(submittedMapping.elementId);
    }
  }

  const mappingByElementId = new Map(
    mappings
      .filter((mapping) => mapping.elementId != null)
      .map((mapping) => [String(mapping.elementId), mapping] as const),
  );

  const items = [...editorRoot.querySelectorAll<HTMLElement>('.line-item')];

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

  const orderedItems = [...editorRoot.querySelectorAll<HTMLElement>('.line-item')]
    .sort((left, right) => (normalizeLineNumber(left.dataset.lineNumber) ?? 0) - (normalizeLineNumber(right.dataset.lineNumber) ?? 0));
  orderedItems.forEach((item) => editorRoot.appendChild(item));

  state.lastSentMap = new Map(
    [...editorRoot.querySelectorAll<HTMLElement>('.line-item')]
      .filter((item) => Boolean(item.dataset.elementId))
      .map((item) => [
        normalizeLineNumber(item.dataset.lineNumber) as number,
        item.querySelector<HTMLInputElement>('.input-field')?.value.trim() ?? '',
      ]),
  );
  state.lineCounter = orderedItems.reduce((max, item) => {
    const lineNumber = normalizeLineNumber(item.dataset.lineNumber);
    return lineNumber === null ? max : Math.max(max, lineNumber);
  }, -1);
}
