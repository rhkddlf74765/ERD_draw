import { requireSession, logout } from '../../services/auth';
import { createWorkspace, fetchWorkspaces, selectWorkspace } from '../../services/api';

type WorkspaceSummary = {
  id: number;
  name?: string;
  updatedAt?: string;
  selected?: boolean;
};

const listRoot = document.getElementById('workspace-select-list') as HTMLDivElement | null;
const emptyState = document.getElementById('workspace-empty-state') as HTMLDivElement | null;
const message = document.getElementById('workspace-select-message') as HTMLDivElement | null;
const nameInput = document.getElementById('workspace-name-input') as HTMLInputElement | null;
const createButton = document.getElementById('workspace-create-btn') as HTMLButtonElement | null;
const logoutButton = document.getElementById('workspace-select-logout-btn') as HTMLButtonElement | null;

void bootstrap();

async function bootstrap(): Promise<void> {
  await requireSession();
  await renderWorkspaces();

  createButton?.addEventListener('click', async () => {
    const name = (nameInput?.value ?? '').trim() || 'New Workspace';
    setMessage('워크스페이스를 생성하는 중입니다.', false);

    try {
      await createWorkspace({ name });
      if (nameInput) {
        nameInput.value = '';
      }
      await renderWorkspaces();
      setMessage('워크스페이스가 생성되었습니다. 목록에서 선택해 진입하세요.', false);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : '워크스페이스 생성에 실패했습니다.', true);
    }
  });

  nameInput?.addEventListener('keydown', (event) => {
    if (event.key !== 'Enter') {
      return;
    }
    event.preventDefault();
    createButton?.click();
  });

  logoutButton?.addEventListener('click', async () => logout());
}

async function renderWorkspaces(): Promise<void> {
  try {
    const workspaces = await fetchWorkspaces() as WorkspaceSummary[];
    if (!listRoot || !emptyState) {
      return;
    }

    listRoot.innerHTML = '';
    if (!Array.isArray(workspaces) || workspaces.length === 0) {
      emptyState.classList.remove('hidden');
      return;
    }

    emptyState.classList.add('hidden');
    workspaces.forEach((workspace) => {
      listRoot.appendChild(createWorkspaceCard(workspace));
    });
  } catch (error) {
    setMessage(error instanceof Error ? error.message : '워크스페이스 목록을 불러오지 못했습니다.', true);
  }
}

function createWorkspaceCard(workspace: WorkspaceSummary): HTMLButtonElement {
  const button = document.createElement('button');
  button.type = 'button';
  button.className = 'workspace-select-item';
  button.innerHTML = `
    <div class="workspace-select-item-main">
      <div class="workspace-select-item-name">${escapeHtml(workspace.name ?? 'Untitled Workspace')}</div>
      <div class="workspace-select-item-meta">
        ${workspace.selected ? '<span class="workspace-selected-badge">선택됨</span>' : ''}
        <span>수정: ${formatDate(workspace.updatedAt)}</span>
      </div>
    </div>
    <div class="workspace-select-item-action">열기</div>
  `;

  button.addEventListener('click', async () => {
    setMessage('워크스페이스를 여는 중입니다.', false);
    try {
      await selectWorkspace(workspace.id);
      window.location.href = '/index';
    } catch (error) {
      setMessage(error instanceof Error ? error.message : '워크스페이스 선택에 실패했습니다.', true);
    }
  });

  return button;
}

function setMessage(text: string, isError: boolean): void {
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

function escapeHtml(value: string): string {
  return value
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#39;');
}
