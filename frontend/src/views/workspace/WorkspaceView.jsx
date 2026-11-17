import { useCallback } from 'react';
import { useLineErdCommand } from './hooks/useLineErdCommand.js';
import { useDslEditor } from './hooks/useDslEditor.js';
import { useErdDiagram } from './hooks/useErdDiagram.js';
import { useRelationalDiagram } from './hooks/useRelationalDiagram.js';
import { useSqlGeneration } from './hooks/useSqlGeneration.js';
import { useWorkspaceSettings } from './hooks/useWorkspaceSettings.js';
import { useToast } from './hooks/useToast.js';
import { TopBar } from './components/TopBar.jsx';
import { DslLine } from './components/DslLine.jsx';
import { ErdDiagramPanel } from './components/ErdDiagramPanel.jsx';
import { RelationalDiagramPanel } from './components/RelationalDiagramPanel.jsx';
import { SqlPanel } from './components/SqlPanel.jsx';
import { SettingsMenu } from './components/SettingsMenu.jsx';
import { WorkspaceModal } from './components/WorkspaceModal.jsx';
import { Toast } from './components/Toast.jsx';

export function WorkspaceView({
  workspaceId,
  workspaceName = 'Workspace',
  sqlDialect = 'MYSQL',
  initialLines = [],
  initialErdData,
  workspaces = [],
  workspaceModalOpen = false,
  workspaceBusy = false,
  onOpenWorkspaces,
  onCloseWorkspaces,
  onCreateWorkspace,
  onSelectWorkspace,
  onRenameWorkspace,
  onDeleteWorkspace,
  onLogout,
  onError,
} = {}) {
  const toast = useToast();
  const { showToast } = toast;
  const handleError = useCallback((error) => {
    showToast(error?.message ?? 'Something went wrong while processing the request.', 'error');
    onError?.(error);
  }, [onError, showToast]);

  const settings = useWorkspaceSettings({
    workspaceId,
    initialDialect: sqlDialect,
    onError: handleError,
  });

  const lineErdCommand = useLineErdCommand({
    workspaceId,
    initialLines,
    initialErdData,
    onError: handleError,
  });

  const editor = useDslEditor({
    lines: lineErdCommand.lines,
    lineNumbers: lineErdCommand.lineNumbers,
    submitLine: lineErdCommand.submitLine,
    removeLine: lineErdCommand.removeLine,
  });

  const erdDiagram = useErdDiagram({
    workspaceId,
    erdData: lineErdCommand.erdData,
    onDiagramChange: lineErdCommand.replaceErdData,
    onError: handleError,
  });

  const relationalDiagram = useRelationalDiagram({
    workspaceId,
    onError: handleError,
  });

  const sqlGeneration = useSqlGeneration({
    workspaceId,
    onError: handleError,
  });

  return (
    <div className="workspace-legacy-shell">
      <TopBar
        workspaceName={workspaceName}
        sqlDialect={settings.sqlDialect}
        onToggleSettings={settings.toggle}
        onOpenWorkspaces={onOpenWorkspaces}
        onLogout={onLogout}
      />

      <main className="main-container">
        <section className="left-panel">
          <div className="panel-header">
            <div>
              <h1 className="panel-title">DSL Editor</h1>
              <p className="panel-description">Enter ERD DSL one line at a time and press Enter to apply it.</p>
            </div>
            <div className="project-chip">Workspace: {workspaceName}</div>
          </div>

          <div className="editor-toolbar">
            <div className="editor-hint-box">
              <span className="hint-strong">TIP</span>
              <span>Press Enter to apply the current line and continue editing.</span>
            </div>
          </div>

          <div className="editor-root">
            {editor.lines.length > 0 ? (
              editor.lines.map((line) => (
                <DslLine
                  key={line.id}
                  line={line}
                  lineNumber={editor.getLineNumber(line.id)}
                  pending={lineErdCommand.pendingLineIds.has(line.id)}
                  focusSequence={editor.getFocusSequence(line.id)}
                  onSubmit={editor.handleLineSubmit}
                  onDelete={editor.handleLineDelete}
                />
              ))
            ) : (
              <EmptyLineState />
            )}
          </div>
        </section>

        <section className="right-panel">
          <div className="panel-header viewer-header">
            <div>
              <h1 className="panel-title">Repository Viewer</h1>
              <p className="panel-description">Review ER, relational, and SQL results in one workspace.</p>
            </div>
            <div className="status-pill">Idle</div>
          </div>

          <ErdDiagramPanel
            diagram={erdDiagram.erdData}
            valid={erdDiagram.isValid}
            saving={erdDiagram.saving}
            onArrange={erdDiagram.arrange}
            onPersist={erdDiagram.persist}
            onMoveNode={erdDiagram.moveNode}
            onMoveNodeCommit={erdDiagram.commitNodePosition}
            onViewportCommit={erdDiagram.commitViewport}
          />

          <section className="repo-section">
            <RelationalDiagramPanel
              diagram={relationalDiagram.diagram}
              valid={relationalDiagram.isValid}
              loading={relationalDiagram.loading}
              saving={relationalDiagram.saving}
              hasGenerated={relationalDiagram.hasGenerated}
              onGenerate={relationalDiagram.generate}
              onArrange={relationalDiagram.arrange}
              onPersist={relationalDiagram.persist}
              onMoveNode={relationalDiagram.moveNode}
              onNodeMoveCommit={relationalDiagram.commitNodePosition}
              onViewportCommit={relationalDiagram.commitViewport}
            />
            <SqlPanel
              document={sqlGeneration.document}
              loading={sqlGeneration.loading}
              hasGenerated={sqlGeneration.hasGenerated}
              onGenerate={sqlGeneration.generate}
              onCopy={handleCopySql(sqlGeneration.copy, toast.showToast)}
            />
          </section>
        </section>
      </main>

      <SettingsMenu
        open={settings.open}
        sqlDialect={settings.sqlDialect}
        dialects={settings.dialects}
        loading={settings.loadingDialects}
        saving={settings.savingDialect}
        onDialectChange={settings.changeDialect}
        onClose={settings.close}
      />
      <WorkspaceModal
        open={workspaceModalOpen}
        workspaces={workspaces}
        activeWorkspaceId={workspaceId}
        busy={workspaceBusy}
        onClose={onCloseWorkspaces}
        onCreate={onCreateWorkspace}
        onSelect={onSelectWorkspace}
        onRename={onRenameWorkspace}
        onDelete={onDeleteWorkspace}
      />
      <Toast toast={toast.toast} onClose={toast.clearToast} />
    </div>
  );
}

function handleCopySql(copy, showToast) {
  return async () => {
    const copied = await copy();
    showToast(copied ? 'SQL copied.' : 'There is no SQL to copy.', copied ? 'success' : 'error');
  };
}

function EmptyLineState() {
  return (
    <div className="line-item">
      <div className="line-wrapper">
        <div className="line-number">1</div>
        <input
          className="input-field"
          value=""
          disabled
          readOnly
          aria-label="empty workspace line placeholder"
        />
        <button className="delete-line-btn" type="button" disabled aria-label="delete line">X</button>
      </div>
      <div className="response-msg status-error">
        Line data could not be loaded. Reopen the workspace and try again.
      </div>
    </div>
  );
}
