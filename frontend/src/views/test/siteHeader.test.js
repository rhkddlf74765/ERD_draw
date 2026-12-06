import { describe, expect, it, vi } from 'vitest';

vi.mock('../../services/authApi.js', () => ({ fetchCurrentSession: vi.fn(), logout: vi.fn() }));
const { showSessionHeader } = await import('../siteHeader.js');

/** 헤더에 필요한 요소만 흉내 낸다. 테스트 환경에 DOM이 없다 */
function fakeElement(attributes = {}) {
  const listeners = {};
  return {
    attributes: { ...attributes },
    dataset: {},
    hidden: false,
    removed: false,
    textContent: '',
    getAttribute(name) { return this.attributes[name] ?? null; },
    setAttribute(name, value) { this.attributes[name] = value; },
    removeAttribute(name) { delete this.attributes[name]; },
    remove() { this.removed = true; },
    addEventListener(type, handler) { listeners[type] = handler; },
    click() { listeners.click?.(); },
  };
}

function fakeHeader() {
  const actions = fakeElement({ 'data-session': 'pending' });
  const account = fakeElement();
  account.hidden = true;
  const name = fakeElement();
  const logoutButton = fakeElement();
  const workspacesLink = fakeElement({ href: '/login?returnTo=/workspace/select' });
  workspacesLink.dataset.signedInHref = '/workspace/select';
  const byId = {
    'landing-actions': actions,
    'landing-account': account,
    'landing-account-name': name,
    'landing-logout-btn': logoutButton,
  };
  const doc = {
    getElementById: (id) => byId[id] ?? null,
    querySelectorAll: () => [workspacesLink],
  };
  return { doc, actions, account, name, logoutButton, workspacesLink };
}

const here = { pathname: '/docs', search: '' };

describe('공개 화면 헤더', () => {
  it('로그인하지 않았으면 숨겨 둔 Log in·Sign up을 보여 주고 계정 영역은 숨긴 채 둔다', async () => {
    // given
    const header = fakeHeader();

    // when
    await showSessionHeader({ doc: header.doc, fetchSession: async () => null, location: here });

    // then
    expect(header.actions.getAttribute('data-session')).toBeNull();
    expect(header.actions.removed).toBe(false);
    expect(header.account.hidden).toBe(true);
  });

  it('로그인했으면 Log in·Sign up을 없애고 이름과 Log out을 보여 준다', async () => {
    // given
    const header = fakeHeader();

    // when
    await showSessionHeader({ doc: header.doc, fetchSession: async () => ({ name: 'Park' }), location: here });

    // then
    expect(header.actions.removed).toBe(true);
    expect(header.account.hidden).toBe(false);
    expect(header.name.textContent).toBe('Park');
  });

  it('로그인했으면 로그인이 필요한 링크를 로그인 화면을 거치지 않는 주소로 바꾼다', async () => {
    // given
    const header = fakeHeader();

    // when
    await showSessionHeader({ doc: header.doc, fetchSession: async () => ({ name: 'Park' }), location: here });

    // then
    expect(header.workspacesLink.getAttribute('href')).toBe('/workspace/select');
  });

  it('로그인 확인이 실패하면 로그인할 수 있도록 Log in·Sign up을 보여 준다', async () => {
    // given
    const header = fakeHeader();
    const failing = async () => { throw new Error('503'); };

    // when
    await showSessionHeader({ doc: header.doc, fetchSession: failing, location: here });

    // then
    expect(header.actions.getAttribute('data-session')).toBeNull();
    expect(header.account.hidden).toBe(true);
  });

  it('Log out을 누르면 지금 화면으로 돌아오도록 로그아웃한다', async () => {
    // given
    const header = fakeHeader();
    const logOut = vi.fn();
    await showSessionHeader({
      doc: header.doc,
      fetchSession: async () => ({ name: 'Park' }),
      logOut,
      location: { pathname: '/docs/guide', search: '' },
    });

    // when
    header.logoutButton.click();

    // then
    expect(logOut).toHaveBeenCalledWith({ redirectTo: '/docs/guide' });
  });
});
