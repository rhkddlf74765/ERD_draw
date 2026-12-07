/**
 * 문서 사이드바의 접히는 목록 중 DSL syntax의 절 그룹(Attribute, Relationship)을 다룬다.
 * 페이지 그룹(Get started 등)과 DSL syntax 자체를 펼칠지는 서버가 지금 페이지로 정한다(docs.html의 th:open).
 * 여기서는 문법 페이지 안에서 주소의 #절이 바뀔 때 그 절을 담은 그룹을 펼쳐, 지금 읽는 절이 사이드바에서 보이게 한다.
 * 그룹 이름은 절로 가는 링크라서, 누르면 그 절로 이동하면서 하위 목록도 펼친다.
 */

/**
 * 그룹(details 요소)이 담은 절 id 중 지금 페이지의 것만 읽는다. 그룹 이름의 절도 포함한다.
 * 사이드바 링크는 다른 페이지에서도 쓰도록 주소 전체(/docs/syntax#types)를 쓰므로, 경로가 지금 페이지와 같은 링크만 본다.
 * @param {Element} group
 * @param {string} pathname 지금 페이지 경로 (예: "/docs/syntax")
 * @returns {string[]}
 */
function sectionIdsOf(group, pathname) {
  return [...group.querySelectorAll('a[href*="#"]')]
    .map((link) => link.getAttribute('href').split('#'))
    .filter(([path, id]) => id && (path === '' || path === pathname))
    .map(([, id]) => id);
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
 * 사이드바 그룹을 주소에 맞춰 펼치고, 주소가 바뀌거나 그룹 이름을 누를 때 다시 펼친다.
 * 그룹 이름 링크를 누르면 브라우저는 details를 열고 닫지 않고 이동만 한다. 같은 주소를 다시 눌러 hashchange가 없을 때도 펼치도록 click에서 연다.
 * @param {Document} doc
 * @param {Window} win
 */
export function initDocsToc(doc, win) {
  const groups = [...doc.querySelectorAll('.docs-toc-group')].map((element) => ({
    element,
    sectionIds: sectionIdsOf(element, win.location.pathname),
  }));

  openGroupFor(win.location.hash, groups);
  win.addEventListener('hashchange', () => openGroupFor(win.location.hash, groups));
  groups.forEach(({ element }) => {
    element.querySelector('summary a')?.addEventListener('click', () => {
      element.open = true;
    });
  });
}
