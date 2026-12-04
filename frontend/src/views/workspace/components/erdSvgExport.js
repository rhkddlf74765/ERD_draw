import { restoreLightColors } from './diagramTheme.js';

const SVG_NAMESPACE = 'http://www.w3.org/2000/svg';
const DEFAULT_FILE_NAME = 'erd-diagram.svg';

export function serializeCurrentViewSvg(
  svgElement,
  serializer = new XMLSerializer(),
) {
  const exportedSvg = prepareCurrentViewSvg(svgElement);
  // 화면은 어두운 색으로 그리지만, 내보낸 그림은 문서에 붙이는 용도라 원래 밝은 색으로 되돌린다
  const content = restoreLightColors(serializer.serializeToString(exportedSvg));

  return `<?xml version="1.0" encoding="UTF-8"?>\n${content}`;
}

export function downloadCurrentViewSvg(
  svgElement,
  fileName = DEFAULT_FILE_NAME,
) {
  const content = serializeCurrentViewSvg(svgElement);
  const blob = new Blob(
    [content],
    { type: 'image/svg+xml;charset=utf-8' },
  );
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement('a');

  anchor.href = url;
  anchor.download = normalizeFileName(fileName);
  anchor.style.display = 'none';

  document.body.appendChild(anchor);

  try {
    anchor.click();
  } finally {
    anchor.remove();
    URL.revokeObjectURL(url);
  }
}

function prepareCurrentViewSvg(svgElement) {
  if (!svgElement || typeof svgElement.cloneNode !== 'function') {
    throw new Error('ER diagram SVG element was not found.');
  }

  const exportedSvg = svgElement.cloneNode(true);
  const viewBox = svgElement.viewBox?.baseVal;

  exportedSvg.setAttribute('xmlns', SVG_NAMESPACE);

  if (viewBox && viewBox.width > 0 && viewBox.height > 0) {
    exportedSvg.setAttribute('width', String(viewBox.width));
    exportedSvg.setAttribute('height', String(viewBox.height));
  }

  return exportedSvg;
}

function normalizeFileName(fileName) {
  const normalized = String(fileName ?? '').trim();

  if (!normalized) {
    return DEFAULT_FILE_NAME;
  }

  return normalized.toLowerCase().endsWith('.svg')
    ? normalized
    : `${normalized}.svg`;
}
