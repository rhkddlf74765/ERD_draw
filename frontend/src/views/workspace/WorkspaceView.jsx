import { useCallback, useState } from 'react';
import { useLineErdCommand } from './hooks/useLineErdCommand.js';
import { useDslEditor } from './hooks/useDslEditor.js';
import { useErdDiagram } from './hooks/useErdDiagram.js';
import { useRelationalDiagram } from './hooks/useRelationalDiagram.js';
import { useSqlGeneration } from './hooks/useSqlGeneration.js';
import { useWorkspaceSettings } from './hooks/useWorkspaceSettings.js';
import { useToast } from './hooks/useToast.js';
import { usePracticeTour } from './hooks/usePracticeTour.js';
import { TopBar } from './components/TopBar.jsx';
import { DslLine } from './components/DslLine.jsx';
import { ErdDiagramPanel } from './components/ErdDiagramPanel.jsx';
import { RelationalDiagramPanel } from './components/RelationalDiagramPanel.jsx';
import { SqlPanel } from './components/SqlPanel.jsx';
import { SettingsMenu } from './components/SettingsMenu.jsx';
import { WorkspaceModal } from './components/WorkspaceModal.jsx';
import { Toast } from './components/Toast.jsx';
import { PracticeGuide } from './components/PracticeGuide.jsx';

const PRACTICE_HOME_URL = '/workspace/select';

export function WorkspaceView({
  workspaceId,
  workspaceName = 'Workspace',
  sqlDialect = '',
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
  practice = false,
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

  const practiceTour = usePracticeTour({
    enabled: practice,
    workspaceId,
    initialLines,
    conditions: {
      relationalGenerated: relationalDiagram.hasGenerated,
      sqlGenerated: sqlGeneration.hasGenerated,
    },
  });
  const [practiceBusy, setPracticeBusy] = useState(false);

  // 줄 저장 결과를 실습에 알린다. 실습 중이 아니면 알림은 무시되고 저장 동작은 그대로다
  const { handleLineSubmit } = editor;
  const { notifyLineSaved, notifyLineFailed } = practiceTour;
  const submitLine = useCallback((line, text) => handleLineSubmit(line, text).then(
    (result) => {
      notifyLineSaved(text);
      return result;
    },
    (error) => {
      notifyLineFailed(error?.message);
      throw error;
    },
  ), [handleLineSubmit, notifyLineFailed, notifyLineSaved]);

  const insertPracticeLine = useCallback(async () => {
    const blankLine = findLastBlankLine(editor.lines);

    if (!blankLine) {
      showToast('There is no empty line to write into. Press Enter at the end of the last line first.', 'error');
      return;
    }

    setPracticeBusy(true);

    try {
      await submitLine(blankLine, practiceTour.view.step.line);
    } catch {
      // 오류 문구는 실습 안내와 알림으로 이미 보여 준다
    } finally {
      setPracticeBusy(false);
    }
  }, [editor.lines, practiceTour.view.step, showToast, submitLine]);

  // 실습을 끝냈거나 중간에 나가면 실습을 시작한 홈(작업 공간 선택 화면)으로 돌아간다
  const { close: closePractice } = practiceTour;
  const exitPractice = useCallback(() => {
    closePractice();
    window.location.assign(PRACTICE_HOME_URL);
  }, [closePractice]);

  const restartPractice = useCallback(async () => {
    const filledLines = editor.lines.filter((line) => String(line?.text ?? '').trim().length > 0);

    // 같은 줄을 다시 입력하면 이름 중복 오류가 나므로, 처음부터 하려면 이 작업 공간의 줄을 비운다
    if (filledLines.length > 0 && !window.confirm('Start over? This removes every line in this workspace.')) {
      return;
    }

    setPracticeBusy(true);

    // 아래 줄부터 지운다. 관계·복합 속성 줄을 지우면 그 아래 딸린 줄도 함께 지워지므로, 위에서부터 지우면 이미 없는 줄을 지우려다 실패한다
    for (const line of [...filledLines].reverse()) {
      try {
        await lineErdCommand.removeLine({ lineId: line.id });
      } catch {
        // 이미 함께 지워진 줄이면 실패해도 된다. 그 밖의 이유는 알림으로 보여 준다
      }
    }

    practiceTour.restart();
    setPracticeBusy(false);
  }, [editor.lines, lineErdCommand, practiceTour]);

  return (
    <div
      className={practiceTour.active ? 'workspace-legacy-shell practice-shell' : 'workspace-legacy-shell'}
      data-practice-target={resolvePracticeTarget(practiceTour)}
    >
      <TopBar
        workspaceName={workspaceName}
        sqlDialect={settings.sqlDialect}
        settingsOpen={settings.open}
        settingsMenu={(
          <SettingsMenu
            open={settings.open}
            sqlDialect={settings.sqlDialect}
            dialects={settings.dialects}
            loading={settings.loadingDialects}
            saving={settings.savingDialect}
            onDialectChange={settings.changeDialect}
            onClose={settings.close}
          />
        )}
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
                  onSubmit={submitLine}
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
          </div>

          <ErdDiagramPanel
            diagram={erdDiagram.erdData}
            valid={erdDiagram.isValid}
            onMoveNode={erdDiagram.moveNode}
            onMoveNodeCommit={erdDiagram.commitNodePosition}
            onViewportCommit={erdDiagram.commitViewport}
          />

          <section className="repo-section">
            <RelationalDiagramPanel
              diagram={relationalDiagram.diagram}
              loading={relationalDiagram.loading}
              onGenerate={relationalDiagram.generate}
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
      {practiceTour.active ? (
        <PracticeGuide
          view={practiceTour.view}
          feedback={practiceTour.state.feedback}
          finished={practiceTour.state.finished}
          busy={practiceBusy}
          onInsert={insertPracticeLine}
          onNext={practiceTour.next}
          onBack={practiceTour.back}
          onSkip={practiceTour.skip}
          onRestart={restartPractice}
          onExit={exitPractice}
        />
      ) : null}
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

/**
 * 실습 안내가 가리킬 화면 영역을 돌려준다. 실습 중이 아니거나 끝났으면 가리키지 않는다.
 */
function resolvePracticeTarget(practiceTour) {
  if (!practiceTour.active || practiceTour.state.finished) {
    return undefined;
  }

  return practiceTour.view.step?.target;
}

/**
 * 비어 있는 마지막 줄을 찾는다. 서버는 줄을 저장할 때마다 그 아래에 빈 줄을 만들어 두므로, 실습 줄은 여기에 쓴다.
 */
function findLastBlankLine(lines) {
  for (let index = lines.length - 1; index >= 0; index -= 1) {
    if (String(lines[index]?.text ?? '').trim().length === 0) {
      return lines[index];
    }
  }

  return null;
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
