import { requireSession, logout } from '../../services/auth.js';
import {
  createLine,
  deleteLine as requestDeleteLine,
  insertLineSlot as requestInsertLineSlot,
  saveWorkspaceDiagram,
} from '../../services/api.js';
import { createDiagramRenderer } from '../../renderers/diagramRenderer.js';
import {
  ensureDefaultProject,
  getProjects,
  createProject,
  deleteProject,
  setActiveProject,
  updateProject,
} from '../../stores/projectStore.js';
import { MAX_INDENT } from './constants.js';
import { getWorkspaceDom } from './dom.js';
import {
  findLineMappingByLineNumber,
  normalizeLineNumber,
  rehydrateEditorMappings,
  updateLineNumberView,
} from './editorSync.js';
import {
  formatDate,
  renderRepo,
  renderRepoByMode,
  renderStoredDiagram,
} from './repositoryView.js';

export async function bootstrapWorkspaceApp() {
  const dom = getWorkspaceDom();
  const state = {
    session: null,
    activeProjectId: null,
    lineCounter: -1,
    lastSentMap: new Map(),
    toastTimer: null,
    activeDiagramType: 'erd',
  };
  const diagramRenderer = createDiagramRenderer(dom.diagramCanvas, dom.diagramOverlay, {
    onDiagramChanged: persistCurrentDiagram,
  });

  const session = await requireSession();
  if (!session) {
    return;
  }

  state.session = session;
  dom.accountName.textContent = session.name;

  const projects = await ensureDefaultProject();
  const selected = projects.find((project) => project.selected) ?? projects[0];

  bindEvents();
  await applyProject(selected, true);
  await renderProjectList();

  function bindEvents() {
    dom.accountMenuBtn.addEventListener('click', (event) => {
      toggleDropdown(dom.accountDropdown, event.currentTarget);
      hideDropdown(dom.placeholderDropdown);
    });

    dom.logoutBtn.addEventListener('click', async () => logout());
    dom.goSignupBtn.addEventListener('click', () => {
      window.location.href = '/signup';
    });

    dom.displayMode.addEventListener('change', () => {
      state.activeDiagramType = resolveCurrentDiagramType();
      renderRepoByMode(dom);
      persistWorkspaceState().catch(() => {
        dom.renderStatus.textContent = 'Workspace save failed';
      });
    });

    dom.projectMenuBtn.addEventListener('click', openProjectModal);
    dom.loadProjectBtn.addEventListener('click', openProjectModal);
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
      showToast('Workspace created.');
    });

    document.addEventListener('click', (event) => {
      const target = event.target;
      if (!dom.accountDropdown.contains(target) && !dom.accountMenuBtn.contains(target)) {
        hideDropdown(dom.accountDropdown);
      }
    });
  }

  async function applyProject(project, shouldSelect = false) {
    if (!project) {
      return;
    }

    if (shouldSelect || !project.selected) {
      project = await setActiveProject(project.id);
    }

    state.activeProjectId = project.id;
    state.lineCounter = -1;
    state.lastSentMap.clear();

    dom.activeProjectChip.textContent = `Workspace: ${project.name}`;
    dom.displayMode.value = project.settings?.displayMode ?? 'DUAL_MODEL';

    renderLines(project.lines);
    rehydrateEditorMappings(dom.editorRoot, project, state);
    renderRepo(dom.repoA, [], 'A');
    renderRepo(dom.repoB, [], 'B');
    renderRepoByMode(dom);
    renderStoredDiagram(project, diagramRenderer, dom, state);
  }

  function renderLines(lines) {
    dom.editorRoot.innerHTML = '';
    const sorted = [...lines].sort((a, b) => a.lineNumber - b.lineNumber);
    sorted.forEach((line) => appendLine(line));
    if (sorted.length === 0) {
      appendLine({ lineNumber: 0, content: '', indent: 0 }, true);
    }
  }

  function appendLine(line, shouldFocus = false, insertBefore = null) {
    const normalizedLineNumber = normalizeLineNumber(line.lineNumber);
    if (normalizedLineNumber === null) {
      throw new Error(`Invalid lineNumber received in appendLine: ${line.lineNumber}`);
    }

    state.lineCounter = Math.max(state.lineCounter, normalizedLineNumber);

    const item = document.createElement('div');
    item.className = 'line-item';
    item.dataset.lineNumber = String(normalizedLineNumber);
    item.dataset.indent = String(line.indent ?? 0);
    item.style.setProperty('--indent-size', `${(line.indent ?? 0) * 34}px`);

    item.innerHTML = `
      <div class="line-wrapper">
        <div class="line-number">${normalizedLineNumber}</div>
        <input type="text" class="input-field" placeholder="Enter DSL line..." />
        <button class="delete-line-btn" type="button" title="Delete">X</button>
      </div>
      <div class="response-msg"></div>
    `;

    const input = item.querySelector('.input-field');
    const deleteBtn = item.querySelector('.delete-line-btn');
    input.value = line.content ?? '';

    input.addEventListener('keydown', async (event) => {
      if (event.key === 'Tab') {
        event.preventDefault();
        updateLineIndent(item, event.shiftKey ? -1 : 1);
        return;
      }

      if (event.key !== 'Enter') {
        return;
      }

      event.preventDefault();
      const content = input.value.trim();
      const currentLineNumber = normalizeLineNumber(item.dataset.lineNumber);
      if (currentLineNumber === null) {
        showLineStatus(item, 'error', 'Invalid line number.');
        dom.renderStatus.textContent = 'Editor state error';
        return;
      }

      if (!content) {
        const nextLine = findLineElement(currentLineNumber + 1);
        if (nextLine) {
          const insertedLineNumber = await insertBlankLineAfter(item);
          focusLineInput(insertedLineNumber);
          return;
        }

        appendBlankLine().querySelector('.input-field')?.focus();
        return;
      }

      if (content) {
        const lastSentContent = state.lastSentMap.get(currentLineNumber);
        if (lastSentContent === content) {
          const insertedLineNumber = await insertBlankLineAfter(item);
          focusLineInput(insertedLineNumber);
          return;
        }

        const submitted = await submitLine(item);
        if (!submitted) {
          return;
        }
      }

      const next = findLineElement(currentLineNumber + 1);
      if (next) {
        next.querySelector('.input-field')?.focus();
        return;
      }

      appendBlankLine().querySelector('.input-field')?.focus();
    });

    deleteBtn.addEventListener('click', async () => {
      await removeLine(item);
    });

    if (insertBefore) {
      dom.editorRoot.insertBefore(item, insertBefore);
    } else {
      dom.editorRoot.appendChild(item);
    }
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
  }

  function findLineElement(lineNumber) {
    return dom.editorRoot.querySelector(`.line-item[data-line-number="${lineNumber}"]`);
  }

  function focusLineInput(lineNumber) {
    const line = findLineElement(lineNumber);
    line?.querySelector('.input-field')?.focus();
  }

  async function submitLine(item) {
    const lineNumber = normalizeLineNumber(item.dataset.lineNumber);
    const input = item.querySelector('.input-field');
    const content = input.value.trim();
    if (!content || lineNumber === null) {
      if (lineNumber === null) {
        showLineStatus(item, 'error', 'Invalid line number.');
        dom.renderStatus.textContent = 'Editor state error';
      }
      return false;
    }

    showLineStatus(item, 'loading', 'Processing...');

    try {
      const payload = {
        workspaceId: state.activeProjectId,
        lineNumber,
        content,
        displayMode: dom.displayMode.value,
      };

      const data = await createLine(payload);
      state.lastSentMap.set(lineNumber, content);
      const lineMapping = findLineMappingByLineNumber(data?.lineMappings, lineNumber);
      if (lineMapping?.elementId != null) {
        item.dataset.elementId = String(lineMapping.elementId);
      }
      showLineStatus(item, 'success', data?.message || 'Applied.');
      applyServerState(data, { submittedItem: item, submittedLineNumber: lineNumber });
      await persistWorkspaceState();
      return true;
    } catch (error) {
      showLineStatus(item, 'error', error.message || 'Request failed.');
      dom.renderStatus.textContent = 'Server error';
      return false;
    }
  }

  async function removeLine(item) {
    const allItems = [...dom.editorRoot.querySelectorAll('.line-item')];
    const lineNumber = normalizeLineNumber(item.dataset.lineNumber);

    if (lineNumber === null) {
      showToast('Invalid line number.');
      return;
    }

    if (allItems.length === 1) {
      item.querySelector('.input-field').value = '';
      delete item.dataset.elementId;
      state.lastSentMap.delete(lineNumber);
      showLineStatus(item, 'success', 'Line cleared.');
      await persistWorkspaceState();
      return;
    }

    try {
      const data = await requestDeleteLine({
        workspaceId: state.activeProjectId,
        lineNumber,
        displayMode: dom.displayMode.value,
      });
      state.lastSentMap.delete(lineNumber);
      applyServerState(data, { deletedLineNumber: lineNumber });
      await persistWorkspaceState();
    } catch (error) {
      showToast(error.message || 'Delete failed.');
    }
  }

  function showLineStatus(item, type, message) {
    const view = item.querySelector('.response-msg');
    if (!view) {
      return;
    }

    view.className = 'response-msg';
    if (type === 'loading') view.classList.add('status-loading');
    if (type === 'success') view.classList.add('status-success');
    if (type === 'error') view.classList.add('status-error');
    view.textContent = message;
  }

  async function renderProjectList() {
    const projects = await getProjects();
    dom.projectList.innerHTML = '';

    projects.forEach((project) => {
      const row = document.createElement('div');
      row.className = 'project-row';
      if (String(project.id) === String(state.activeProjectId)) {
        row.classList.add('active');
      }

      row.innerHTML = `
        <div class="project-row-main">
          <div class="project-row-title">${project.name}</div>
          <div class="project-row-meta">Updated ${formatDate(project.updatedAt)}</div>
        </div>
        <div class="project-row-actions">
          <button class="toolbar-btn" type="button" data-action="open">Open</button>
          <button class="toolbar-btn" type="button" data-action="delete">Delete</button>
        </div>
      `;

      row.querySelector('[data-action="open"]').addEventListener('click', async () => {
        await applyProject(project, true);
        await renderProjectList();
        closeProjectModal();
        showToast(`Loaded ${project.name}.`);
      });

      row.querySelector('[data-action="delete"]').addEventListener('click', async () => {
        const projectsNow = await getProjects();
        if (projectsNow.length === 1) {
          showToast('At least one workspace is required.');
          return;
        }

        await deleteProject(project.id);
        const nextProjects = await getProjects();
        if (String(project.id) === String(state.activeProjectId)) {
          await applyProject(nextProjects[0], true);
        }
        await renderProjectList();
        showToast('Workspace deleted.');
      });

      dom.projectList.appendChild(row);
    });
  }

  function openProjectModal() {
    renderProjectList().catch(() => null);
    dom.projectModalBackdrop.classList.remove('hidden');
  }

  function closeProjectModal() {
    dom.projectModalBackdrop.classList.add('hidden');
  }

  function toggleDropdown(dropdown, anchor) {
    const rect = anchor.getBoundingClientRect();
    const isHidden = dropdown.classList.contains('hidden');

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

  function applyServerState(data, context = {}) {
    if (Array.isArray(data?.lines)) {
      renderLines(data.lines);
      rehydrateEditorMappings(dom.editorRoot, { lineMappings: data?.lineMappings ?? [] }, state);
    }
    renderRepo(dom.repoA, data?.repoA ?? [], 'A');
    renderRepo(dom.repoB, data?.repoB ?? [], 'B');
    renderRepoByMode(dom);
    if (data?.diagram) {
      state.activeDiagramType = resolveCurrentDiagramType();
      diagramRenderer.render(data.diagram);
      dom.renderStatus.textContent = 'Server synced';
    } else {
      diagramRenderer.clear();
      dom.renderStatus.textContent = 'Idle';
    }
  }

  async function insertBlankLineAfter(item) {
    const currentLineNumber = normalizeLineNumber(item.dataset.lineNumber);
    if (currentLineNumber === null) {
      throw new Error('Invalid line number for insertion.');
    }

    const data = await requestInsertLineSlot({
      workspaceId: state.activeProjectId,
      lineNumber: currentLineNumber,
      displayMode: dom.displayMode.value,
    });

    shiftLineNumbersFrom(currentLineNumber + 1, 1);
    appendLine(
      { lineNumber: currentLineNumber + 1, content: '', indent: Number(item.dataset.indent ?? 0) },
      true,
      item.nextSibling,
    );
    applyServerState(data, { insertedLineNumber: currentLineNumber + 1 });
    await persistWorkspaceState();
    return currentLineNumber + 1;
  }

  function shiftLineNumbersFrom(startLineNumber, delta) {
    const items = [...dom.editorRoot.querySelectorAll('.line-item')];

    items.forEach((item) => {
      const currentLineNumber = normalizeLineNumber(item.dataset.lineNumber);
      if (currentLineNumber === null || currentLineNumber < startLineNumber) {
        return;
      }

      updateLineNumberView(item, currentLineNumber + delta);
    });

    const shiftedMap = new Map();
    state.lastSentMap.forEach((content, lineNumber) => {
      if (lineNumber < startLineNumber) {
        shiftedMap.set(lineNumber, content);
        return;
      }

      shiftedMap.set(lineNumber + delta, content);
    });
    state.lastSentMap = shiftedMap;
    state.lineCounter += delta;
  }

  async function persistCurrentDiagram(diagram) {
    if (!state.activeProjectId || !diagram) {
      return;
    }

    try {
      await saveWorkspaceDiagram({
        workspaceId: state.activeProjectId,
        diagramType: state.activeDiagramType,
        nodes: diagram.nodes,
        edges: diagram.edges,
      });
    } catch {
      dom.renderStatus.textContent = 'Diagram save failed';
    }
  }

  async function persistWorkspaceState() {
    if (!state.activeProjectId) {
      return;
    }

    await updateProject(state.activeProjectId, (project) => ({
      ...project,
      settings: {
        ...(project.settings ?? {}),
        displayMode: dom.displayMode.value,
      },
    }));
  }

  function resolveCurrentDiagramType() {
    return dom.displayMode.value === 'RELATIONAL_ONLY' ? 'relational' : 'erd';
  }
}

bootstrapWorkspaceApp();
