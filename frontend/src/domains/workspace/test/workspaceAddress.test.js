import { describe, expect, it } from 'vitest';
import {
  isWorkspaceUnavailable,
  listenWorkspaceAddress,
  readWorkspaceId,
  showWorkspaceInAddress,
  workspaceEditorUrl,
} from '../workspaceAddress.js';

describe('편집기 주소', () => {
  describe('작업 공간 id 읽기', () => {
    it('주소에 작업 공간 id가 있으면 그 id를 읽는다', () => {
      // given
      const search = '?workspace=12&practice=1';

      // when
      const workspaceId = readWorkspaceId(search);

      // then
      expect(workspaceId).toBe('12');
    });

    it('주소에 작업 공간 id가 없으면 열 작업 공간이 없다', () => {
      // given
      const search = '?practice=1';

      // when
      const workspaceId = readWorkspaceId(search);

      // then
      expect(workspaceId).toBeNull();
    });

    it('숫자가 아닌 id는 열 수 없는 id로 본다', () => {
      // given
      const searches = ['?workspace=abc', '?workspace=', '?workspace=-1', '?workspace=0', '?workspace=1.5'];

      // when
      const workspaceIds = searches.map(readWorkspaceId);

      // then
      expect(workspaceIds).toEqual([null, null, null, null, null]);
    });
  });

  describe('주소 만들기', () => {
    it('작업 공간 id를 넣은 편집기 주소를 만든다', () => {
      // given
      const workspaceId = 12;

      // when
      const url = workspaceEditorUrl(workspaceId);

      // then
      expect(url).toBe('/index?workspace=12');
    });

    it('실습이면 실습 안내 표시를 함께 넣는다', () => {
      // given
      const workspaceId = 7;

      // when
      const url = workspaceEditorUrl(workspaceId, { practice: true });

      // then
      expect(url).toBe('/index?workspace=7&practice=1');
    });

    it('만든 주소에서 같은 id를 다시 읽을 수 있다', () => {
      // given
      const url = workspaceEditorUrl('34', { practice: true });

      // when
      const workspaceId = readWorkspaceId(url.slice(url.indexOf('?')));

      // then
      expect(workspaceId).toBe('34');
    });
  });
});

describe('편집기 방문 기록', () => {
  /**
   * 방문 기록과 주소를 메모리에 두는 가짜 브라우저. back()은 이전 기록으로 주소를 되돌리고 popstate를 보낸다.
   */
  function fakeBrowser(initialUrl) {
    const target = new EventTarget();
    const entries = [initialUrl];
    let index = 0;
    const location = {
      get search() {
        const url = entries[index];
        return url.includes('?') ? url.slice(url.indexOf('?')) : '';
      },
    };
    const history = {
      pushState: (state, title, url) => {
        entries.splice(index + 1);
        entries.push(url);
        index += 1;
      },
      replaceState: (state, title, url) => {
        entries[index] = url;
      },
    };
    const back = () => {
      index -= 1;
      target.dispatchEvent(new Event('popstate'));
    };
    return { target, location, history, entries, back };
  }

  it('편집기 안에서 작업 공간을 옮기면 방문 기록이 쌓인다', () => {
    // given
    const browser = fakeBrowser('/index?workspace=1');

    // when
    showWorkspaceInAddress(browser.history, 2);

    // then
    expect(browser.entries).toEqual(['/index?workspace=1', '/index?workspace=2']);
  });

  it('뒤로 가면 이전 작업 공간 id를 알려 준다', () => {
    // given
    const browser = fakeBrowser('/index?workspace=1');
    const opened = [];
    listenWorkspaceAddress(browser.target, browser.location, (workspaceId) => opened.push(workspaceId));
    showWorkspaceInAddress(browser.history, 2);

    // when
    browser.back();

    // then
    expect(opened).toEqual(['1']);
  });

  it('지운 작업 공간 대신 다음 작업 공간으로 바꾸면 뒤로 가기가 지운 곳을 가리키지 않는다', () => {
    // given
    const browser = fakeBrowser('/index?workspace=1');
    showWorkspaceInAddress(browser.history, 2);
    const opened = [];
    listenWorkspaceAddress(browser.target, browser.location, (workspaceId) => opened.push(workspaceId));

    // when
    showWorkspaceInAddress(browser.history, 3, { replace: true });
    browser.back();

    // then
    expect(browser.entries).toEqual(['/index?workspace=1', '/index?workspace=3']);
    expect(opened).toEqual(['1']);
  });

  it('실습 작업 공간으로 옮기면 실습 안내 표시도 주소에 남긴다', () => {
    // given
    const browser = fakeBrowser('/index?workspace=1');

    // when
    showWorkspaceInAddress(browser.history, 7, { practice: true });

    // then
    expect(browser.entries[1]).toBe('/index?workspace=7&practice=1');
  });

  it('듣기를 멈추면 뒤로 가도 알리지 않는다', () => {
    // given
    const browser = fakeBrowser('/index?workspace=1');
    const opened = [];
    const stop = listenWorkspaceAddress(browser.target, browser.location, (workspaceId) => opened.push(workspaceId));
    showWorkspaceInAddress(browser.history, 2);

    // when
    stop();
    browser.back();

    // then
    expect(opened).toEqual([]);
  });
});

describe('열 수 없는 작업 공간 판단', () => {
  it('없거나 다른 사람의 작업 공간이라 거절되면 열 수 없다고 본다', () => {
    // given
    const errors = [{ status: 400 }, { status: 403 }, { status: 404 }];

    // when
    const results = errors.map(isWorkspaceUnavailable);

    // then
    expect(results).toEqual([true, true, true]);
  });

  it('서버 오류나 연결 끊김은 열 수 없는 작업 공간으로 보지 않는다', () => {
    // given
    const errors = [{ status: 500 }, { status: 0 }, new Error('network')];

    // when
    const results = errors.map(isWorkspaceUnavailable);

    // then
    expect(results).toEqual([false, false, false]);
  });
});
