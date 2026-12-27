import { describe, expect, it } from 'vitest';
import { readWorkspaceId, workspaceEditorUrl } from '../workspaceAddress.js';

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
