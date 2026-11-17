import { describe, expect, it } from 'vitest';
import { serializeCurrentViewSvg } from '../erdSvgExport.js';

describe('ERD current view SVG export', () => {
  it('serializes a clone with the current viewport dimensions', () => {
    const originalAttributes = {};
    const clonedAttributes = {};
    const clone = createSvgElement(clonedAttributes);
    const svg = createSvgElement(originalAttributes, clone, {
      x: 120,
      y: 80,
      width: 640,
      height: 360,
    });
    const serializer = {
      serializeToString: (element) => JSON.stringify(element.attributes),
    };

    const result = serializeCurrentViewSvg(svg, serializer);

    expect(result).toContain('http://www.w3.org/2000/svg');
    expect(result).toContain('"width":"640"');
    expect(result).toContain('"height":"360"');
    expect(originalAttributes).toEqual({});
  });

  it('rejects export when the SVG element is missing', () => {
    const serializer = {
      serializeToString: () => '',
    };

    expect(() => serializeCurrentViewSvg(null, serializer))
      .toThrow('ER diagram SVG element was not found.');
  });
});

function createSvgElement(
  attributes,
  clone = null,
  viewBox = { x: 0, y: 0, width: 0, height: 0 },
) {
  return {
    attributes,
    viewBox: {
      baseVal: viewBox,
    },
    cloneNode: () => clone,
    setAttribute: (name, value) => {
      attributes[name] = value;
    },
  };
}
