/**
 * 다이어그램을 어두운 화면에 그릴 때 쓰는 색과, 내보낼 때 원래 밝은 색으로 되돌리는 규칙.
 *
 * - 노드 색은 사용자가 바꿀 수 있는 저장된 스타일이다. 저장된 값은 바꾸지 않고, 기본값(흰 바탕·검은 테두리 등)일 때만 그릴 때 어두운 색으로 바꾼다.
 *   사용자가 직접 고른 색은 그대로 그린다(밝은 바탕이면 글자는 어두운 색).
 * - SVG 내보내기는 문서·발표 자료에 붙이는 용도라 밝은 색으로 되돌려 내보낸다.
 */

export const ERD_COLORS = Object.freeze({
  edge: '#8f93a3',
  edgeLabel: '#a3a9b7',
  nodeFill: '#1b1f2a',
  nodeBorder: '#c9ccd6',
  nodeText: '#eceef3',
  customNodeText: '#111827',
});

export const RELATIONAL_COLORS = Object.freeze({
  edge: '#8b7cf6',
  fill: '#161a23',
  border: '#3d3670',
  headerFill: '#1d1a33',
  headerText: '#ddd8ff',
  text: '#c9ccd6',
  grid: '#2c3040',
});

const LIGHT_FILLS = new Set(['#ffffff', '#fff', '#eaeaea', '#fafafa']);
const DARK_STROKES = new Set(['#000000', '#000', '#111111', '#111827', '#222222', '#94a3b8']);
const RELATIONAL_DEFAULT_DARK = new Set(['#000000', '#111111', '#222222', '#555555', '#134e4a', '#334155', '#0f766e']);
const RELATIONAL_DEFAULT_HEADER = new Set(['#ccfbf1', '#eaeaea', '#ffffff']);
const RELATIONAL_DEFAULT_GRID = new Set(['#d1d5db', '#eaeaea']);

/**
 * ER 다이어그램 노드의 저장된 스타일을 화면에 그릴 색으로 바꾼다. 기본 색일 때만 어두운 색으로 바꾼다.
 *
 * @param {{fillColor: string, borderColor: string}} style 저장된(또는 기본값으로 채운) 노드 스타일
 * @returns {{fillColor: string, borderColor: string, textColor: string}} 화면에 그릴 색
 */
export function themeErdNodeStyle(style) {
  const fill = normalize(style?.fillColor);
  const border = normalize(style?.borderColor);
  const defaultFill = LIGHT_FILLS.has(fill);

  return {
    fillColor: defaultFill ? ERD_COLORS.nodeFill : style.fillColor,
    borderColor: DARK_STROKES.has(border) ? ERD_COLORS.nodeBorder : style.borderColor,
    textColor: defaultFill ? ERD_COLORS.nodeText : ERD_COLORS.customNodeText,
  };
}

/**
 * 관계형 모델 표의 저장된 스타일을 화면에 그릴 색으로 바꾼다. 기본 색일 때만 어두운 색으로 바꾼다.
 *
 * @param {{fillColor: string, borderColor: string, headerFillColor: string, headerTextColor: string, textColor: string, gridColor: string}} style 표 스타일
 * @returns {object} 같은 모양의 화면용 스타일
 */
export function themeRelationalStyle(style) {
  const pick = (value, defaults, themed) => (defaults.has(normalize(value)) ? themed : value);

  return {
    fillColor: pick(style.fillColor, LIGHT_FILLS, RELATIONAL_COLORS.fill),
    borderColor: pick(style.borderColor, RELATIONAL_DEFAULT_DARK, RELATIONAL_COLORS.border),
    headerFillColor: pick(style.headerFillColor, RELATIONAL_DEFAULT_HEADER, RELATIONAL_COLORS.headerFill),
    headerTextColor: pick(style.headerTextColor, RELATIONAL_DEFAULT_DARK, RELATIONAL_COLORS.headerText),
    textColor: pick(style.textColor, RELATIONAL_DEFAULT_DARK, RELATIONAL_COLORS.text),
    gridColor: pick(style.gridColor, RELATIONAL_DEFAULT_GRID, RELATIONAL_COLORS.grid),
  };
}

/** 내보낼 때 되돌릴 색: 화면용 어두운 색 → 원래 밝은 색 */
const EXPORT_LIGHT_COLORS = Object.freeze({
  [ERD_COLORS.nodeFill]: '#ffffff',
  [ERD_COLORS.nodeBorder]: '#000000',
  [ERD_COLORS.nodeText]: '#111827',
  [ERD_COLORS.edge]: '#64748b',
  [ERD_COLORS.edgeLabel]: '#475569',
});

/**
 * 직렬화한 SVG 문자열의 fill·stroke 색 가운데 화면용 어두운 색을 원래 밝은 색으로 되돌린다.
 * 사용자가 고른 색은 그대로 둔다.
 *
 * @param {string} svgText 직렬화한 SVG
 * @returns {string} 밝은 색으로 되돌린 SVG
 */
export function restoreLightColors(svgText) {
  return String(svgText).replace(/\b(fill|stroke)="(#[0-9a-fA-F]{3,6})"/g, (match, attribute, color) => {
    const light = EXPORT_LIGHT_COLORS[color.toLowerCase()];
    return light ? `${attribute}="${light}"` : match;
  });
}

function normalize(color) {
  return String(color ?? '').trim().toLowerCase();
}
