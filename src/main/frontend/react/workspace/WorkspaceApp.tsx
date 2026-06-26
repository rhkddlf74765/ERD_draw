import { useEffect, useMemo, useRef, useState } from 'react';
import { toJpeg, toPng } from 'html-to-image';
import { createLine, deleteLine, drawRelationalModel, getSql, saveWorkspaceDiagram } from '../../services/api';
import { logout, requireSession } from '../../services/auth';
import { createProject, deleteProject, getProjects, setActiveProject, updateProject } from '../../stores/projectStore';
import type { DiagramCommandResponse, DiagramData, LineData, Session, WorkspaceProject } from '../../types';
import { DiagramFlow } from './DiagramFlow';
import { autoLayoutErd, autoLayoutRelational } from './diagramUtils';

type SectionState = {
  erd: boolean;
  relational: boolean;
  sql: boolean;
};

export function WorkspaceApp() {
  const [session, setSession] = useState<Session | null>(null);
  const [projects, setProjects] = useState<WorkspaceProject[]>([]);
  const [activeProject, setActiveProjectState] = useState<WorkspaceProject | null>(null);
  const [lines, setLines] = useState<LineData[]>([{ lineNumber: 0, content: '', indent: 0 }]);
  const [sqlContent, setSqlContent] = useState('');
  const [erdDiagram, setErdDiagram] = useState<DiagramData | null>(null);
  const [relationalDiagram, setRelationalDiagram] = useState<DiagramData | null>(null);
  const [relationalError, setRelationalError] = useState('');
  const [status, setStatus] = useState('대기 중');
  const [toast, setToast] = useState('');
  const [sections, setSections] = useState<SectionState>({ erd: true, relational: true, sql: true });
  const [projectModalOpen, setProjectModalOpen] = useState(false);
  const [settingsOpen, setSettingsOpen] = useState(false);
  const [accountOpen, setAccountOpen] = useState(false);
  const [newProjectName, setNewProjectName] = useState('');
  const [dialect, setDialect] = useState('MYSQL');
  const [exportMenu, setExportMenu] = useState<'erd' | 'relational' | null>(null);
  const erdRef = useRef<HTMLDivElement | null>(null);
  const relationalRef = useRef<HTMLDivElement | null>(null);
  const toastTimerRef = useRef<number | null>(null);

  useEffect(() => {
    void bootstrap();
    return () => {
      if (toastTimerRef.current !== null) {
        window.clearTimeout(toastTimerRef.current);
      }
    };
  }, []);

  const sortedProjects = useMemo(
    () => [...projects].sort((a, b) => String(b.updatedAt ?? '').localeCompare(String(a.updatedAt ?? ''))),
    [projects],
  );

  async function bootstrap(): Promise<void> {
    const currentSession = await requireSession();
    if (!currentSession) {
      return;
    }

    setSession(currentSession);
    const loadedProjects = await getProjects();
    if (loadedProjects.length === 0) {
      window.location.href = '/workspace/select';
      return;
    }

    setProjects(loadedProjects);
    const selected = loadedProjects.find((project) => project.selected) ?? loadedProjects[0];
    await applyProject(selected, true);
  }

  async function applyProject(project: WorkspaceProject, shouldSelect = false): Promise<void> {
    const nextProject = shouldSelect || !project.selected
      ? await setActiveProject(project.id)
      : project;
    setActiveProjectState(nextProject);
    setDialect(nextProject.sqlDialect);
    setLines(ensureEditableLines(nextProject.lines));
    setSqlContent(nextProject.sqlContent ?? '');
    setErdDiagram(nextProject.erdDiagram?.diagramData ?? null);
    setRelationalDiagram(nextProject.relationalDiagram?.diagramData ?? null);
    setRelationalError('');
    setStatus('Workspace loaded');

    const refreshed = await getProjects();
    setProjects(refreshed);
  }

  function showToast(message: string): void {
    setToast(message);
    if (toastTimerRef.current !== null) {
      window.clearTimeout(toastTimerRef.current);
    }
    toastTimerRef.current = window.setTimeout(() => {
      setToast('');
    }, 2200);
  }

  function updateLine(lineNumber: number, nextContent: string): void {
    setLines((current) => current.map((line) => (
      line.lineNumber === lineNumber ? { ...line, content: nextContent } : line
    )));
  }

  async function submitLine(line: LineData): Promise<void> {
    if (!activeProject) {
      return;
    }

    const trimmed = line.content.trim();
    if (!trimmed) {
      appendBlankLineAfter(line.lineNumber);
      return;
    }

    setStatus(`Line ${line.lineNumber} processing...`);
    try {
      const response = await createLine({
        workspaceId: activeProject.id,
        lineId: line.lineId,
        lineNumber: line.lineNumber,
        content: trimmed,
        indent: line.indent,
      });
      applyServerState(response);
      setStatus('Line applied');
    } catch (error) {
      const message = error instanceof Error ? error.message : 'Line request failed.';
      setStatus(message);
      showToast(message);
    }
  }

  async function removeLine(lineNumber: number): Promise<void> {
    if (!activeProject) {
      return;
    }

    const currentLine = lines.find((line) => line.lineNumber === lineNumber);
    if (!currentLine) {
      return;
    }

    const nonBlankCount = lines.filter((line) => line.content.trim()).length;
    if (nonBlankCount === 0 || (nonBlankCount === 1 && currentLine.content.trim())) {
      setLines([{ lineNumber: 0, content: '', indent: 0 }]);
      return;
    }

    try {
      const response = await deleteLine({ workspaceId: activeProject.id, lineId: currentLine.lineId, lineNumber });
      applyServerState(response);
      setStatus('Line deleted');
    } catch (error) {
      showToast(error instanceof Error ? error.message : 'Delete failed.');
    }
  }

  function appendBlankLineAfter(lineNumber: number): void {
    setLines((current) => {
      const sorted = [...current].sort((a, b) => a.lineNumber - b.lineNumber);
      const nextLineNumber = Math.max(...sorted.map((line) => line.lineNumber)) + 1;
      if (sorted.some((line) => line.lineNumber === lineNumber + 1 && !line.content.trim())) {
        return sorted;
      }
      return ensureEditableLines([...sorted, { lineNumber: nextLineNumber, content: '', indent: 0 }]);
    });
  }

  function applyServerState(data: DiagramCommandResponse): void {
    if (Array.isArray(data.lines)) {
      setLines(ensureEditableLines(data.lines));
    }
    if (typeof data.sqlContent === 'string') {
      setSqlContent(data.sqlContent);
    }
    if (data.diagram) {
      setErdDiagram(data.diagram);
    }
    if (data.relationalDiagram) {
      setRelationalDiagram(data.relationalDiagram);
      setRelationalError('');
    }
  }

  async function persistDiagram(diagramType: 'erd' | 'relational', diagram: DiagramData): Promise<void> {
    if (!activeProject) {
      return;
    }

    await saveWorkspaceDiagram({
      workspaceId: activeProject.id,
      diagramType: diagramType === 'erd' ? 'ERD' : 'RELATIONAL',
      nodes: diagram.nodes,
      edges: diagram.edges,
    });
  }

  async function handleDiagramChange(diagramType: 'erd' | 'relational', diagram: DiagramData): Promise<void> {
    if (diagramType === 'erd') {
      setErdDiagram(diagram);
    } else {
      setRelationalDiagram(diagram);
    }

    try {
      await persistDiagram(diagramType, diagram);
      setStatus(`${diagramType === 'erd' ? 'ER-Diagram' : 'Relational Model'} saved`);
    } catch {
      setStatus('Diagram save failed');
    }
  }

  async function handleDrawRelational(): Promise<void> {
    if (!activeProject) {
      return;
    }

    setStatus('Drawing relational model...');
    setRelationalError('');
    try {
      const response = await drawRelationalModel(activeProject.id);
      applyServerState(response);
      setStatus('Relational model drawn');
    } catch (error) {
      const message = error instanceof Error ? error.message : 'Relational draw failed';
      setRelationalError(message);
      setStatus(message);
      showToast(message);
    }
  }

  async function handleGetSql(): Promise<void> {
    if (!activeProject) {
      return;
    }

    setStatus('Generating SQL...');
    try {
      const response = await getSql(activeProject.id);
      applyServerState(response);
      setStatus('SQL generated');
    } catch (error) {
      const message = error instanceof Error ? error.message : 'SQL generation failed';
      setStatus(message);
      showToast(message);
    }
  }

  async function handleSaveSettings(): Promise<void> {
    if (!activeProject) {
      return;
    }

    const updated = await updateProject(activeProject.id, (project) => ({
      ...project,
      sqlDialect: dialect,
    }));

    if (!updated) {
      showToast('Settings save failed.');
      return;
    }

    setActiveProjectState(updated);
    setSettingsOpen(false);
    setProjects(await getProjects());
    showToast(`SQL dialect saved: ${updated.sqlDialect}`);
  }

  async function handleCreateProject(): Promise<void> {
    const created = await createProject(newProjectName.trim() || 'New Workspace');
    setNewProjectName('');
    await applyProject(created, true);
    setProjectModalOpen(false);
    showToast('Workspace created.');
  }

  async function handleDeleteProject(projectId: number): Promise<void> {
    const projectList = await getProjects();
    if (projectList.length <= 1) {
      showToast('At least one workspace is required.');
      return;
    }

    await deleteProject(projectId);
    const nextProjects = await getProjects();
    setProjects(nextProjects);
    if (activeProject?.id === projectId && nextProjects.length > 0) {
      await applyProject(nextProjects[0], true);
    }
    showToast('Workspace deleted.');
  }

  async function handleSort(target: 'erd' | 'relational'): Promise<void> {
    const current = target === 'erd' ? erdDiagram : relationalDiagram;
    if (!current) {
      showToast('정렬할 다이어그램이 없습니다.');
      return;
    }

    const next = target === 'erd' ? autoLayoutErd(current) : autoLayoutRelational(current);
    if (target === 'erd') {
      setErdDiagram(next);
    } else {
      setRelationalDiagram(next);
    }
    await persistDiagram(target, next);
    setStatus(`${target === 'erd' ? 'ER-Diagram' : 'Relational Model'} sorted`);
  }

  async function handleExport(target: 'erd' | 'relational', format: 'png' | 'pdf'): Promise<void> {
    const root = target === 'erd' ? erdRef.current : relationalRef.current;
    if (!root) {
      showToast('내보낼 다이어그램이 없습니다.');
      return;
    }

    setExportMenu(null);
    const filePrefix = slugify(activeProject?.name ?? 'workspace');

    try {
      if (format === 'png') {
        const dataUrl = await toPng(root, { cacheBust: true, pixelRatio: 2 });
        triggerDownload(dataUrl, `${filePrefix}-${target}.png`);
      } else {
        const jpegDataUrl = await toJpeg(root, { cacheBust: true, pixelRatio: 2, quality: 0.96 });
        const jpegBytes = await dataUrlToBytes(jpegDataUrl);
        const pdfBytes = createPdfFromJpeg(jpegBytes, root.clientWidth * 2, root.clientHeight * 2);
        const blob = new Blob([pdfBytes], { type: 'application/pdf' });
        triggerDownload(URL.createObjectURL(blob), `${filePrefix}-${target}.pdf`, true);
      }
      showToast(`${target === 'erd' ? 'ER-Diagram' : 'Relational Model'} ${format.toUpperCase()} downloaded.`);
    } catch (error) {
      showToast(error instanceof Error ? error.message : 'Export failed.');
    }
  }

  async function handleCopySql(): Promise<void> {
    if (!sqlContent.trim()) {
      showToast('복사할 SQL이 없습니다.');
      return;
    }
    await navigator.clipboard.writeText(sqlContent);
    showToast('SQL이 클립보드에 복사되었습니다.');
  }

  function renderLineItem(line: LineData) {
    return (
      <div className="line-item" key={line.lineNumber} data-line-number={line.lineNumber}>
        <div className="line-wrapper">
          <div className="line-number">{line.lineNumber}</div>
          <input
            type="text"
            className="input-field"
            value={line.content}
            placeholder="Enter DSL line..."
            onChange={(event) => updateLine(line.lineNumber, event.target.value)}
            onKeyDown={async (event) => {
              if (event.key !== 'Enter') {
                return;
              }
              event.preventDefault();
              await submitLine(line);
            }}
          />
          <button className="delete-line-btn" type="button" title="Delete" onClick={() => void removeLine(line.lineNumber)}>
            X
          </button>
        </div>
      </div>
    );
  }

  return (
    <div className="app-shell">
      <header className="topbar">
        <div className="topbar-left">
          <div className="brand-block">
            <div className="brand-title">ERD Editor</div>
            <div className="brand-subtitle">React + React Flow workspace</div>
          </div>
          <nav className="toolbar-menu" aria-label="workspace settings">
            <button className="toolbar-btn" type="button" onClick={() => setSettingsOpen((value) => !value)}>설정</button>
            <button className="toolbar-btn" type="button" onClick={() => setProjectModalOpen(true)}>워크스페이스</button>
          </nav>
        </div>

        <div className="topbar-right">
          <div className="toolbar-control user-pill">
            <span className="control-label">사용자</span>
            <button className="account-btn" type="button" onClick={() => setAccountOpen((value) => !value)}>
              <span>{session?.name ?? 'Guest'}</span>
              <span className="caret">▼</span>
            </button>
          </div>
          <button className="toolbar-btn primary" type="button" onClick={() => void handleDrawRelational()}>Draw</button>
          <button className="toolbar-btn accent" type="button" onClick={() => void handleGetSql()}>Get SQL</button>
        </div>
      </header>

      <main className="main-container">
        <section className="left-panel">
          <div className="panel-header">
            <div>
              <h1 className="panel-title">DSL Editor</h1>
              <p className="panel-description">한 줄씩 입력하고 Enter로 서버에 반영합니다.</p>
            </div>
            <div className="project-chip">Workspace: {activeProject?.name ?? '-'}</div>
          </div>
          <div className="editor-toolbar">
            <div className="editor-hint-box">
              <span className="hint-strong">TIP</span>
              <span>React Flow 기반으로 다이어그램을 직접 이동하고 크기를 조정할 수 있습니다.</span>
            </div>
          </div>
          <div className="editor-root">
            {lines.sort((a, b) => a.lineNumber - b.lineNumber).map(renderLineItem)}
          </div>
        </section>

        <section className="right-panel">
          <div className="panel-header viewer-header">
            <div>
              <h1 className="panel-title">Repository Viewer</h1>
              <p className="panel-description">ER, Relational, SQL 결과를 같은 화면에서 확인합니다.</p>
            </div>
            <div className="status-pill">{status}</div>
          </div>

          <section className="diagram-section card-surface">
            <div className="section-topline">
              <div className="section-title">ER-Diagram</div>
              <div className="section-actions">
                <button className="toolbar-btn section-action-btn" type="button" onClick={() => void handleSort('erd')}>정렬</button>
                <button className="toolbar-btn section-collapse-btn" type="button" onClick={() => setSections((prev) => ({ ...prev, erd: !prev.erd }))}>
                  {sections.erd ? '접기' : '펼치기'}
                </button>
                <button className="toolbar-btn section-export-btn" type="button" onClick={() => setExportMenu((current) => current === 'erd' ? null : 'erd')}>내보내기</button>
              </div>
            </div>
            {exportMenu === 'erd' ? (
              <div className="dropdown-menu export-dropdown export-dropdown-inline">
                <button className="dropdown-item" type="button" onClick={() => void handleExport('erd', 'png')}>PNG 다운로드</button>
                <button className="dropdown-item" type="button" onClick={() => void handleExport('erd', 'pdf')}>PDF 다운로드</button>
              </div>
            ) : null}
            {sections.erd ? (
              <div className="collapsible-content" ref={erdRef}>
                <DiagramFlow
                  title="ER-Diagram"
                  diagram={erdDiagram}
                  emptyMessage="ER 다이어그램이 아직 없습니다."
                  onDiagramChange={(diagram) => void handleDiagramChange('erd', diagram)}
                />
              </div>
            ) : null}
          </section>

          <section className="repo-section">
            <div className="repo-col repo-primary card-surface">
              <div className="section-topline">
                <div className="section-title">Relational Model</div>
                <div className="section-actions">
                  <button className="toolbar-btn section-action-btn" type="button" onClick={() => void handleSort('relational')}>정렬</button>
                  <button className="toolbar-btn section-collapse-btn" type="button" onClick={() => setSections((prev) => ({ ...prev, relational: !prev.relational }))}>
                    {sections.relational ? '접기' : '펼치기'}
                  </button>
                  <button className="toolbar-btn section-export-btn" type="button" onClick={() => setExportMenu((current) => current === 'relational' ? null : 'relational')}>내보내기</button>
                </div>
              </div>
              {exportMenu === 'relational' ? (
                <div className="dropdown-menu export-dropdown export-dropdown-inline">
                  <button className="dropdown-item" type="button" onClick={() => void handleExport('relational', 'png')}>PNG 다운로드</button>
                  <button className="dropdown-item" type="button" onClick={() => void handleExport('relational', 'pdf')}>PDF 다운로드</button>
                </div>
              ) : null}
              {sections.relational ? (
                <div className="collapsible-content" ref={relationalRef}>
                  {relationalError ? <div className="status-banner error">{relationalError}</div> : null}
                  <DiagramFlow
                    title="Relational Model"
                    diagram={relationalDiagram}
                    emptyMessage="Relational model diagram이 아직 없습니다."
                    onDiagramChange={(diagram) => void handleDiagramChange('relational', diagram)}
                  />
                </div>
              ) : null}
            </div>

            <div className="repo-col repo-secondary card-surface">
              <div className="section-topline">
                <div className="section-title">SQL</div>
                <div className="section-actions">
                  <button className="toolbar-btn section-collapse-btn" type="button" onClick={() => setSections((prev) => ({ ...prev, sql: !prev.sql }))}>
                    {sections.sql ? '접기' : '펼치기'}
                  </button>
                  <button className="toolbar-btn" type="button" onClick={() => void handleCopySql()}>복사</button>
                </div>
              </div>
              {sections.sql ? (
                <div className="collapsible-content">
                  <pre id="repo-b" className="repo-view repo-sql-view">{sqlContent || 'SQL 결과가 아직 없습니다.'}</pre>
                </div>
              ) : null}
            </div>
          </section>
        </section>
      </main>

      {accountOpen ? (
        <div className="dropdown-menu account-dropdown-inline">
          <div className="dropdown-header">계정</div>
          <button className="dropdown-item" type="button" onClick={() => { window.location.href = '/signup'; }}>회원가입 페이지</button>
          <button className="dropdown-item danger" type="button" onClick={() => void logout()}>로그아웃</button>
        </div>
      ) : null}

      {settingsOpen ? (
        <div className="dropdown-menu settings-dropdown settings-dropdown-inline">
          <div className="dropdown-header">SQL Settings</div>
          <label className="settings-field">
            <span>SQL Dialect</span>
            <select className="control-input" value={dialect} onChange={(event) => setDialect(event.target.value)}>
              <option value="MYSQL">MYSQL</option>
              <option value="POSTGRESQL">POSTGRESQL</option>
            </select>
          </label>
          <button className="toolbar-btn primary settings-save-btn" type="button" onClick={() => void handleSaveSettings()}>Save</button>
        </div>
      ) : null}

      {projectModalOpen ? (
        <div className="modal-backdrop" onClick={() => setProjectModalOpen(false)}>
          <section className="modal-panel project-modal" onClick={(event) => event.stopPropagation()}>
            <div className="modal-header">
              <div>
                <h2>워크스페이스 목록</h2>
                <p>사용자별로 여러 workspace를 만들고 선택할 수 있습니다.</p>
              </div>
              <button className="icon-btn" type="button" onClick={() => setProjectModalOpen(false)}>X</button>
            </div>
            <div className="project-create-box">
              <input
                type="text"
                className="control-input"
                placeholder="새 workspace 이름"
                value={newProjectName}
                onChange={(event) => setNewProjectName(event.target.value)}
                onKeyDown={(event) => {
                  if (event.key === 'Enter') {
                    void handleCreateProject();
                  }
                }}
              />
              <button className="toolbar-btn primary" type="button" onClick={() => void handleCreateProject()}>추가</button>
            </div>
            <div className="project-list">
              {sortedProjects.map((project) => (
                <div className={`project-row${project.id === activeProject?.id ? ' active' : ''}`} key={project.id}>
                  <div className="project-row-main">
                    <div className="project-row-title">{project.name}</div>
                    <div className="project-row-meta">Updated {formatDate(project.updatedAt)}</div>
                  </div>
                  <div className="project-row-actions">
                    <button className="toolbar-btn" type="button" onClick={() => void applyProject(project, true)}>Open</button>
                    <button className="toolbar-btn" type="button" onClick={() => void handleDeleteProject(project.id)}>Delete</button>
                  </div>
                </div>
              ))}
            </div>
          </section>
        </div>
      ) : null}

      {toast ? <div className="toast">{toast}</div> : null}
    </div>
  );
}

function ensureEditableLines(lines: LineData[]): LineData[] {
  const normalized = [...lines].sort((a, b) => a.lineNumber - b.lineNumber);
  if (normalized.length === 0) {
    return [{ lineNumber: 0, content: '', indent: 0 }];
  }

  const hasBlankTail = normalized[normalized.length - 1]?.content.trim() === '';
  if (hasBlankTail) {
    return normalized;
  }

  return [...normalized, {
    lineNumber: normalized[normalized.length - 1].lineNumber + 1,
    content: '',
    indent: 0,
  }];
}

function formatDate(value?: string): string {
  if (!value) {
    return '-';
  }

  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return value;
  }

  return new Intl.DateTimeFormat('ko-KR', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  }).format(date);
}

function slugify(value: string): string {
  return value
    .trim()
    .toLowerCase()
    .replace(/[^a-z0-9가-힣]+/g, '-')
    .replace(/^-+|-+$/g, '') || 'workspace';
}

function triggerDownload(url: string, filename: string, revoke = false): void {
  const link = document.createElement('a');
  link.href = url;
  link.download = filename;
  document.body.appendChild(link);
  link.click();
  link.remove();
  if (revoke) {
    window.setTimeout(() => URL.revokeObjectURL(url), 1000);
  }
}

async function dataUrlToBytes(dataUrl: string): Promise<Uint8Array> {
  const response = await fetch(dataUrl);
  const buffer = await response.arrayBuffer();
  return new Uint8Array(buffer);
}

function createPdfFromJpeg(jpegBytes: Uint8Array, pixelWidth: number, pixelHeight: number): Uint8Array {
  const encoder = new TextEncoder();
  const pageWidth = Math.max(1, Math.round((pixelWidth / 96) * 72));
  const pageHeight = Math.max(1, Math.round((pixelHeight / 96) * 72));
  const contentStream = `q\n${pageWidth} 0 0 ${pageHeight} 0 0 cm\n/Im0 Do\nQ\n`;
  const parts: Uint8Array[] = [];
  const offsets: number[] = [0];
  let length = 0;

  const pushText = (text: string) => {
    const bytes = encoder.encode(text);
    parts.push(bytes);
    length += bytes.length;
  };

  const pushBytes = (bytes: Uint8Array) => {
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
