export function createLineObject(id, sortKey, text) {
  return {
    id: normalizeId(id),
    sortKey: normalizeSortKey(sortKey),
    text: normalizeText(text),
  };
}

export function isEmpty(lineObj) {
  return !lineObj || normalizeText(lineObj.text).trim().length === 0;
}

function normalizeId(id) {
  return id == null ? '' : String(id);
}

function normalizeSortKey(sortKey) {
  const normalized = Number(sortKey);
  return Number.isFinite(normalized) ? normalized : 0;
}

function normalizeText(text) {
  return text == null ? '' : String(text);
}
