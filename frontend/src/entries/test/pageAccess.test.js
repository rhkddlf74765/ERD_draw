import { readdirSync, readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { dirname, join } from 'node:path';
import { describe, expect, it } from 'vitest';

const here = dirname(fileURLToPath(import.meta.url));
const FRONTEND_ROOT = join(here, '../../..');
const TEMPLATES_DIR = join(FRONTEND_ROOT, '../src/main/resources/templates');

/**
 * 화면 템플릿마다 로그인이 필요한지 정한 목록.
 * 새 화면 템플릿을 만들면 여기에 넣어야 테스트가 통과한다. 로그인이 필요한 화면을 공개로 두는 실수를 막기 위해서다.
 * - public: 로그인 없이 연다
 * - signedIn: 화면 스크립트가 requireSession으로 로그인을 확인하고, 안 되어 있으면 현재 경로를 returnTo로 붙여 로그인 화면으로 보낸다
 */
const PAGE_ACCESS = Object.freeze({
  'docs.html': 'public',
  'landing.html': 'public',
  'login.html': 'public',
  'signup.html': 'public',
  'workspace-select.html': 'signedIn',
  'index.html': 'signedIn',
});

function templateNames() {
  return readdirSync(TEMPLATES_DIR).filter((name) => name.endsWith('.html')).sort();
}

/** 템플릿이 불러오는 화면 스크립트의 Vite 입력 이름(dist/assets/<이름>.js) */
function entryNameOf(template) {
  const html = readFileSync(join(TEMPLATES_DIR, template), 'utf8');
  return html.match(/dist\/assets\/([A-Za-z0-9_-]+)\.js/)?.[1] ?? null;
}

/** Vite 설정의 입력 목록에서 화면 스크립트 파일 경로를 찾는다 */
function entrySourceOf(entryName) {
  const config = readFileSync(join(FRONTEND_ROOT, 'vite.config.js'), 'utf8');
  const path = config.match(new RegExp(`${entryName}:\\s*'([^']+)'`))?.[1];
  return path ? readFileSync(join(FRONTEND_ROOT, path), 'utf8') : null;
}

describe('화면별 로그인 요구', () => {
  it('모든 화면 템플릿이 공개 또는 로그인 필요로 분류되어 있다', () => {
    // given
    const templates = templateNames();

    // when
    const classified = Object.keys(PAGE_ACCESS).sort();

    // then
    expect(templates).toEqual(classified);
  });

  const signedInPages = Object.entries(PAGE_ACCESS).filter(([, access]) => access === 'signedIn').map(([page]) => page);

  it.each(signedInPages)('로그인이 필요한 화면(%s)의 스크립트는 requireSession으로 로그인을 확인한다', (template) => {
    // given
    const entryName = entryNameOf(template);

    // when
    const source = entrySourceOf(entryName);

    // then
    expect(entryName, `${template}에 화면 스크립트가 없다`).not.toBeNull();
    expect(source, `${entryName} 입력을 vite.config.js에서 찾지 못했다`).not.toBeNull();
    expect(source).toMatch(/import\s*\{[^}]*\brequireSession\b[^}]*\}\s*from\s*'..\/services\/authApi\.js'/);
    expect(source).toMatch(/await\s+requireSession\(\)/);
  });
});
