import { useEffect, useState } from 'react';
import { createWorkspace, fetchWorkspaces, selectWorkspace } from '../../services/api';
import { logout, requireSession } from '../../services/auth';

type WorkspaceSummary = {
  id: number;
  name?: string;
  updatedAt?: string;
  selected?: boolean;
};

export function WorkspaceSelectApp() {
  const [workspaces, setWorkspaces] = useState<WorkspaceSummary[]>([]);
  const [name, setName] = useState('');
  const [message, setMessage] = useState('');
  const [error, setError] = useState(false);

  useEffect(() => {
    void bootstrap();
  }, []);

  async function bootstrap(): Promise<void> {
    await requireSession();
    await renderWorkspaces();
  }

  async function renderWorkspaces(): Promise<void> {
    try {
      const loaded = await fetchWorkspaces() as WorkspaceSummary[];
      setWorkspaces(Array.isArray(loaded) ? loaded : []);
    } catch (caughtError) {
      setMessage(caughtError instanceof Error ? caughtError.message : '워크스페이스 목록을 불러오지 못했습니다.');
      setError(true);
    }
  }

  async function handleCreate(): Promise<void> {
    setMessage('워크스페이스를 생성하는 중입니다.');
    setError(false);
    try {
      await createWorkspace({ name: name.trim() || 'New Workspace' });
      setName('');
      await renderWorkspaces();
      setMessage('워크스페이스가 생성되었습니다. 목록에서 선택해 주세요.');
    } catch (caughtError) {
      setMessage(caughtError instanceof Error ? caughtError.message : '워크스페이스 생성에 실패했습니다.');
      setError(true);
    }
  }

  async function handleOpen(workspaceId: number): Promise<void> {
    setMessage('워크스페이스를 여는 중입니다.');
    setError(false);
    try {
      await selectWorkspace(workspaceId);
      window.location.href = '/index';
    } catch (caughtError) {
      setMessage(caughtError instanceof Error ? caughtError.message : '워크스페이스 선택에 실패했습니다.');
      setError(true);
    }
  }

  return (
    <main className="workspace-select-shell">
      <section className="workspace-select-card">
        <div className="workspace-select-header">
          <div>
            <div className="auth-brand">ERD Editor</div>
            <h1>워크스페이스 선택</h1>
            <p className="auth-description">
              로그인 이후 작업할 워크스페이스를 선택합니다. 기존 작업 상태는 선택 즉시 복원됩니다.
            </p>
          </div>
          <button type="button" className="toolbar-btn" onClick={() => void logout()}>로그아웃</button>
        </div>

        <div className="workspace-select-create">
          <input
            type="text"
            className="control-input"
            placeholder="새 워크스페이스 이름"
            value={name}
            onChange={(event) => setName(event.target.value)}
            onKeyDown={(event) => {
              if (event.key === 'Enter') {
                void handleCreate();
              }
            }}
          />
          <button type="button" className="toolbar-btn primary" onClick={() => void handleCreate()}>새로 만들기</button>
        </div>

        {message ? (
          <div className={`auth-message visible${error ? ' error' : ''}`}>{message}</div>
        ) : null}

        <section>
          <div className="workspace-select-section-title">내 워크스페이스</div>
          {workspaces.length === 0 ? (
            <div className="workspace-select-empty">아직 만든 워크스페이스가 없습니다. 위에서 새 워크스페이스를 생성해 주세요.</div>
          ) : (
            <div className="workspace-select-list">
              {workspaces.map((workspace) => (
                <button
                  key={workspace.id}
                  type="button"
                  className="workspace-select-item"
                  onClick={() => void handleOpen(workspace.id)}
                >
                  <div className="workspace-select-item-main">
                    <div className="workspace-select-item-name">{workspace.name ?? 'Untitled Workspace'}</div>
                    <div className="workspace-select-item-meta">
                      {workspace.selected ? <span className="workspace-selected-badge">선택됨</span> : null}
                      <span>수정: {formatDate(workspace.updatedAt)}</span>
                    </div>
                  </div>
                  <div className="workspace-select-item-action">열기</div>
                </button>
              ))}
            </div>
          )}
        </section>
      </section>
    </main>
  );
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
