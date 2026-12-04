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
if (session) {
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

practiceButton?.addEventListener('click', async () => {
  practiceButton.disabled = true;
  setMessage('Preparing an empty practice workspace.', false);

  try {
    await startPractice({ fetchWorkspaces, createWorkspace, selectWorkspace, fetchWorkspaceEditorState, deleteLine });
    window.location.href = PRACTICE_EDITOR_URL;
  } catch (error) {
    setMessage(error.message || 'Failed to open the practice workspace.', true);
    practiceButton.disabled = false;
  }
});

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
