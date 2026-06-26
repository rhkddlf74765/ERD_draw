import { requireSession, logout } from '../../services/auth';
import {
  createLine,
  deleteLine as requestDeleteLine,
  drawRelationalModel,
  getSql,
  saveWorkspaceDiagram,
} from '../../services/api';
import { createDiagramRenderer } from '../../renderers/diagramRenderer';
import {
  createProject,
  deleteProject,
  getProjects,
  setActiveProject,
  updateProject,
} from '../../stores/projectStore';
import type { DiagramCommandResponse, DiagramData, LineData, Session, WorkspaceProject } from '../../types';
import { MAX_INDENT } from './constants';
import { getWorkspaceDom, type WorkspaceDom } from './dom';
import {
  findLineElementByLineId,
  findLineMappingByLineNumber,
  normalizeLineNumber,
  rehydrateEditorMappings,
  updateLineIdentity,
  updateLineNumberView,
} from './editorSync';
import { formatDate, renderRepo, renderRepoByMode, renderSql, renderStoredDiagram } from './repositoryView';

type WorkspaceState = {
  session: Session | null;
  activeProjectId: number | null;
  currentSqlDialect: string;
  currentDiagram: DiagramData | null;
  currentRelationalDiagram: DiagramData | null;
  lineCounter: number;
  lastSentMap: Map<number, string>;
  toastTimer: number | null;
  activeDiagramType: string;
};

type LineCommand = NonNullable<DiagramCommandResponse['lineCommands']>[number];

export async function bootstrapWorkspaceApp(): Promise<void> {
  const dom = getWorkspaceDom();
  const state: WorkspaceState = {
    session: null,
    activeProjectId: null,
    currentSqlDialect: 'MYSQL',
    currentDiagram: null,
    currentRelationalDiagram: null,
    lineCounter: -1,
    lastSentMap: new Map<number, string>(),
    toastTimer: null,
    activeDiagramType: 'erd',
  };
  const diagramRenderer = createDiagramRenderer(dom.diagramCanvas, dom.diagramOverlay, {
    onDiagramChanged: persistCurrentDiagram,
  });
  const relationalDiagramRenderer = createDiagramRenderer(
    dom.relationalDiagramCanvas,
    dom.relationalDiagramOverlay,
    {
      onDiagramChanged: async (diagram) => {
        state.currentRelationalDiagram = diagram;
        await persistDiagramSnapshot('relational', diagram);
      },
    },
  );

  const session = await requireSession();
  if (!session) {
    return;
  }

  state.session = session;
  dom.accountName.textContent = session.name;

  const projects = await getProjects();
  if (!Array.isArray(projects) || projects.length === 0) {
    window.location.href = '/workspace/select';
    return;
  }
  const selected = projects.find((project) => project.selected) ?? projects[0];

  bindEvents();
  await applyProject(selected, false);
  await renderProjectList();

  function bindEvents(): void {
    dom.accountMenuBtn.addEventListener('click', (event) => {
      toggleDropdown(dom.accountDropdown, event.currentTarget as HTMLElement);
      hideDropdown(dom.settingsDropdown);
      hideDropdown(dom.placeholderDropdown);
    });

    dom.settingsMenuBtn.addEventListener('click', (event) => {
      dom.settingsDialectSelect.value = state.currentSqlDialect;
      toggleDropdown(dom.settingsDropdown, event.currentTarget as HTMLElement);
      hideDropdown(dom.accountDropdown);
      hideDropdown(dom.placeholderDropdown);
      hideExportDropdowns();
    });

    dom.saveSettingsBtn.addEventListener('click', async () => {
      if (!state.activeProjectId) {
        return;
      }

      const updated = await updateProject(state.activeProjectId, (project) => ({
        ...project,
        sqlDialect: dom.settingsDialectSelect.value,
      }));

      if (!updated) {
        showToast('Settings save failed.');
        return;
      }

      hideDropdown(dom.settingsDropdown);
      state.currentSqlDialect = updated.sqlDialect;
      showToast(`SQL dialect saved: ${updated.sqlDialect}`);
    });

    dom.logoutBtn.addEventListener('click', async () => logout());
    dom.goSignupBtn.addEventListener('click', () => {
      window.location.href = '/signup';
    });

    dom.drawRelationalBtn.addEventListener('click', async () => {
      if (!state.activeProjectId) {
        return;
      }

      clearRelationalError();
      dom.renderStatus.textContent = 'Drawing relational model...';
      try {
        const data = await drawRelationalModel(state.activeProjectId);
        applyServerState(data);
      } catch (error) {
        const message = error instanceof Error ? error.message : 'Relational draw failed';
        showRelationalError(message);
        dom.renderStatus.textContent = message;
        showToast(message);
      }
    });

    dom.getSqlBtn.addEventListener('click', async () => {
      if (!state.activeProjectId) {
        return;
      }

      dom.renderStatus.textContent = 'Generating SQL...';
      try {
        const data = await getSql(state.activeProjectId);
        applyServerState(data);
      } catch (error) {
        const message = error instanceof Error ? error.message : 'SQL generation failed';
        dom.renderStatus.textContent = message;
        showToast(message);
      }
    });

    dom.projectMenuBtn.addEventListener('click', openProjectModal);
    dom.loadProjectBtn.addEventListener('click', openProjectModal);
    dom.erdSortBtn.addEventListener('click', async () => {
      await sortDiagram('erd');
    });
    dom.erdToggleBtn.addEventListener('click', () => {
      toggleSection(dom.erdContent, dom.erdToggleBtn, () => rerenderDiagram('erd'));
    });
    dom.erdExportBtn.addEventListener('click', (event) => {
      toggleExportDropdown(dom.erdExportDropdown, event.currentTarget as HTMLElement, dom.relationalExportDropdown);
    });
    dom.erdExportPngBtn.addEventListener('click', async () => {
      await exportDiagram('erd', 'png');
    });
    dom.erdExportPdfBtn.addEventListener('click', async () => {
      await exportDiagram('erd', 'pdf');
    });
    dom.relationalToggleBtn.addEventListener('click', () => {
      toggleSection(dom.relationalContent, dom.relationalToggleBtn, () => rerenderDiagram('relational'));
    });
    dom.relationalSortBtn.addEventListener('click', async () => {
      await sortDiagram('relational');
    });
    dom.relationalExportBtn.addEventListener('click', (event) => {
      toggleExportDropdown(dom.relationalExportDropdown, event.currentTarget as HTMLElement, dom.erdExportDropdown);
    });
    dom.relationalExportPngBtn.addEventListener('click', async () => {
      await exportDiagram('relational', 'png');
    });
    dom.relationalExportPdfBtn.addEventListener('click', async () => {
      await exportDiagram('relational', 'pdf');
    });
    dom.sqlToggleBtn.addEventListener('click', () => {
      toggleSection(dom.sqlContent, dom.sqlToggleBtn);
    });
    dom.sqlCopyBtn.addEventListener('click', async () => {
      await copySql();
    });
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
      if (!dom.settingsDropdown.contains(target) && !dom.settingsMenuBtn.contains(target)) {
        hideDropdown(dom.settingsDropdown);
      }
      if (!dom.erdExportDropdown.contains(target) && !dom.erdExportBtn.contains(target)) {
        hideDropdown(dom.erdExportDropdown);
      }
      if (!dom.relationalExportDropdown.contains(target) && !dom.relationalExportBtn.contains(target)) {
        hideDropdown(dom.relationalExportDropdown);
      }
    });
  }

  async function applyProject(project: WorkspaceProject, shouldSelect = false): Promise<void> {
    let nextProject = project;
    if (shouldSelect || !project.selected) {
      nextProject = await setActiveProject(project.id);
    }

    state.activeProjectId = nextProject.id;
    state.currentSqlDialect = nextProject.sqlDialect;
    state.currentDiagram = nextProject.erdDiagram?.diagramData ?? null;
    state.currentRelationalDiagram = nextProject.relationalDiagram?.diagramData ?? null;
    state.lineCounter = -1;
    state.lastSentMap.clear();

    dom.activeProjectChip.textContent = `Workspace: ${nextProject.name}`;

    renderLines(nextProject.lines);
    rehydrateEditorMappings(dom.editorRoot, nextProject, state);
    renderSql(dom.repoB, nextProject.sqlContent);
    renderRepoByMode(dom);
    clearRelationalError();
    renderStoredDiagram(nextProject, diagramRenderer, relationalDiagramRenderer, dom, state);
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
    if (line.lineId) {
      item.dataset.lineId = line.lineId;
    }
    if (typeof line.sortKey === 'number') {
      item.dataset.sortKey = String(line.sortKey);
    }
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

      if (event.key === 'ArrowUp' || event.key === 'ArrowDown') {
        const currentLineNumber = normalizeLineNumber(item.dataset.lineNumber);
        if (currentLineNumber !== null) {
          const targetLineNumber = event.key === 'ArrowUp'
            ? currentLineNumber - 1
            : currentLineNumber + 1;
          const targetLine = findLineElement(targetLineNumber);
          if (targetLine) {
            event.preventDefault();
            focusLineInput(targetLineNumber, input.selectionStart ?? input.value.length);
          }
        }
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

  function focusLineInput(lineNumber: number, caretPosition: number | null = null): void {
    const line = findLineElement(lineNumber);
    const targetInput = line?.querySelector<HTMLInputElement>('.input-field');
    if (!targetInput) {
      return;
    }

    targetInput.focus();
    if (caretPosition === null) {
      return;
    }

    const nextPosition = Math.min(caretPosition, targetInput.value.length);
    targetInput.setSelectionRange(nextPosition, nextPosition);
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
        lineId: item.dataset.lineId,
        lineNumber,
        content,
        indent: Number(item.dataset.indent ?? 0),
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
        lineId: item.dataset.lineId,
        lineNumber,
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

  function toggleSection(
    content: HTMLElement,
    button: HTMLButtonElement,
    onExpand?: () => void,
  ): void {
    const collapsed = content.classList.toggle('collapsed');
    button.textContent = collapsed ? '펼치기' : '접기';
    button.setAttribute('aria-expanded', String(!collapsed));
    if (!collapsed && onExpand) {
      window.requestAnimationFrame(onExpand);
    }
  }

  function toggleExportDropdown(dropdown: HTMLElement, anchor: HTMLElement, peerDropdown: HTMLElement): void {
    hideDropdown(dom.accountDropdown);
    hideDropdown(dom.settingsDropdown);
    hideDropdown(peerDropdown);
    toggleDropdown(dropdown, anchor);
  }

  function hideExportDropdowns(): void {
    hideDropdown(dom.erdExportDropdown);
    hideDropdown(dom.relationalExportDropdown);
  }

  function rerenderDiagram(target: 'erd' | 'relational'): void {
    if (target === 'erd') {
      if (hasDiagramContent(state.currentDiagram)) {
        diagramRenderer.render(state.currentDiagram);
      } else {
        diagramRenderer.clear();
      }
      return;
    }

    if (hasDiagramContent(state.currentRelationalDiagram)) {
      relationalDiagramRenderer.render(state.currentRelationalDiagram);
    } else {
      relationalDiagramRenderer.clear();
    }
  }

  function findActiveProjectSnapshot(): WorkspaceProject | null {
    if (!state.activeProjectId) {
      return null;
    }
    return null;
  }

  async function sortDiagram(target: 'erd' | 'relational'): Promise<void> {
    const current = target === 'erd' ? state.currentDiagram : state.currentRelationalDiagram;
    if (!hasDiagramContent(current)) {
      showToast('정렬할 다이어그램이 없습니다.');
      return;
    }

    const nextDiagram = cloneDiagram(current);
    if (target === 'erd') {
      autoLayoutErd(nextDiagram);
      state.currentDiagram = nextDiagram;
      diagramRenderer.render(nextDiagram);
      await persistDiagramSnapshot('erd', nextDiagram);
    } else {
      autoLayoutRelational(nextDiagram);
      state.currentRelationalDiagram = nextDiagram;
      relationalDiagramRenderer.render(nextDiagram);
      await persistDiagramSnapshot('relational', nextDiagram);
    }

    dom.renderStatus.textContent = `${target === 'erd' ? 'ER-Diagram' : 'Relational Model'} sorted`;
    showToast(`${target === 'erd' ? 'ER-Diagram' : 'Relational Model'}을 정렬했습니다.`);
  }

  async function exportDiagram(target: 'erd' | 'relational', format: 'png' | 'pdf'): Promise<void> {
    const diagram = target === 'erd' ? state.currentDiagram : state.currentRelationalDiagram;
    const canvas = target === 'erd' ? dom.diagramCanvas : dom.relationalDiagramCanvas;
    const dropdown = target === 'erd' ? dom.erdExportDropdown : dom.relationalExportDropdown;
    const projectLabel = slugify(dom.activeProjectChip.textContent || 'workspace');

    hideDropdown(dropdown);

    if (!hasDiagramContent(diagram)) {
      showToast('내보낼 다이어그램이 없습니다.');
      return;
    }

    try {
      if (format === 'png') {
        await downloadCanvasAsPng(canvas, `${projectLabel}-${target}-diagram.png`);
      } else {
        await downloadCanvasAsPdf(canvas, `${projectLabel}-${target}-diagram.pdf`);
      }
      showToast(`${target === 'erd' ? 'ER-Diagram' : 'Relational Model'} ${format.toUpperCase()} 다운로드를 시작했습니다.`);
    } catch (error) {
      showToast(error instanceof Error ? error.message : '다이어그램 내보내기에 실패했습니다.');
    }
  }

  async function copySql(): Promise<void> {
    const sqlText = (dom.repoB.textContent ?? '').trim();
    if (!sqlText) {
      showToast('복사할 SQL이 없습니다.');
      return;
    }

    try {
      await navigator.clipboard.writeText(sqlText);
      showToast('SQL을 클립보드에 복사했습니다.');
    } catch {
      showToast('SQL 복사에 실패했습니다.');
    }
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

  function showRelationalError(message: string): void {
    dom.relationalErrorBox.textContent = message;
    dom.relationalErrorBox.classList.remove('hidden');
  }

  function clearRelationalError(): void {
    dom.relationalErrorBox.textContent = '';
    dom.relationalErrorBox.classList.add('hidden');
  }

  function applyServerState(
    data: DiagramCommandResponse,
    context: { submittedItem?: HTMLElement; submittedLineNumber?: number; deletedLineNumber?: number; insertedLineNumber?: number } = {},
  ): void {
    const canApplyCommands = Array.isArray(data.lineCommands) && data.lineCommands.length > 0 && !data.rebaseRequired;
    if (canApplyCommands) {
      applyLineCommands(data.lineCommands);
      rehydrateEditorMappings(dom.editorRoot, { lineMappings: data.lineMappings ?? [] } as WorkspaceProject, state);
    }
    if (!canApplyCommands && Array.isArray(data.lines)) {
      renderLines(data.lines);
      rehydrateEditorMappings(dom.editorRoot, { lineMappings: data.lineMappings ?? [] } as WorkspaceProject, state);
    }
    if (typeof data.sqlContent === 'string') {
      renderSql(dom.repoB, data.sqlContent);
    } else {
      renderRepo(dom.repoB, data.repoB ?? [], 'B');
    }
    renderRepoByMode(dom);
    if (data.diagram || data.diagramDelta) {
      state.currentDiagram = data.diagramDelta
        ? mergeDiagramPatch(state.currentDiagram, data.diagram ?? { nodes: [], edges: [] }, data.removedDiagramNodeIds ?? [])
        : (data.diagram ?? null);
      state.activeDiagramType = resolveCurrentDiagramType();
      if (hasDiagramContent(state.currentDiagram)) {
        diagramRenderer.render(state.currentDiagram);
      } else {
        diagramRenderer.clear();
      }
      dom.renderStatus.textContent = 'Server synced';
    }
    if (data.relationalDiagram) {
      state.currentRelationalDiagram = data.relationalDiagram;
      clearRelationalError();
      relationalDiagramRenderer.render(data.relationalDiagram);
      dom.renderStatus.textContent = 'Relational model drawn';
    }
  }

  async function insertBlankLineAfter(item: HTMLElement): Promise<number> {
    const currentLineNumber = normalizeLineNumber(item.dataset.lineNumber);
    if (currentLineNumber === null) {
      throw new Error('Invalid line number for insertion.');
    }
    const content = item.querySelector<HTMLInputElement>('.input-field')?.value?.trim() ?? '';

    const data = await createLine({
      workspaceId: state.activeProjectId as number,
      lineId: item.dataset.lineId,
      lineNumber: currentLineNumber,
      content,
      indent: Number(item.dataset.indent ?? 0),
    });
    applyServerState(data, { insertedLineNumber: currentLineNumber + 1 });
    await persistWorkspaceState();
    return currentLineNumber + 1;
  }

  async function persistCurrentDiagram(diagram: DiagramData): Promise<void> {
    if (!state.activeProjectId) {
      return;
    }

    try {
      await persistDiagramSnapshot(state.activeDiagramType, diagram);
    } catch {
      dom.renderStatus.textContent = 'Diagram save failed';
    }
  }

  async function persistDiagramSnapshot(diagramType: string, diagram: DiagramData): Promise<void> {
    if (!state.activeProjectId) {
      return;
    }

    await saveWorkspaceDiagram({
      workspaceId: state.activeProjectId,
      diagramType: diagramType === 'erd' ? 'ERD' : 'RELATIONAL',
      nodes: diagram.nodes,
      edges: diagram.edges,
    });
  }

  async function persistWorkspaceState(): Promise<void> {
    return;
  }

  function resolveCurrentDiagramType(): string {
    return 'erd';
  }

  function applyLineCommands(commands: LineCommand[]): void {
    commands.forEach((command) => {
      switch (command.type) {
        case 'insert_line':
          upsertLineFromCommand(command, true);
          break;
        case 'update_line':
          upsertLineFromCommand(command, false);
          break;
        case 'remove_line':
          if (command.lineId) {
            findLineElementByLineId(dom.editorRoot, command.lineId)?.remove();
          }
          break;
        case 'update_mapping': {
          if (!command.lineId) {
            break;
          }
          const item = findLineElementByLineId(dom.editorRoot, command.lineId);
          if (!item) {
            break;
          }
          if (command.elementId == null) {
            delete item.dataset.elementId;
          } else {
            item.dataset.elementId = String(command.elementId);
          }
          break;
        }
        default:
          break;
      }
    });
    normalizeEditorOrder();
  }

  function upsertLineFromCommand(command: LineCommand, preferInsert: boolean): void {
    if (!command.lineId || command.lineNumber == null) {
      return;
    }

    const existing = findLineElementByLineId(dom.editorRoot, command.lineId);
    if (existing) {
      updateLineNumberView(existing, command.lineNumber);
      updateLineIdentity(existing, {
        lineId: command.lineId,
        sortKey: command.sortKey ?? undefined,
        indent: command.indent ?? undefined,
      });
      const input = existing.querySelector<HTMLInputElement>('.input-field');
      if (input && command.content != null) {
        input.value = command.content;
      }
      if (command.indent != null) {
        existing.style.setProperty('--indent-size', `${command.indent * 34}px`);
      }
      return;
    }

    if (!preferInsert) {
      return;
    }

    appendLine({
      lineId: command.lineId,
      lineNumber: command.lineNumber,
      sortKey: command.sortKey ?? undefined,
      content: command.content ?? '',
      indent: command.indent ?? 0,
    });
  }

  function normalizeEditorOrder(): void {
    const items = [...dom.editorRoot.querySelectorAll<HTMLElement>('.line-item')]
      .sort((left, right) => {
        const leftSortKey = Number(left.dataset.sortKey ?? Number.MAX_SAFE_INTEGER);
        const rightSortKey = Number(right.dataset.sortKey ?? Number.MAX_SAFE_INTEGER);
        return leftSortKey - rightSortKey;
      });

    items.forEach((item, index) => {
      updateLineNumberView(item, index);
      dom.editorRoot.appendChild(item);
    });
    state.lineCounter = items.length - 1;
  }
}

function mergeDiagramPatch(
  current: DiagramData | null,
  patch: DiagramData,
  removedNodeIds: string[],
): DiagramData {
  const nextNodes = [...(current?.nodes ?? [])]
    .filter((node) => !removedNodeIds.includes(node.id));
  const nextEdges = [...(current?.edges ?? [])]
    .filter((edge) => !removedNodeIds.includes(edge.from) && !removedNodeIds.includes(edge.to));

  const patchNodeIds = new Set((patch.nodes ?? []).map((node) => node.id));
  const baseNodes = nextNodes.filter((node) => !patchNodeIds.has(node.id));
  const mergedNodes = [...baseNodes, ...(patch.nodes ?? []).map((node) => ({ ...node }))];

  const patchEdgeKeys = new Set((patch.edges ?? []).map(edgeKey));
  const baseEdges = nextEdges.filter((edge) => !patchEdgeKeys.has(edgeKey(edge)));
  const mergedEdges = [...baseEdges, ...(patch.edges ?? []).map((edge) => ({ ...edge }))];

  return {
    nodes: mergedNodes,
    edges: mergedEdges,
  };
}

function edgeKey(edge: { from: string; to: string; fromField?: string; toField?: string; label?: string; type?: string }): string {
  return [
    edge.from,
    edge.to,
    edge.fromField ?? '',
    edge.toField ?? '',
    edge.label ?? '',
    edge.type ?? '',
  ].join('|');
}

function hasDiagramContent(diagram: DiagramData | null): diagram is DiagramData {
  return Boolean(diagram && (diagram.nodes.length || diagram.edges.length));
}

async function downloadCanvasAsPng(canvas: HTMLCanvasElement, filename: string): Promise<void> {
  const blob = await canvasToBlob(canvas, 'image/png');
  triggerDownload(URL.createObjectURL(blob), filename);
}

async function downloadCanvasAsPdf(canvas: HTMLCanvasElement, filename: string): Promise<void> {
  const jpegBlob = await canvasToBlob(canvas, 'image/jpeg', 0.96);
  const jpegBytes = new Uint8Array(await jpegBlob.arrayBuffer());
  const pdfBytes = createPdfFromJpeg(jpegBytes, canvas.width, canvas.height);
  const blob = new Blob([pdfBytes], { type: 'application/pdf' });
  triggerDownload(URL.createObjectURL(blob), filename);
}

function canvasToBlob(canvas: HTMLCanvasElement, type: string, quality?: number): Promise<Blob> {
  return new Promise((resolve, reject) => {
    canvas.toBlob((blob) => {
      if (!blob) {
        reject(new Error('캔버스를 파일로 변환하지 못했습니다.'));
        return;
      }
      resolve(blob);
    }, type, quality);
  });
}

function triggerDownload(url: string, filename: string): void {
  const link = document.createElement('a');
  link.href = url;
  link.download = filename;
  document.body.appendChild(link);
  link.click();
  link.remove();
  window.setTimeout(() => URL.revokeObjectURL(url), 1000);
}

function createPdfFromJpeg(jpegBytes: Uint8Array, pixelWidth: number, pixelHeight: number): Uint8Array {
  const encoder = new TextEncoder();
  const pageWidth = Math.max(1, Math.round((pixelWidth / 96) * 72));
  const pageHeight = Math.max(1, Math.round((pixelHeight / 96) * 72));
  const contentStream = `q\n${pageWidth} 0 0 ${pageHeight} 0 0 cm\n/Im0 Do\nQ\n`;

  const parts: Uint8Array[] = [];
  const offsets: number[] = [0];
  let length = 0;

  const pushText = (text: string): void => {
    const bytes = encoder.encode(text);
    parts.push(bytes);
    length += bytes.length;
  };

  const pushBytes = (bytes: Uint8Array): void => {
    parts.push(bytes);
    length += bytes.length;
  };

  pushText('%PDF-1.4\n');

  offsets.push(length);
  pushText('1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n');

  offsets.push(length);
  pushText('2 0 obj\n<< /Type /Pages /Count 1 /Kids [3 0 R] >>\nendobj\n');

  offsets.push(length);
  pushText(`3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${pageWidth} ${pageHeight}] /Resources << /XObject << /Im0 5 0 R >> >> /Contents 4 0 R >>\nendobj\n`);

  offsets.push(length);
  pushText(`4 0 obj\n<< /Length ${contentStream.length} >>\nstream\n${contentStream}endstream\nendobj\n`);

  offsets.push(length);
  pushText(`5 0 obj\n<< /Type /XObject /Subtype /Image /Width ${pixelWidth} /Height ${pixelHeight} /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${jpegBytes.length} >>\nstream\n`);
  pushBytes(jpegBytes);
  pushText('\nendstream\nendobj\n');

  const xrefStart = length;
  pushText(`xref\n0 ${offsets.length}\n`);
  pushText('0000000000 65535 f \n');
  for (let index = 1; index < offsets.length; index += 1) {
    pushText(`${String(offsets[index]).padStart(10, '0')} 00000 n \n`);
  }
  pushText(`trailer\n<< /Size ${offsets.length} /Root 1 0 R >>\nstartxref\n${xrefStart}\n%%EOF`);

  return concatBytes(parts);
}

function concatBytes(parts: Uint8Array[]): Uint8Array {
  const totalLength = parts.reduce((sum, part) => sum + part.length, 0);
  const result = new Uint8Array(totalLength);
  let offset = 0;
  parts.forEach((part) => {
    result.set(part, offset);
    offset += part.length;
  });
  return result;
}

function slugify(value: string): string {
  return value
    .trim()
    .toLowerCase()
    .replace(/^workspace:\s*/i, '')
    .replace(/[^a-z0-9가-힣]+/g, '-')
    .replace(/^-+|-+$/g, '') || 'workspace';
}

function cloneDiagram(diagram: DiagramData): DiagramData {
  return {
    nodes: diagram.nodes.map((node) => ({ ...node })),
    edges: diagram.edges.map((edge) => ({ ...edge })),
  };
}

function autoLayoutErd(diagram: DiagramData): void {
  const nodes = diagram.nodes;
  const edges = diagram.edges;
  const nodeMap = new Map(nodes.map((node) => [node.id, node]));
  const attributeNodes = nodes.filter((node) => String(node.shape ?? '') === 'ELLIPSE');
  const coreNodes = nodes.filter((node) => String(node.shape ?? '') !== 'ELLIPSE');
  const coreNodeIds = new Set(coreNodes.map((node) => node.id));
  const coreEdges = edges.filter((edge) => coreNodeIds.has(edge.from) && coreNodeIds.has(edge.to));

  const layers = buildLayers(coreNodes.map((node) => node.id), coreEdges);
  const layerSpacingX = 230;
  const rowSpacingY = 170;
  const marginX = 50;
  const marginY = 50;

  layers.forEach((layer, layerIndex) => {
    layer.forEach((nodeId, rowIndex) => {
      const node = nodeMap.get(nodeId);
      if (!node) {
        return;
      }
      node.x = marginX + layerIndex * layerSpacingX;
      node.y = marginY + rowIndex * rowSpacingY;
    });
  });

  const attributesByOwner = new Map<string, DiagramNode[]>();
  attributeNodes.forEach((node) => {
    const ownerEdge = edges.find((edge) => edge.to === node.id);
    if (!ownerEdge) {
      return;
    }
    const list = attributesByOwner.get(ownerEdge.from) ?? [];
    list.push(node);
    attributesByOwner.set(ownerEdge.from, list);
  });

  attributesByOwner.forEach((attributes, ownerId) => {
    const owner = nodeMap.get(ownerId);
    if (!owner) {
      return;
    }

    attributes.forEach((attributeNode, index) => {
      attributeNode.x = Number(owner.x ?? 0) + (index % 2) * 150 - 20;
      attributeNode.y = Number(owner.y ?? 0) + 120 + Math.floor(index / 2) * 90;
    });
  });
}

function autoLayoutRelational(diagram: DiagramData): void {
  const nodes = diagram.nodes;
  const edges = diagram.edges;
  const layers = buildLayers(nodes.map((node) => node.id), edges);
  const marginX = 50;
  const marginY = 50;
  const layerSpacingX = 360;
  const rowSpacingY = 230;
  const nodeMap = new Map(nodes.map((node) => [node.id, node]));

  layers.forEach((layer, layerIndex) => {
    layer.forEach((nodeId, rowIndex) => {
      const node = nodeMap.get(nodeId);
      if (!node) {
        return;
      }
      node.x = marginX + layerIndex * layerSpacingX;
      node.y = marginY + rowIndex * rowSpacingY;
    });
  });
}

function buildLayers(nodeIds: string[], edges: Array<{ from: string; to: string }>): string[][] {
  if (nodeIds.length === 0) {
    return [];
  }

  const outgoing = new Map<string, string[]>();
  const indegree = new Map<string, number>();
  nodeIds.forEach((nodeId) => {
    outgoing.set(nodeId, []);
    indegree.set(nodeId, 0);
  });

  edges.forEach((edge) => {
    if (!outgoing.has(edge.from) || !indegree.has(edge.to)) {
      return;
    }
    outgoing.get(edge.from)?.push(edge.to);
    indegree.set(edge.to, (indegree.get(edge.to) ?? 0) + 1);
  });

  const queue = nodeIds.filter((nodeId) => (indegree.get(nodeId) ?? 0) === 0);
  const ordered: string[] = [];
  while (queue.length > 0) {
    const current = queue.shift()!;
    ordered.push(current);
    for (const next of outgoing.get(current) ?? []) {
      indegree.set(next, (indegree.get(next) ?? 0) - 1);
      if ((indegree.get(next) ?? 0) === 0) {
        queue.push(next);
      }
    }
  }

  const remaining = nodeIds.filter((nodeId) => !ordered.includes(nodeId));
  ordered.push(...remaining);

  const depth = new Map<string, number>();
  ordered.forEach((nodeId) => {
    const incoming = edges.filter((edge) => edge.to === nodeId).map((edge) => edge.from);
    const nextDepth = incoming.length === 0
      ? 0
      : Math.max(...incoming.map((from) => depth.get(from) ?? 0)) + 1;
    depth.set(nodeId, nextDepth);
  });

  const layers: string[][] = [];
  ordered.forEach((nodeId) => {
    const layerIndex = depth.get(nodeId) ?? 0;
    if (!layers[layerIndex]) {
      layers[layerIndex] = [];
    }
    layers[layerIndex].push(nodeId);
  });

  return layers.filter((layer) => Array.isArray(layer) && layer.length > 0);
}
