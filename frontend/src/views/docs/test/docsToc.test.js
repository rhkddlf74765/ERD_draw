import { describe, expect, it } from 'vitest';
import { initDocsToc, openGroupFor } from '../docsToc.js';

/** 그룹 하나를 흉내 낸다. 테스트 환경에 DOM이 없어서 필요한 메서드만 둔다. 사이드바처럼 링크는 문법 페이지 주소 전체를 쓴다 */
function fakeGroup(name, children) {
  const listeners = {};
  const nameLink = {
    getAttribute: () => `/docs/syntax#${name}`,
    addEventListener: (type, handler) => { listeners[type] = handler; },
  };
  const links = [nameLink, ...children.map((id) => ({ getAttribute: () => `/docs/syntax#${id}` }))];
  return {
    open: false,
    querySelectorAll: () => links,
    querySelector: () => nameLink,
    clickName: () => listeners.click(),
  };
}

function fakePage(hash, groups, pathname = '/docs/syntax') {
  const listeners = {};
  const doc = { querySelectorAll: () => groups };
  const win = {
    location: { hash, pathname },
    addEventListener: (type, handler) => { listeners[type] = handler; },
    navigate(nextHash) {
      this.location.hash = nextHash;
      listeners.hashchange();
    },
  };
  return { doc, win };
}

const attribute = () => ({ element: { open: false }, sectionIds: ['attribute', 'types', 'constraints'] });
const relationship = () => ({ element: { open: false }, sectionIds: ['relationship', 'nary'] });

describe('문서 사이드바의 문법 절 그룹', () => {
  describe('주소에 맞춰 펼치기', () => {
    it('주소의 절이 그룹의 하위 절이면 그 그룹만 펼친다', () => {
      // given
      const groups = [attribute(), relationship()];

      // when
      openGroupFor('#types', groups);

      // then
      expect(groups.map((group) => group.element.open)).toEqual([true, false]);
    });

    it('주소가 그룹 이름의 절이면 그 그룹을 펼친다', () => {
      // given
      const groups = [attribute(), relationship()];

      // when
      openGroupFor('#relationship', groups);

      // then
      expect(groups.map((group) => group.element.open)).toEqual([false, true]);
    });

    it('주소의 절이 그룹 밖이거나 비어 있으면 어떤 그룹도 펼치지 않는다', () => {
      // given
      const groups = [attribute(), relationship()];

      // when
      openGroupFor('#entity', groups);
      openGroupFor('', groups);

      // then
      expect(groups.map((group) => group.element.open)).toEqual([false, false]);
    });

    it('다른 그룹으로 이동해도 이미 펼친 그룹은 닫지 않는다', () => {
      // given
      const groups = [attribute(), relationship()];
      groups[0].element.open = true;

      // when
      openGroupFor('#nary', groups);

      // then
      expect(groups.map((group) => group.element.open)).toEqual([true, true]);
    });
  });

  describe('화면 연결', () => {
    it('처음 들어온 주소의 절이 그룹 안에 있으면 그 그룹을 펼친 채로 시작한다', () => {
      // given
      const group = fakeGroup('attribute', ['types']);
      const { doc, win } = fakePage('#types', [group]);

      // when
      initDocsToc(doc, win);

      // then
      expect(group.open).toBe(true);
    });

    it('문법 페이지가 아니면 같은 이름의 #절이 있어도 문법 절 그룹을 펼치지 않는다', () => {
      // given
      const group = fakeGroup('attribute', ['types']);
      const { doc, win } = fakePage('#types', [group], '/docs/faq');

      // when
      initDocsToc(doc, win);

      // then
      expect(group.open).toBe(false);
    });

    it('목차에서 하위 절로 이동하면 그 그룹을 펼친다', () => {
      // given
      const group = fakeGroup('relationship', ['nary']);
      const { doc, win } = fakePage('', [group]);
      initDocsToc(doc, win);

      // when
      win.navigate('#nary');

      // then
      expect(group.open).toBe(true);
    });

    it('그룹 이름을 누르면 그룹이 펼쳐진다', () => {
      // given
      const group = fakeGroup('attribute', ['types']);
      const { doc, win } = fakePage('#attribute', [group]);
      initDocsToc(doc, win);
      group.open = false;

      // when
      group.clickName();

      // then
      expect(group.open).toBe(true);
    });
  });
});
