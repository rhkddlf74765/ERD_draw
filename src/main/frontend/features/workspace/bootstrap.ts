import { requireSession, logout } from '../../services/auth';
import {
  createLine,
  deleteLine as requestDeleteLine,
  insertLineSlot as requestInsertLineSlot,
  saveWorkspaceDiagram,
} from '../../services/api';
import { createDiagramRenderer } from '../../renderers/diagramRenderer';
import {
  createProject,
  deleteProject,
  ensureDefaultProject,
  getProjects,
  setActiveProject,
  updateProject,
} from '../../stores/projectStore';
import type { DiagramCommandResponse, DiagramData, LineData, Session, WorkspaceProject } from '../../types';
import { MAX_INDENT } from './constants';
import { getWorkspaceDom, type WorkspaceDom } from './dom';
import {
  findLineMappingByLineNumber,
  normalizeLineNumber,
  rehydrateEditorMappings,
  updateLineNumberView,
} from './editorSync';
import { formatDate, renderRepo, renderRepoByMode, renderStoredDiagram } from './repositoryView';

type WorkspaceState = {
  session: Session | null;
  activeProjectId: number | null;
  lineCounter: number;
  lastSentMap: Map<number, string>;
  toastTimer: number | null;
  activeDiagramType: string;
};

export async function bootstrapWorkspaceApp(): Promise<void> {
  const dom = getWorkspaceDom();
  const state: WorkspaceState = {
    session: null,
    activeProjectId: null,
    lineCounter: -1,
    lastSentMap: new Map<number, string>(),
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

  function bindEvents(): void {
    dom.accountMenuBtn.addEventListener('click', (event) => {
      toggleDropdown(dom.accountDropdown, event.currentTarget as HTMLElement);
      hideDropdown(dom.placeholderDropdown);
    });

    dom.logoutBtn.addEventListener('click', async () => logout());
    dom.goSignupBtn.addEventListener('click', () => {
      window.location.href = '/signup';
    });

    dom.displayMode.addEventListener('change', () => {
      state.activeDiagramType = resolveCurrentDiagramType();
      renderRepoByMode(dom);
      void persistWorkspaceState().catch(() => {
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
      const target = event.target as Node;
      if (!dom.accountDropdown.contains(target) && !dom.accountMenuBtn.contains(target)) {
        hideDropdown(dom.accountDropdown);
      }
    });
  }

  async function applyProject(project: WorkspaceProject, shouldSelect = false): Promise<void> {
    let nextProject = project;
    if (shouldSelect || !project.selected) {
      nextProject = await setActiveProject(project.id);
    }

    state.activeProjectId = nextProject.id;
    state.lineCounter = -1;
    state.lastSentMap.clear();

    dom.activeProjectChip.textContent = `Workspace: ${nextProject.name}`;
    dom.displayMode.value = nextProject.settings.displayMode ?? 'DUAL_MODEL';

    renderLines(nextProject.lines);
    rehydrateEditorMappings(dom.editorRoot, nextProject, state);
    renderRepo(dom.repoA, [], 'A');
    renderRepo(dom.repoB, [], 'B');
    renderRepoByMode(dom);
    renderStoredDiagram(nextProject, diagramRenderer, dom, state);
  }

  function renderLines(lines: LineData[]): void {
    dom.editorRoot.innerHTML = '';
    const sorted = [...lines].sort((a, b) => a.lineNumber - b.lineNumber);
    sorted.forEach((line) => appendLine(line));
    if (sorted.length === 0) {
      appendLine({ lineNumber: 0, content: '', indent: 0 }, true);
    }
  }

  function appendLine(line: LineData, shouldFocus = false, insertBefore: ChildNode | null = null): HTMLElement {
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

    const input = item.querySelector<HTMLInputElement>('.input-field')!;
    const deleteBtn = item.querySelector<HTMLButtonElement>('.delete-line-btn')!;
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

        appendBlankLine().querySelector<HTMLInputElement>('.input-field')?.focus();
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
        next.querySelector<HTMLInputElement>('.input-field')?.focus();
        return;
      }

      appendBlankLine().querySelector<HTMLInputElement>('.input-field')?.focus();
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

  function appendBlankLine(): HTMLElement {
    const nextLine = state.lineCounter + 1;
    return appendLine({ lineNumber: nextLine, content: '', indent: 0 }, true);
  }

  function updateLineIndent(item: HTMLElement, delta: number): void {
    const current = Number(item.dataset.indent || 0);
    const next = Math.min(MAX_INDENT, Math.max(0, current + delta));
    item.dataset.indent = String(next);
    item.style.setProperty('--indent-size', `${next * 34}px`);
  }

  function findLineElement(lineNumber: number): HTMLElement | null {
    return dom.editorRoot.querySelector<HTMLElement>(`.line-item[data-line-number="${lineNumber}"]`);
  }

  function focusLineInput(lineNumber: number): void {
    const line = findLineElement(lineNumber);
    line?.querySelector<HTMLInputElement>('.input-field')?.focus();
  }

  async function submitLine(item: HTMLElement): Promise<boolean> {
    const lineNumber = normalizeLineNumber(item.dataset.lineNumber);
    const input = item.querySelector<HTMLInputElement>('.input-field');
    const content = input?.value.trim() ?? '';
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
        workspaceId: state.activeProjectId as number,
        lineNumber,
        content,
        displayMode: dom.displayMode.value,
      };

      const data = await createLine(payload);
      state.lastSentMap.set(lineNumber, content);
      const lineMapping = findLineMappingByLineNumber(data.lineMappings, lineNumber);
      if (lineMapping?.elementId != null) {
        item.dataset.elementId = String(lineMapping.elementId);
      }
      showLineStatus(item, 'success', data.message || 'Applied.');
      applyServerState(data, { submittedItem: item, submittedLineNumber: lineNumber });
      await persistWorkspaceState();
      return true;
    } catch (error) {
      showLineStatus(item, 'error', error instanceof Error ? error.message : 'Request failed.');
      dom.renderStatus.textContent = 'Server error';
      return false;
    }
  }

  async function removeLine(item: HTMLElement): Promise<void> {
    const allItems = [...dom.editorRoot.querySelectorAll<HTMLElement>('.line-item')];
    const lineNumber = normalizeLineNumber(item.dataset.lineNumber);

    if (lineNumber === null) {
      showToast('Invalid line number.');
      return;
    }

    if (allItems.length === 1) {
      const input = item.querySelector<HTMLInputElement>('.input-field');
      if (input) {
        input.value = '';
      }
      delete item.dataset.elementId;
      state.lastSentMap.delete(lineNumber);
      showLineStatus(item, 'success', 'Line cleared.');
      await persistWorkspaceState();
      return;
    }

    try {
      const data = await requestDeleteLine({
        workspaceId: state.activeProjectId as number,
        lineNumber,
        displayMode: dom.displayMode.value,
      });
      state.lastSentMap.delete(lineNumber);
      applyServerState(data, { deletedLineNumber: lineNumber });
      await persistWorkspaceState();
    } catch (error) {
      showToast(error instanceof Error ? error.message : 'Delete failed.');
    }
  }

  function showLineStatus(item: HTMLElement, type: 'loading' | 'success' | 'error', message: string): void {
    const view = item.querySelector<HTMLElement>('.response-msg');
    if (!view) {
      return;
    }

    view.className = 'response-msg';
    if (type === 'loading') view.classList.add('status-loading');
    if (type === 'success') view.classList.add('status-success');
    if (type === 'error') view.classList.add('status-error');
    view.textContent = message;
  }

  async function renderProjectList(): Promise<void> {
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

      row.querySelector<HTMLButtonElement>('[data-action="open"]')?.addEventListener('click', async () => {
        await applyProject(project, true);
        await renderProjectList();
        closeProjectModal();
        showToast(`Loaded ${project.name}.`);
      });

      row.querySelector<HTMLButtonElement>('[data-action="delete"]')?.addEventListener('click', async () => {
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

  function openProjectModal(): void {
    void renderProjectList().catch(() => null);
    dom.projectModalBackdrop.classList.remove('hidden');
  }

  function closeProjectModal(): void {
    dom.projectModalBackdrop.classList.add('hidden');
  }

  function toggleDropdown(dropdown: HTMLElement, anchor: HTMLElement): void {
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

  function hideDropdown(dropdown: HTMLElement): void {
    dropdown.classList.add('hidden');
  }

  function showToast(message: string): void {
    dom.toast.textContent = message;
    dom.toast.classList.remove('hidden');
    if (state.toastTimer !== null) {
      window.clearTimeout(state.toastTimer);
    }
    state.toastTimer = window.setTimeout(() => {
      dom.toast.classList.add('hidden');
    }, 2200);
  }

  function applyServerState(
    data: DiagramCommandResponse,
    context: { submittedItem?: HTMLElement; submittedLineNumber?: number; deletedLineNumber?: number; insertedLineNumber?: number } = {},
  ): void {
    if (Array.isArray(data.lines)) {
      renderLines(data.lines);
      rehydrateEditorMappings(dom.editorRoot, { lineMappings: data.lineMappings ?? [] } as WorkspaceProject, state);
    }
    renderRepo(dom.repoA, data.repoA ?? [], 'A');
    renderRepo(dom.repoB, data.repoB ?? [], 'B');
    renderRepoByMode(dom);
    if (data.diagram) {
      state.activeDiagramType = resolveCurrentDiagramType();
      diagramRenderer.render(data.diagram);
      dom.renderStatus.textContent = 'Server synced';
      return;
    }

    diagramRenderer.clear();
    dom.renderStatus.textContent = 'Idle';
  }

  async function insertBlankLineAfter(item: HTMLElement): Promise<number> {
    const currentLineNumber = normalizeLineNumber(item.dataset.lineNumber);
    if (currentLineNumber === null) {
      throw new Error('Invalid line number for insertion.');
    }

    const data = await requestInsertLineSlot({
      workspaceId: state.activeProjectId as number,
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

  function shiftLineNumbersFrom(startLineNumber: number, delta: number): void {
    const items = [...dom.editorRoot.querySelectorAll<HTMLElement>('.line-item')];

    items.forEach((item) => {
      const currentLineNumber = normalizeLineNumber(item.dataset.lineNumber);
      if (currentLineNumber === null || currentLineNumber < startLineNumber) {
        return;
      }

      updateLineNumberView(item, currentLineNumber + delta);
    });

    const shiftedMap = new Map<number, string>();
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

  async function persistCurrentDiagram(diagram: DiagramData): Promise<void> {
    if (!state.activeProjectId) {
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

  async function persistWorkspaceState(): Promise<void> {
    if (!state.activeProjectId) {
      return;
    }

    await updateProject(state.activeProjectId, (project) => ({
      ...project,
      settings: {
        ...project.settings,
        displayMode: dom.displayMode.value,
      },
    }));
  }

  function resolveCurrentDiagramType(): string {
    return dom.displayMode.value === 'RELATIONAL_ONLY' ? 'relational' : 'erd';
  }
}
