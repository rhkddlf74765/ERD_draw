import { logout, requireSession } from '../services/authApi.js';
import {
  createWorkspace,
  fetchWorkspaceEditorState,
  fetchWorkspaces,
  selectWorkspace,
} from '../services/workspaceApi.js';
import { deleteLine } from '../services/lineApi.js';
import { PRACTICE_EDITOR_URL, startPractice } from '../domains/practice/startPractice.js';

const listRoot = document.getElementById('workspace-select-list');
const emptyState = document.getElementById('workspace-empty-state');
const message = document.getElementById('workspace-select-message');
const nameInput = document.getElementById('workspace-name-input');
const createButton = document.getElementById('workspace-create-btn');
const logoutButton = document.getElementById('workspace-select-logout-btn');
const practiceButton = document.getElementById('practice-start-btn');

// 화면 HTML은 공개이므로, 세션이 없으면 로그인으로 이동하는 동안 데이터를 요청하지 않는다
const session = await requireSession();
if (session && isPracticeStartRequested()) {
  // 첫 화면의 실습 버튼(또는 그 버튼을 거친 로그인)으로 왔다. 목록을 그리지 않고 바로 실습을 연다.
  // 이 화면을 방문 기록에서 바꿔치기해, 편집기에서 뒤로가기를 눌러도 실습이 다시 시작되지 않게 한다
  await launchPractice({ replaceHistory: true });
} else if (session) {
  await renderWorkspaces();
}

createButton?.addEventListener('click', async () => {
  const name = (nameInput?.value ?? '').trim() || 'New Workspace';
  setMessage('Creating workspace.', false);

  try {
    await createWorkspace({ name });
    clearNameInput();
    await renderWorkspaces();
    setMessage('Workspace created. Select it from the list to continue.', false);
  } catch (error) {
    setMessage(error.message || 'Failed to create workspace.', true);
  }
});

nameInput?.addEventListener('keydown', (event) => {
  if (event.key !== 'Enter') {
    return;
  }

  event.preventDefault();
  createButton?.click();
});

logoutButton?.addEventListener('click', () => logout());

practiceButton?.addEventListener('click', () => launchPractice({ replaceHistory: false }));

/**
 * 빈 실습 작업 공간을 준비하고 편집기의 실습 화면으로 이동한다. 실패하면 이 화면에 오류를 보여 주고 목록을 그린다.
 *
 * @param {{replaceHistory: boolean}} options replaceHistory가 true면 이 화면을 방문 기록에 남기지 않는다
 */
async function launchPractice({ replaceHistory }) {
  if (practiceButton) {
    practiceButton.disabled = true;
  }
  setMessage('Preparing an empty practice workspace.', false);

  try {
    await startPractice({ fetchWorkspaces, createWorkspace, selectWorkspace, fetchWorkspaceEditorState, deleteLine });
  } catch (error) {
    setMessage(error.message || 'Failed to open the practice workspace.', true);
    if (practiceButton) {
      practiceButton.disabled = false;
    }
    await renderWorkspaces();
    return;
  }

  if (replaceHistory) {
    window.location.replace(PRACTICE_EDITOR_URL);
    return;
  }
  window.location.href = PRACTICE_EDITOR_URL;
}

/** 주소에 ?start=practice가 있으면 true */
function isPracticeStartRequested() {
  return new URLSearchParams(window.location.search).get('start') === 'practice';
}

async function renderWorkspaces() {
  try {
    const workspaces = await fetchWorkspaces();
    replaceWorkspaceList(workspaces);
  } catch (error) {
    setMessage(error.message || 'Failed to load workspaces.', true);
  }
}

function replaceWorkspaceList(workspaces) {
  if (!listRoot || !emptyState) {
    return;
  }

  listRoot.replaceChildren();

  if (!Array.isArray(workspaces) || workspaces.length === 0) {
    emptyState.classList.remove('hidden');
    return;
  }

  emptyState.classList.add('hidden');

  for (let index = 0; index < workspaces.length; index += 1) {
    listRoot.appendChild(createWorkspaceCard(workspaces[index]));
  }
}

function createWorkspaceCard(workspace) {
  const button = document.createElement('button');
  button.type = 'button';
  button.className = 'workspace-select-item';

  const main = document.createElement('div');
  main.className = 'workspace-select-item-main';

  const name = document.createElement('div');
  name.className = 'workspace-select-item-name';
  name.textContent = workspace.name ?? 'Untitled Workspace';

  const meta = document.createElement('div');
  meta.className = 'workspace-select-item-meta';
  appendSelectedBadge(meta, workspace);
  appendUpdatedAt(meta, workspace);

  const action = document.createElement('div');
  action.className = 'workspace-select-item-action';
  action.textContent = 'Open';

  main.append(name, meta);
  button.append(main, action);
  button.addEventListener('click', () => openWorkspace(workspace.id));

  return button;
}

async function openWorkspace(workspaceId) {
  setMessage('Opening workspace.', false);

  try {
    await selectWorkspace(workspaceId);
    window.location.href = '/index';
  } catch (error) {
    setMessage(error.message || 'Failed to select workspace.', true);
  }
}

function appendSelectedBadge(root, workspace) {
  if (!workspace.selected) {
    return;
  }

  const badge = document.createElement('span');
  badge.className = 'workspace-selected-badge';
  badge.textContent = 'Selected';
  root.appendChild(badge);
}

function appendUpdatedAt(root, workspace) {
  const updatedAt = document.createElement('span');
  updatedAt.textContent = `Updated: ${formatDate(workspace.updatedAt)}`;
  root.appendChild(updatedAt);
}

function clearNameInput() {
  if (nameInput) {
    nameInput.value = '';
  }
}

function setMessage(text, isError) {
  if (!message) {
    return;
  }

  if (!text) {
    message.textContent = '';
    message.className = 'auth-message hidden';
    return;
  }

  message.textContent = text;
  message.className = `auth-message visible${isError ? ' error' : ''}`;
}

function formatDate(value) {
  if (!value) {
    return '-';
  }

  const date = new Date(value);

  if (Number.isNaN(date.getTime())) {
    return String(value);
  }

  return new Intl.DateTimeFormat('ko-KR', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  }).format(date);
}
