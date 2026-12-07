/**
 * 문서가 한 페이지(/docs)였을 때의 절 주소(/docs#entity)를 지금 주소로 바꾼다.
 * 해시는 서버로 오지 않으므로 브라우저에서 처리한다.
 */

/** 문법 문서로 옮긴 절 id */
const SYNTAX_SECTION_IDS = Object.freeze([
  'overview', 'entity', 'attribute', 'types', 'constraints', 'composite', 'multivalued',
  'relationship', 'nary', 'recursive', 'relationship-attributes', 'full-example',
]);

/** 별도 페이지가 된 절 */
const MOVED_SECTIONS = Object.freeze({
  'common-errors': '/docs/common-errors',
});

/**
 * 옛 절 주소에 해당하는 새 주소를 돌려준다.
 *
 * @param {string} pathname location.pathname
 * @param {string} hash location.hash (예: "#entity")
 * @returns {string|null} 새 주소. /docs가 아니거나 옛 절이 아니면 null
 */
export function legacyDocsUrl(pathname, hash) {
  if (pathname !== '/docs' && pathname !== '/docs/') {
    return null;
  }
  const id = decodeURIComponent(String(hash ?? '').replace(/^#/, ''));
  if (SYNTAX_SECTION_IDS.includes(id)) {
    return `/docs/syntax#${id}`;
  }
  return MOVED_SECTIONS[id] ?? null;
}
