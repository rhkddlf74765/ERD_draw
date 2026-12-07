import React from 'react';
import { createRoot } from 'react-dom/client';
import { logout, requireSession } from '../services/authApi.js';
import {
  createWorkspace,
  deleteWorkspace,
  fetchWorkspaceEditorState,
  fetchWorkspaces,
  selectWorkspace,
  updateWorkspace,
} from '../services/workspaceApi.js';
import { deleteLine } from '../services/lineApi.js';
import {
  PRACTICE_FAILED_URL,
  isPracticeStartRequested,
  isPracticeWorkspace,
  prepareEditorPractice,
} from '../domains/practice/startPractice.js';
import { WorkspaceView } from '../views/workspace/WorkspaceView.jsx';

const rootElement = document.getElementById('workspace-root');

if (!rootElement) {
  throw new Error('workspace-root element is required');
}

// 세션이 없으면 로그인으로 이동 중이거나 장애 안내를 띄운 상태이므로 편집기를 그리지 않는다
const session = await requireSession();
const ready = session && await preparePracticeIfRequested();
if (ready) {
  const initialState = await loadInitialWorkspaceState();

  createRoot(rootElement).render(
    <React.StrictMode>
      <WorkspaceEditorApp initialState={initialState} />
    </React.StrictMode>,
  );
}

function WorkspaceEditorApp({
  initialState,
}) {
  const [workspaces, setWorkspaces] = React.useState(initialState?.workspaces ?? []);
  const [activeWorkspace, setActiveWorkspace] = React.useState(initialState?.activeWorkspace ?? null);
  const [workspaceModalOpen, setWorkspaceModalOpen] = React.useState(false);
  const [busy, setBusy] = React.useState(false);
  // 실습 주소로 열었을 때의 작업 공간만 실습 작업 공간이다. 다른 작업 공간으로 옮겨도 이 값은 바뀌지 않아, 돌아오면 이어서 한다
  const [practiceWorkspaceId] = React.useState(() => (
    isPracticeRequested() ? initialState?.activeWorkspace?.id ?? null : null
  ));
  const activeWorkspaceId = activeWorkspace?.id;

  // 실습 작업 공간을 떠나면 주소의 practice 표시를 지운다. 서버의 선택 작업 공간이 바뀌었으므로, 남겨 두면 새로 고칠 때 옮긴 작업 공간에서 실습이 뜬다
  React.useEffect(() => {
    if (practiceWorkspaceId != null && !isPracticeWorkspace(practiceWorkspaceId, activeWorkspaceId)) {
      removePracticeQuery();
    }
  }, [activeWorkspaceId, practiceWorkspaceId]);

  const handleError = React.useCallback((error) => {
    reportError(error);
  }, []);

  const refreshWorkspaceList = React.useCallback(async () => {
    const nextWorkspaces = await fetchWorkspaces();
    setWorkspaces(nextWorkspaces);
    return nextWorkspaces;
  }, []);

  const openWorkspace = React.useCallback(async (workspaceId) => {
    setBusy(true);

    try {
      await selectWorkspace(workspaceId);
      const editorState = await fetchWorkspaceEditorState(workspaceId);
      setActiveWorkspace(editorState);
      setWorkspaceModalOpen(false);
      await refreshWorkspaceList();
    } catch (error) {
      handleError(error);
    } finally {
      setBusy(false);
    }
  }, [handleError, refreshWorkspaceList]);

  const handleCreateWorkspace = React.useCallback(async (name) => {
    setBusy(true);

    try {
      const created = await createWorkspace({ name });
      await openWorkspace(created.id);
    } catch (error) {
      handleError(error);
    } finally {
      setBusy(false);
    }
  }, [handleError, openWorkspace]);

  const handleRenameWorkspace = React.useCallback(async (workspaceId, name) => {
    setBusy(true);

    try {
      const updated = await updateWorkspace(workspaceId, { name });
      setWorkspaces((current) => replaceWorkspaceSummary(current, updated));
      setActiveWorkspace((current) => (
        String(current?.id) === String(workspaceId)
          ? { ...current, name: updated.name, sqlDialect: updated.sqlDialect }
          : current
      ));
    } catch (error) {
      handleError(error);
    } finally {
      setBusy(false);
    }
  }, [handleError]);

  const handleDeleteWorkspace = React.useCallback(async (workspaceId) => {
    const confirmed = window.confirm('Delete this workspace?');

    if (!confirmed) {
      return;
    }

    setBusy(true);

    try {
      await deleteWorkspace(workspaceId);
      const nextWorkspaces = await refreshWorkspaceList();

      if (String(activeWorkspace?.id) !== String(workspaceId)) {
        return;
      }

      const nextWorkspace = nextWorkspaces[0];

      if (!nextWorkspace) {
        window.location.href = '/workspace/select';
        return;
      }

      await selectWorkspace(nextWorkspace.id);
      const editorState = await fetchWorkspaceEditorState(nextWorkspace.id);
      setActiveWorkspace(editorState);
    } catch (error) {
      handleError(error);
    } finally {
      setBusy(false);
    }
  }, [activeWorkspace?.id, handleError, refreshWorkspaceList]);

  if (!activeWorkspace) {
    return null;
  }

  return (
    <WorkspaceView
      key={activeWorkspace.id}
      workspaceId={activeWorkspace.id}
      workspaceName={activeWorkspace.name}
      sqlDialect={activeWorkspace.sqlDialect}
      initialLines={activeWorkspace.lines ?? []}
      initialErdData={activeWorkspace.erdDiagram?.diagramData}
      workspaces={workspaces}
      workspaceModalOpen={workspaceModalOpen}
      workspaceBusy={busy}
      onOpenWorkspaces={() => setWorkspaceModalOpen(true)}
      onCloseWorkspaces={() => setWorkspaceModalOpen(false)}
      onCreateWorkspace={handleCreateWorkspace}
      onSelectWorkspace={openWorkspace}
      onRenameWorkspace={handleRenameWorkspace}
      onDeleteWorkspace={handleDeleteWorkspace}
      onLogout={logout}
      onError={handleError}
      practice={isPracticeWorkspace(practiceWorkspaceId, activeWorkspace.id)}
    />
  );
}

/**
 * 실습 버튼(/index?practice=start)으로 왔으면 실습 작업 공간을 준비한다.
 * 작업 공간 선택 화면을 거치지 않고 편집기에서 바로 실습을 열기 위해서다.
 * 준비에 실패하면 작업 공간 선택 화면으로 보내 안내를 보여 준다.
 *
 * @returns {Promise<boolean>} 편집기를 그려도 되면 true, 다른 화면으로 보냈으면 false
 */
async function preparePracticeIfRequested() {
  if (!isPracticeStartRequested(window.location.search)) {
    return true;
  }
  const api = { fetchWorkspaces, createWorkspace, selectWorkspace, fetchWorkspaceEditorState, deleteLine };
  if (await prepareEditorPractice(api, window.history)) {
    return true;
  }
  window.location.replace(PRACTICE_FAILED_URL);
  return false;
}

async function loadInitialWorkspaceState() {
  const workspaces = await fetchWorkspaces();

  if (workspaces.length === 0) {
    window.location.href = '/workspace/select';
    return null;
  }

  const selected = workspaces.find((workspace) => workspace.selected) ?? workspaces[0];
  await selectWorkspace(selected.id);
  const activeWorkspace = await fetchWorkspaceEditorState(selected.id);

  return {
    workspaces,
    activeWorkspace,
  };
}

function replaceWorkspaceSummary(workspaces, updatedWorkspace) {
  return workspaces.map((workspace) => (
    String(workspace.id) === String(updatedWorkspace.id)
      ? { ...workspace, ...updatedWorkspace }
      : workspace
  ));
}

/**
 * 주소에 practice=1이 있으면 단계별 실습 안내를 띄운다. 실습 시작 버튼이 이 주소로 보낸다.
 */
function isPracticeRequested() {
  return new URLSearchParams(window.location.search).get('practice') === '1';
}

/**
 * 주소에서 practice 표시를 지운다. 방문 기록은 늘리지 않는다.
 */
function removePracticeQuery() {
  const url = new URL(window.location.href);

  if (!url.searchParams.has('practice')) {
    return;
  }

  url.searchParams.delete('practice');
  window.history.replaceState(null, '', `${url.pathname}${url.search}${url.hash}`);
}

function reportError(error) {
  console.error(error);
}
