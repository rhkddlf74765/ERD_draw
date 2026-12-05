/**
 * 문서 목차의 접히는 그룹(Attribute, Relationship)을 다룬다.
 * 그룹 이름은 본문 절로 가는 링크라서, 누르면 그 절로 이동하면서 하위 목록도 펼친다.
 * 주소의 #절이 그룹 안에 있으면 그 그룹을 펼쳐, 지금 읽는 절이 목차에서 보이게 한다.
 */

/**
 * 그룹(details 요소)이 담은 절 id 목록을 읽는다. 그룹 이름의 절도 포함한다.
 * @param {Element} group
 * @returns {string[]}
 */
function sectionIdsOf(group) {
  return [...group.querySelectorAll('a[href^="#"]')].map((link) => link.getAttribute('href').slice(1));
}

/**
 * 주소의 #절을 담은 그룹을 펼친다. 이미 펼친 다른 그룹은 닫지 않는다. 사용자가 열어 둔 목록을 지우지 않기 위해서다.
 * @param {string} hash location.hash (예: "#types")
 * @param {{ element: { open: boolean }, sectionIds: string[] }[]} groups
 */
export function openGroupFor(hash, groups) {
  const id = decodeURIComponent(hash.replace(/^#/, ''));
  if (!id) {
    return;
  }
  groups
    .filter((group) => group.sectionIds.includes(id))
    .forEach((group) => {
      group.element.open = true;
    });
}

/**
 * 문서 목차 그룹을 주소에 맞춰 펼치고, 주소가 바뀌거나 그룹 이름을 누를 때 다시 펼친다.
 * 그룹 이름 링크를 누르면 브라우저는 details를 열고 닫지 않고 이동만 한다. 같은 주소를 다시 눌러 hashchange가 없을 때도 펼치도록 click에서 연다.
 * @param {Document} doc
 * @param {Window} win
 */
export function initDocsToc(doc, win) {
  const groups = [...doc.querySelectorAll('.docs-toc-group')].map((element) => ({
    element,
    sectionIds: sectionIdsOf(element),
  }));

  openGroupFor(win.location.hash, groups);
  win.addEventListener('hashchange', () => openGroupFor(win.location.hash, groups));
  groups.forEach(({ element }) => {
    element.querySelector('summary a')?.addEventListener('click', () => {
      element.open = true;
    });
  });
}
