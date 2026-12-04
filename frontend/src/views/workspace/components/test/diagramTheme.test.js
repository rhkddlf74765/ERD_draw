import { describe, expect, it } from 'vitest';
import {
  ERD_COLORS,
  RELATIONAL_COLORS,
  restoreLightColors,
  themeErdNodeStyle,
  themeRelationalStyle,
} from '../diagramTheme.js';

describe('다이어그램 색', () => {
  describe('ER 다이어그램 노드', () => {
    it('기본 색(흰 바탕·검은 테두리) 노드는 어두운 화면용 색과 밝은 글자로 그린다', () => {
      // given
      const style = { fillColor: '#FFFFFF', borderColor: '#000000' };

      // when
      const themed = themeErdNodeStyle(style);

      // then
      expect(themed).toEqual({ fillColor: ERD_COLORS.nodeFill, borderColor: ERD_COLORS.nodeBorder, textColor: ERD_COLORS.nodeText });
    });

    it('사용자가 고른 색은 그대로 그리고 글자는 어두운 색으로 그린다', () => {
      // given
      const style = { fillColor: '#fef3c7', borderColor: '#92400e' };

      // when
      const themed = themeErdNodeStyle(style);

      // then
      expect(themed).toEqual({ fillColor: '#fef3c7', borderColor: '#92400e', textColor: ERD_COLORS.customNodeText });
    });

    it('저장된 스타일 객체는 바꾸지 않는다', () => {
      // given
      const style = { fillColor: '#ffffff', borderColor: '#000000' };

      // when
      themeErdNodeStyle(style);

      // then
      expect(style).toEqual({ fillColor: '#ffffff', borderColor: '#000000' });
    });
  });

  describe('관계형 모델 표', () => {
    it('기본 색 표는 어두운 화면용 색으로 그린다', () => {
      // given
      const style = { fillColor: '#ffffff', borderColor: '#0f766e', headerFillColor: '#ccfbf1', headerTextColor: '#134e4a', textColor: '#334155', gridColor: '#d1d5db' };

      // when
      const themed = themeRelationalStyle(style);

      // then
      expect(themed).toEqual({
        fillColor: RELATIONAL_COLORS.fill,
        borderColor: RELATIONAL_COLORS.border,
        headerFillColor: RELATIONAL_COLORS.headerFill,
        headerTextColor: RELATIONAL_COLORS.headerText,
        textColor: RELATIONAL_COLORS.text,
        gridColor: RELATIONAL_COLORS.grid,
      });
    });

    it('사용자가 고른 색은 그대로 그린다', () => {
      // given
      const style = { fillColor: '#fff7ed', borderColor: '#c2410c', headerFillColor: '#fed7aa', headerTextColor: '#7c2d12', textColor: '#431407', gridColor: '#fdba74' };

      // when
      const themed = themeRelationalStyle(style);

      // then
      expect(themed).toEqual(style);
    });
  });

  describe('SVG 내보내기', () => {
    it('화면용 어두운 색을 원래 밝은 색으로 되돌린다', () => {
      // given
      const svg = `<rect fill="${ERD_COLORS.nodeFill}" stroke="${ERD_COLORS.nodeBorder}"/><text fill="${ERD_COLORS.nodeText}">A</text><path stroke="${ERD_COLORS.edge}"/>`;

      // when
      const restored = restoreLightColors(svg);

      // then
      expect(restored).toBe('<rect fill="#ffffff" stroke="#000000"/><text fill="#111827">A</text><path stroke="#64748b"/>');
    });

    it('사용자가 고른 색은 그대로 둔다', () => {
      // given
      const svg = '<rect fill="#fef3c7" stroke="#92400e"/>';

      // when
      const restored = restoreLightColors(svg);

      // then
      expect(restored).toBe(svg);
    });
  });
});
