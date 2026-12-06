import { logout, requireSession } from '../services/authApi.js';
import {
  createWorkspace,
  fetchWorkspaces,
  selectWorkspace,
} from '../services/workspaceApi.js';
import { PRACTICE_START_URL } from '../domains/practice/startPractice.js';

const listRoot = document.getElementById('workspace-select-list');
const emptyState = document.getElementById('workspace-empty-state');
const message = document.getElementById('workspace-select-message');
const nameInput = document.getElementById('workspace-name-input');
const createButton = document.getElementById('workspace-create-btn');
const logoutButton = document.getElementById('landing-logout-btn');
const practiceButton = document.getElementById('practice-start-btn');

// 예전 실습 주소(?start=practice)로 온 북마크·로그인 복귀는 편집기의 실습 주소로 넘긴다.
// 이 화면을 그리지 않고 방문 기록에서도 바꿔치기해, 선택 화면이 잠깐 보였다 넘어가지 않게 한다
if (new URLSearchParams(window.location.search).get('start') === 'practice') {
  window.location.replace(PRACTICE_START_URL);
} else {
  // 화면 HTML은 공개이므로, 세션이 없으면 로그인으로 이동하는 동안 데이터를 요청하지 않는다
  // 로그인이 확인되고 목록까지 그린 뒤에 화면을 보여 준다. 먼저 보여 주면 로그인으로 넘어가거나 목록이 채워질 때 화면이 번쩍인다
  const session = await requireSession();
  if (session) {
    showAccount(session);
    showPracticeFailureIfAny();
    await renderWorkspaces();
    document.querySelector('.workspace-select-shell')?.removeAttribute('data-session');
  }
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

// 실습 준비는 편집기가 한다. 이 화면에서 준비하면 이 화면을 한 번 더 거쳐 편집기로 넘어가기 때문이다
practiceButton?.addEventListener('click', () => {
  window.location.href = PRACTICE_START_URL;
});

/**
 * 상단 메뉴 오른쪽에 로그인한 사람의 이름을 넣고 보여 준다. 이름을 넣기 전에는 자리만 두고 숨겨 둔다.
 *
 * @param {{name: string}} session 로그인한 사용자
 */
function showAccount(session) {
  const name = document.getElementById('landing-account-name');
  if (name) {
    name.textContent = session.name;
  }
  document.getElementById('landing-account')?.removeAttribute('data-session');
}

/**
 * 편집기에서 실습 준비에 실패해 돌아왔으면(?practice=failed) 안내를 보여 준다.
 * 주소에서 표시를 지워, 새로 고쳤을 때 같은 안내가 다시 뜨지 않게 한다.
 */
function showPracticeFailureIfAny() {
  const url = new URL(window.location.href);
  if (url.searchParams.get('practice') !== 'failed') {
    return;
  }
  setMessage('Failed to open the practice workspace. Please try again.', true);
  url.searchParams.delete('practice');
  window.history.replaceState(null, '', url.pathname + url.search);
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
