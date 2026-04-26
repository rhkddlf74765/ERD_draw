import { requireSession, logout } from './auth.js';
import { createLine, patchLine, deleteLine as requestDeleteLine, drawDiagram } from './api.js';
import { createDiagramRenderer } from './diagram.js';
import {
  ensureDefaultProject,
  getProjects,
  createProject,
  updateProject,
  deleteProject,
  getProject,
  setActiveProject,
} from './projectStore.js';

const EXEC_REALTIME = 'REALTIME';
const EXEC_MANUAL = 'MANUAL';
const MAX_INDENT = 4;

const dom = {
  editorRoot: document.getElementById('editor-root'),
  displayMode: document.getElementById('display-mode'),
  realtimeToggle: document.getElementById('realtime-toggle'),
  drawBtn: document.getElementById('draw-btn'),
  renderStatus: document.getElementById('render-status'),
  repoA: document.getElementById('repo-a'),
  repoB: document.getElementById('repo-b'),
  diagramOverlay: document.getElementById('diagram-overlay'),
  diagramCanvas: document.getElementById('diagram-canvas'),
  accountName: document.getElementById('account-name'),
  accountMenuBtn: document.getElementById('account-menu-btn'),
  accountDropdown: document.getElementById('account-dropdown'),
  logoutBtn: document.getElementById('logout-btn'),
  goSignupBtn: document.getElementById('go-signup-btn'),
  placeholderDropdown: document.getElementById('placeholder-dropdown'),
  placeholderTitle: document.getElementById('placeholder-title'),
  placeholderContent: document.getElementById('placeholder-content'),
  projectModalBackdrop: document.getElementById('project-modal-backdrop'),
  projectMenuBtn: document.getElementById('project-menu-btn'),
  closeProjectModal: document.getElementById('close-project-modal'),
  createProjectBtn: document.getElementById('create-project-btn'),
  newProjectName: document.getElementById('new-project-name'),
  projectList: document.getElementById('project-list'),
  saveProjectBtn: document.getElementById('save-project-btn'),
  loadProjectBtn: document.getElementById('load-project-btn'),
  activeProjectChip: document.getElementById('active-project-chip'),
  toast: document.getElementById('toast'),
};

const diagramRenderer = createDiagramRenderer(dom.diagramCanvas, dom.diagramOverlay);

const state = {
  session: null,
  activeProjectId: null,
  lineCounter: -1,
  lastSentMap: new Map(),
  toastTimer: null,
};

bootstrap();

async function bootstrap() {
  const session = await requireSession();
  if (!session) {
    return;
  }

  state.session = session;
  init().catch((error) => {
    showToast(error.message || '워크스페이스를 불러오지 못했습니다.');
  });
}

async function init() {
  dom.accountName.textContent = state.session.name;
  const projects = await ensureDefaultProject();
  const selected = projects.find((project) => project.selected) ?? projects[0];
  await applyProject(selected);
  await renderProjectList();
  setDrawButtonVisibility();
  renderFallbackPreview();
  bindEvents();
}

function bindEvents() {
  dom.realtimeToggle.addEventListener('change', async () => {
    await syncProjectDraft();
    setDrawButtonVisibility();
    if (dom.realtimeToggle.checked) {
      renderFallbackPreview();
    }
  });

  dom.displayMode.addEventListener('change', async () => {
    await syncProjectDraft();
    renderRepoByMode();
    if (dom.realtimeToggle.checked) {
      renderFallbackPreview();
    }
  });

  dom.drawBtn.addEventListener('click', async () => {
    await drawCurrentProject();
  });

  dom.accountMenuBtn.addEventListener('click', (event) => {
    toggleDropdown(dom.accountDropdown, event.currentTarget);
    hideDropdown(dom.placeholderDropdown);
  });

  dom.logoutBtn.addEventListener('click', async () => logout());
  dom.goSignupBtn.addEventListener('click', () => {
    window.location.href = '/signup';
  });

  document.querySelectorAll('[data-placeholder]').forEach((button) => {
    button.addEventListener('click', (event) => {
      const key = event.currentTarget.dataset.placeholder;
      const contentMap = {
        'view-menu': {
          title: '보기',
          content: '다이어그램 뷰와 레이아웃 설정은 이후 확장 예정입니다.',
        },
        'settings-menu': {
          title: '설정',
          content: '렌더링 옵션과 서버 연결 설정은 추후 확장할 수 있습니다.',
        },
      };

      const picked = contentMap[key];
      dom.placeholderTitle.textContent = picked.title;
      dom.placeholderContent.textContent = picked.content;
      toggleDropdown(dom.placeholderDropdown, event.currentTarget);
      hideDropdown(dom.accountDropdown);
    });
  });

  dom.projectMenuBtn.addEventListener('click', openProjectModal);
  dom.closeProjectModal.addEventListener('click', closeProjectModal);
  dom.projectModalBackdrop.addEventListener('click', (event) => {
    if (event.target === dom.projectModalBackdrop) {
      closeProjectModal();
    }
  });

  dom.createProjectBtn.addEventListener('click', async () => {
    const created = await createProject(dom.newProjectName.value);
    dom.newProjectName.value = '';
    await applyProject(created, true);
    await renderProjectList();
    showToast('새 workspace가 생성되었습니다.');
  });

  dom.saveProjectBtn.addEventListener('click', async () => {
    await syncProjectDraft();
    showToast('현재 workspace 내용을 저장했습니다.');
  });

  dom.loadProjectBtn.addEventListener('click', openProjectModal);

  document.addEventListener('click', (event) => {
    const target = event.target;
    if (!dom.accountDropdown.contains(target) && !dom.accountMenuBtn.contains(target)) {
      hideDropdown(dom.accountDropdown);
    }
    if (!dom.placeholderDropdown.contains(target) && !target.closest('[data-placeholder]')) {
      hideDropdown(dom.placeholderDropdown);
    }
  });

  window.addEventListener('beforeunload', () => {
    syncProjectDraft().catch(() => null);
  });
}

function setDrawButtonVisibility() {
  dom.drawBtn.classList.toggle('hidden', dom.realtimeToggle.checked);
}

function getExecutionPolicy() {
  return dom.realtimeToggle.checked ? EXEC_REALTIME : EXEC_MANUAL;
}

async function getActiveProject() {
  return getProject(state.activeProjectId);
}

async function applyProject(project, shouldSelect = false) {
  if (!project) return;

  if (shouldSelect || !project.selected) {
    project = await setActiveProject(project.id);
  }

  state.activeProjectId = project.id;
  state.lastSentMap.clear();
  state.lineCounter = -1;

  dom.activeProjectChip.textContent = `워크스페이스: ${project.name}`;
  dom.displayMode.value = project.settings?.displayMode ?? 'BOTH';
  dom.realtimeToggle.checked = project.settings?.realtime ?? true;
  setDrawButtonVisibility();
  renderLines(project.lines?.length ? project.lines : [{ lineNumber: 0, content: '', indent: 0 }]);
  renderRepoByMode();
  renderFallbackPreview();
}

function renderLines(lines) {
  dom.editorRoot.innerHTML = '';
  const sorted = [...lines].sort((a, b) => a.lineNumber - b.lineNumber);
  sorted.forEach((line) => appendLine(line, false));

  if (sorted.length === 0) {
    appendLine({ lineNumber: 0, content: '', indent: 0 }, true);
  }
}

function appendLine(line, shouldFocus = false) {
  state.lineCounter = Math.max(state.lineCounter, Number(line.lineNumber));

  const item = document.createElement('div');
  item.className = 'line-item';
  item.dataset.lineNumber = String(line.lineNumber);
  item.dataset.indent = String(line.indent ?? 0);
  item.style.setProperty('--indent-size', `${(line.indent ?? 0) * 34}px`);

  item.innerHTML = `
    <div class="line-wrapper">
      <div class="line-number">${line.lineNumber}</div>
      <input type="text" class="input-field" placeholder="내용을 입력하세요..." />
      <button class="delete-line-btn" type="button" title="삭제">X</button>
    </div>
    <div class="response-msg"></div>
  `;

  const input = item.querySelector('.input-field');
  const deleteBtn = item.querySelector('.delete-line-btn');
  input.value = line.content ?? '';

  input.addEventListener('input', async () => {
    await syncProjectDraft();
    if (dom.realtimeToggle.checked) {
      renderFallbackPreview();
    }
  });

  input.addEventListener('keydown', async (event) => {
    if (event.key === 'Tab') {
      event.preventDefault();
      updateLineIndent(item, event.shiftKey ? -1 : 1);
      return;
    }

    if (event.key === 'Enter') {
      event.preventDefault();
      await syncProjectDraft();

      const content = input.value.trim();
      if (content) {
        await submitLine(item, false);
      }

      const next = findLineElement(Number(item.dataset.lineNumber) + 1);
      if (next) {
        next.querySelector('.input-field')?.focus();
      } else {
        const appended = appendBlankLine();
        appended.querySelector('.input-field')?.focus();
      }
    }
  });

  input.addEventListener('blur', async () => {
    const content = input.value.trim();
    if (!content) {
      await syncProjectDraft();
      if (dom.realtimeToggle.checked) renderFallbackPreview();
      return;
    }

    const lineNumber = Number(item.dataset.lineNumber);
    const last = state.lastSentMap.get(lineNumber);
    if (last !== undefined && last !== content) {
      await submitLine(item, true);
    }
  });

  deleteBtn.addEventListener('click', async () => {
    await removeLine(item);
  });

  dom.editorRoot.appendChild(item);
  if (shouldFocus) {
    input.focus();
  }
  return item;
}

function appendBlankLine() {
  const nextLine = state.lineCounter + 1;
  return appendLine({ lineNumber: nextLine, content: '', indent: 0 }, true);
}

function updateLineIndent(item, delta) {
  const current = Number(item.dataset.indent || 0);
  const next = Math.min(MAX_INDENT, Math.max(0, current + delta));
  item.dataset.indent = String(next);
  item.style.setProperty('--indent-size', `${next * 34}px`);
  syncProjectDraft().catch(() => null);
  if (dom.realtimeToggle.checked) {
    renderFallbackPreview();
  }
}

function findLineElement(lineNumber) {
  return dom.editorRoot.querySelector(`.line-item[data-line-number="${lineNumber}"]`);
}

async function submitLine(item, isPatch) {
  const lineNumber = Number(item.dataset.lineNumber);
  const input = item.querySelector('.input-field');
  const content = input.value.trim();
  if (!content) return false;

  showLineStatus(item, 'loading', '분석 중입니다.');
  await syncProjectDraft();

  const payload = {
    workspaceId: state.activeProjectId,
    lineNumber,
    content,
    displayMode: dom.displayMode.value,
    executionPolicy: getExecutionPolicy(),
  };

  try {
    const data = isPatch || state.lastSentMap.has(lineNumber)
      ? await patchLine(payload)
      : await createLine(payload);

    state.lastSentMap.set(lineNumber, content);
    showLineStatus(item, 'success', data?.message || (isPatch ? '수정 내용이 반영되었습니다.' : '입력이 반영되었습니다.'));

    if (getExecutionPolicy() === EXEC_REALTIME) {
      applyServerState(data);
    } else {
      dom.renderStatus.textContent = '수동 모드 초안 저장됨';
    }

    await syncProjectDraft();
    return true;
  } catch (error) {
    showLineStatus(item, 'error', error.message || '서버 연결에 실패했습니다. 로컬 미리보기만 제공합니다.');
    dom.renderStatus.textContent = '서버 미연결 상태';
    renderFallbackPreview();
    await syncProjectDraft();
    return true;
  }
}

async function removeLine(item) {
  const allItems = [...dom.editorRoot.querySelectorAll('.line-item')];
  const lineNumber = Number(item.dataset.lineNumber);

  if (allItems.length === 1) {
    item.querySelector('.input-field').value = '';
    state.lastSentMap.delete(lineNumber);
    showLineStatus(item, 'success', '마지막 줄을 비웠습니다.');
    await syncProjectDraft();
    renderFallbackPreview();
    return;
  }

  try {
    if (state.lastSentMap.has(lineNumber)) {
      await requestDeleteLine({
        workspaceId: state.activeProjectId,
        lineNumber,
        displayMode: dom.displayMode.value,
        executionPolicy: getExecutionPolicy(),
      });
      state.lastSentMap.delete(lineNumber);
    }
  } catch {
    showToast('서버 삭제 요청은 실패했지만 화면에서는 줄을 제거했습니다.');
  }

  item.remove();
  await syncProjectDraft();
  renderFallbackPreview();
}

async function drawCurrentProject() {
  await syncProjectDraft();

  try {
    const data = await drawDiagram({
      workspaceId: state.activeProjectId,
      displayMode: dom.displayMode.value,
    });
    applyServerState(data);
    showToast('다이어그램을 불러왔습니다.');
  } catch {
    dom.renderStatus.textContent = '서버 미연결 상태';
    renderFallbackPreview();
    showToast('서버 연결 실패로 로컬 미리보기를 표시합니다.');
  }
}

function showLineStatus(item, type, message) {
  const view = item.querySelector('.response-msg');
  if (!view) return;

  view.className = 'response-msg';
  if (type === 'loading') view.classList.add('status-loading');
  if (type === 'success') view.classList.add('status-success');
  if (type === 'error') view.classList.add('status-error');
  view.textContent = message;
}

function extractLinesFromDom() {
  return [...dom.editorRoot.querySelectorAll('.line-item')]
    .map((item) => ({
      lineNumber: Number(item.dataset.lineNumber),
      content: item.querySelector('.input-field')?.value ?? '',
      indent: Number(item.dataset.indent || 0),
    }))
    .sort((a, b) => a.lineNumber - b.lineNumber);
}

async function syncProjectDraft() {
  const activeProject = await getActiveProject();
  if (!activeProject) return;

  await updateProject(activeProject.id, (project) => {
    project.lines = extractLinesFromDom();
    project.settings = {
      displayMode: dom.displayMode.value,
      realtime: dom.realtimeToggle.checked,
    };
    return project;
  });
}

async function renderProjectList() {
  const projects = await getProjects();
  dom.projectList.innerHTML = '';

  projects.forEach((project) => {
    const row = document.createElement('div');
    row.className = 'project-row';
    if (String(project.id) === String(state.activeProjectId)) row.classList.add('active');

    row.innerHTML = `
      <div class="project-row-main">
        <div class="project-row-title">${escapeHtml(project.name)}</div>
        <div class="project-row-meta">마지막 저장 ${formatDate(project.updatedAt)} · 줄 수 ${project.lines?.length ?? 0}</div>
      </div>
      <div class="project-row-actions">
        <button class="toolbar-btn" type="button" data-action="open">열기</button>
        <button class="toolbar-btn" type="button" data-action="delete">삭제</button>
      </div>
    `;

    row.querySelector('[data-action="open"]').addEventListener('click', async () => {
      await syncProjectDraft();
      await applyProject(project, true);
      await renderProjectList();
      closeProjectModal();
      showToast(`${project.name} workspace를 불러왔습니다.`);
    });

    row.querySelector('[data-action="delete"]').addEventListener('click', async () => {
      const projectsNow = await getProjects();
      if (projectsNow.length === 1) {
        showToast('workspace는 최소 1개 이상 필요합니다.');
        return;
      }

      await deleteProject(project.id);
      const nextProjects = await getProjects();
      if (String(project.id) === String(state.activeProjectId)) {
        await applyProject(nextProjects[0], true);
      }
      await renderProjectList();
      showToast('workspace를 삭제했습니다.');
    });

    dom.projectList.appendChild(row);
  });
}

function openProjectModal() {
  syncProjectDraft()
    .then(() => renderProjectList())
    .catch(() => null);
  dom.projectModalBackdrop.classList.remove('hidden');
}

function closeProjectModal() {
  dom.projectModalBackdrop.classList.add('hidden');
}

function toggleDropdown(dropdown, anchor) {
  const rect = anchor.getBoundingClientRect();
  const isHidden = dropdown.classList.contains('hidden');

  hideDropdown(dom.accountDropdown === dropdown ? dom.placeholderDropdown : dom.accountDropdown);
  hideDropdown(dom.placeholderDropdown === dropdown ? dom.accountDropdown : dom.placeholderDropdown);

  if (!isHidden) {
    dropdown.classList.add('hidden');
    return;
  }

  dropdown.style.top = `${rect.bottom + 10}px`;
  dropdown.style.left = `${Math.max(16, rect.left)}px`;
  dropdown.classList.remove('hidden');
}

function hideDropdown(dropdown) {
  dropdown.classList.add('hidden');
}

function showToast(message) {
  dom.toast.textContent = message;
  dom.toast.classList.remove('hidden');
  window.clearTimeout(state.toastTimer);
  state.toastTimer = window.setTimeout(() => {
    dom.toast.classList.add('hidden');
  }, 2200);
}

function applyServerState(data) {
  renderRepo(dom.repoA, data?.repoA ?? data?.repositoryA ?? null, 'A');
  renderRepo(dom.repoB, data?.repoB ?? data?.repositoryB ?? null, 'B');

  if (data?.diagram) {
    diagramRenderer.render(data.diagram);
    dom.renderStatus.textContent = '서버 반영 완료';
  } else {
    renderFallbackPreview();
  }
}

function renderRepoByMode() {
  const mode = dom.displayMode.value;

  if (mode === 'REPO_A') {
    dom.repoA.parentElement.style.display = 'block';
    dom.repoB.parentElement.style.display = 'none';
  } else if (mode === 'REPO_B') {
    dom.repoA.parentElement.style.display = 'none';
    dom.repoB.parentElement.style.display = 'block';
  } else {
    dom.repoA.parentElement.style.display = 'block';
    dom.repoB.parentElement.style.display = 'block';
  }
}

function renderRepo(container, repoData, label) {
  if (!container) return;
  container.innerHTML = '';

  if (!repoData) {
    container.innerHTML = `<p class="repo-empty">Repo ${label}에 표시할 데이터가 없습니다.</p>`;
    return;
  }

  if (typeof repoData === 'string') {
    const card = document.createElement('div');
    card.className = 'storage-card';
    card.innerHTML = `<div class="storage-details">${escapeHtml(repoData)}</div>`;
    container.appendChild(card);
    return;
  }

  const items = Array.isArray(repoData)
    ? repoData
    : Array.isArray(repoData.items)
      ? repoData.items
      : [repoData];

  if (items.length === 0) {
    container.innerHTML = `<p class="repo-empty">Repo ${label}에 표시할 데이터가 없습니다.</p>`;
    return;
  }

  items.forEach((item) => {
    const card = document.createElement('div');
    card.className = 'storage-card';

    const title = item.title ?? item.name ?? item.entity ?? `Repo ${label} item`;
    const line = item.line ?? item.lineNumber ?? item.lineNum ?? '-';
    const details = item.details ?? item.text ?? JSON.stringify(item, null, 2);

    card.innerHTML = `
      <div class="storage-line">Line Reference: ${escapeHtml(line)}</div>
      <div class="storage-title">${escapeHtml(title)}</div>
      <div class="storage-details">${escapeHtml(details)}</div>
    `;
    container.appendChild(card);
  });
}

function renderFallbackPreview() {
  const lines = extractLinesFromDom();
  const diagram = buildFallbackDiagram(lines);
  diagramRenderer.render(diagram);
  dom.renderStatus.textContent = dom.realtimeToggle.checked ? '실시간 로컬 미리보기' : '수동 모드';

  const repoPreview = lines
    .filter((line) => line.content.trim())
    .map((line) => ({
      lineNumber: line.lineNumber,
      title: line.indent === 0 ? 'Root DSL' : 'Nested DSL',
      details: `${'  '.repeat(line.indent)}${line.content.trim()}`,
    }));

  renderRepo(dom.repoA, repoPreview, 'A');
  renderRepo(dom.repoB, repoPreview, 'B');
  renderRepoByMode();
}

function buildFallbackDiagram(lines) {
  const cleaned = lines.filter((line) => line.content.trim().length > 0);
  const nodes = [];
  const edges = [];

  let currentNode = null;
  let entityIndex = 0;
  const byName = new Map();

  cleaned.forEach((line) => {
    const content = line.content.trim();

    if (line.indent === 0) {
      const relationMatch = content.match(/^(.+?)\s*->\s*(.+)$/);
      if (relationMatch) {
        const fromName = relationMatch[1].trim();
        const toName = relationMatch[2].trim();
        ensureNode(fromName);
        ensureNode(toName);
        edges.push({ from: slug(fromName), to: slug(toName), label: 'relation' });
        currentNode = null;
        return;
      }

      const name = content.split(/[(:\s]/)[0] || `Entity${entityIndex + 1}`;
      const node = ensureNode(name, content, entityIndex);
      entityIndex += 1;
      currentNode = node;
      return;
    }

    if (currentNode) {
      currentNode.attributes.push(content);
    }
  });

  return { nodes, edges };

  function ensureNode(name, fullLabel = name, index = nodes.length) {
    const id = slug(name);
    if (byName.has(id)) return byName.get(id);

    const node = {
      id,
      label: fullLabel,
      x: 40 + (index % 2) * 300,
      y: 40 + Math.floor(index / 2) * 220,
      w: 240,
      attributes: [],
    };
    nodes.push(node);
    byName.set(id, node);
    return node;
  }
}

function slug(value) {
  return String(value).trim().toLowerCase().replace(/[^a-z0-9가-힣]+/g, '-');
}

function escapeHtml(value) {
  return String(value ?? '')
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#039;');
}

function formatDate(iso) {
  if (!iso) return '-';
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return '-';
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')} ${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`;
}
