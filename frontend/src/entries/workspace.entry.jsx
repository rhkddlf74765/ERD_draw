import React from 'react';
import { createRoot } from 'react-dom/client';
import { logout, requireSession } from '../services/authApi.js';
import {
  createWorkspace,
  deleteWorkspace,
  fetchWorkspaceEditorState,
  fetchWorkspaces,
  updateWorkspace,
} from '../services/workspaceApi.js';
import { deleteLine } from '../services/lineApi.js';
import {
  PRACTICE_FAILED_URL,
  isPracticeStartRequested,
  isPracticeWorkspace,
  prepareEditorPractice,
} from '../domains/practice/startPractice.js';
import {
  WORKSPACE_SELECT_URL,
  isWorkspaceUnavailable,
  listenWorkspaceAddress,
  readWorkspaceId,
  showWorkspaceInAddress,
} from '../domains/workspace/workspaceAddress.js';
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
  // 마지막으로 요청한 작업 공간. 앞서 보낸 요청의 응답이 늦게 와서 나중에 고른 작업 공간을 덮어쓰지 않게 한다
  const latestRequestRef = React.useRef(0);

  const handleError = React.useCallback((error) => {
    reportError(error);
  }, []);

  const refreshWorkspaceList = React.useCallback(async () => {
    const nextWorkspaces = await fetchWorkspaces();
    setWorkspaces(nextWorkspaces);
    return nextWorkspaces;
  }, []);

  /**
   * 작업 공간을 불러와 편집기에 띄우고, 주소에 반영한다.
   * 주소에 있는 작업 공간을 다시 여는 경우(뒤로·앞으로 가기)에는 주소를 건드리지 않는다.
   * 열 수 없는 작업 공간이면(없거나 다른 사람의 작업 공간, 다른 탭에서 지움) 선택 화면으로 보낸다.
   *
   * @param {string|number} workspaceId 열 작업 공간 id
   * @param {{address?: 'push'|'replace'|'keep'}} [options] 주소 처리. push: 기록을 쌓음, replace: 바꿔치기, keep: 그대로 둠
   */
  const openWorkspace = React.useCallback(async (workspaceId, { address = 'push' } = {}) => {
    const request = latestRequestRef.current + 1;
    latestRequestRef.current = request;
    setBusy(true);

    try {
      const editorState = await fetchWorkspaceEditorState(workspaceId);
      if (request !== latestRequestRef.current) {
        return;
      }
      if (address !== 'keep') {
        const practice = isPracticeWorkspace(practiceWorkspaceId, workspaceId);
        showWorkspaceInAddress(window.history, workspaceId, { practice, replace: address === 'replace' });
      }
      setActiveWorkspace(editorState);
      setWorkspaceModalOpen(false);
      await refreshWorkspaceList();
    } catch (error) {
      if (isWorkspaceUnavailable(error)) {
        window.location.replace(WORKSPACE_SELECT_URL);
        return;
      }
      handleError(error);
    } finally {
      if (request === latestRequestRef.current) {
        setBusy(false);
      }
    }
  }, [handleError, practiceWorkspaceId, refreshWorkspaceList]);

  // 뒤로·앞으로 가기로 주소가 바뀌면 주소의 작업 공간을 다시 연다. 열 수 있는 id가 없는 주소면 선택 화면으로 보낸다
  React.useEffect(() => listenWorkspaceAddress(window, window.location, (workspaceId) => {
    if (workspaceId == null) {
      window.location.replace(WORKSPACE_SELECT_URL);
      return;
    }
    setWorkspaceModalOpen(false);
    openWorkspace(workspaceId, { address: 'keep' });
  }), [openWorkspace]);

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
        window.location.replace(WORKSPACE_SELECT_URL);
        return;
      }

      // 지운 작업 공간의 주소를 다음 작업 공간 주소로 바꿔치기한다. 뒤로 가기가 지운 작업 공간을 가리키지 않게 하기 위해서다
      await openWorkspace(nextWorkspace.id, { address: 'replace' });
    } catch (error) {
      handleError(error);
    } finally {
      setBusy(false);
    }
  }, [activeWorkspace?.id, handleError, openWorkspace, refreshWorkspaceList]);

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
  const api = { fetchWorkspaces, createWorkspace, fetchWorkspaceEditorState, deleteLine };
  if (await prepareEditorPractice(api, window.history)) {
    return true;
  }
  window.location.replace(PRACTICE_FAILED_URL);
  return false;
}

/**
 * 주소의 작업 공간 id로 편집기의 첫 상태를 불러온다.
 * 어느 작업 공간을 열지는 서버에 저장하지 않고 주소로 정한다. 그래서 탭마다 다른 작업 공간을 열 수 있고, 새로 고쳐도 같은 작업 공간이 열린다.
 * id가 없거나 열 수 없는 작업 공간이면 선택 화면으로 보낸다.
 *
 * @returns {Promise<{workspaces: Array, activeWorkspace: object}|null>} 첫 상태. 다른 화면으로 보냈으면 null
 * @throws {Error} 작업 공간을 열 수 없다는 뜻이 아닌 오류(서버 오류, 연결 끊김)
 */
async function loadInitialWorkspaceState() {
  const workspaceId = readWorkspaceId(window.location.search);

  if (workspaceId == null) {
    window.location.replace(WORKSPACE_SELECT_URL);
    return null;
  }

  try {
    const [workspaces, activeWorkspace] = await Promise.all([
      fetchWorkspaces(),
      fetchWorkspaceEditorState(workspaceId),
    ]);
    return { workspaces, activeWorkspace };
  } catch (error) {
    if (isWorkspaceUnavailable(error)) {
      window.location.replace(WORKSPACE_SELECT_URL);
      return null;
    }
    throw error;
  }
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

function reportError(error) {
  console.error(error);
}
