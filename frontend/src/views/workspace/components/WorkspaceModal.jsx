import { useEffect, useState } from 'react';

export function WorkspaceModal({
  open,
  workspaces = [],
  activeWorkspaceId,
  busy = false,
  onClose,
  onCreate,
  onSelect,
  onRename,
  onDelete,
}) {
  const [newWorkspaceName, setNewWorkspaceName] = useState('');
  const [editingWorkspaceId, setEditingWorkspaceId] = useState(null);
  const [editingName, setEditingName] = useState('');

  useEffect(() => {
    if (!open) {
      setNewWorkspaceName('');
      setEditingWorkspaceId(null);
      setEditingName('');
    }
  }, [open]);

  if (!open) {
    return null;
  }

  const handleCreate = async () => {
    const name = newWorkspaceName.trim();

    if (!name) {
      return;
    }

    await onCreate?.(name);
    setNewWorkspaceName('');
  };

  const startRename = (workspace) => {
    setEditingWorkspaceId(workspace.id);
    setEditingName(workspace.name);
  };

  const submitRename = async (workspace) => {
    const name = editingName.trim();

    if (!name || name === workspace.name) {
      setEditingWorkspaceId(null);
      setEditingName('');
      return;
    }

    await onRename?.(workspace.id, name);
    setEditingWorkspaceId(null);
    setEditingName('');
  };

  return (
    <div className="modal-backdrop">
      <section className="modal-panel project-modal">
        <div className="modal-header">
          <div>
            <h2>Workspaces</h2>
            <p>Select a workspace to work in, or rename an existing one.</p>
          </div>
          <button className="icon-btn" type="button" onClick={onClose} aria-label="close">X</button>
        </div>

        <div className="project-create-box">
          <input
            type="text"
            className="control-input"
            value={newWorkspaceName}
            disabled={busy}
            placeholder="New workspace name"
            onChange={(event) => setNewWorkspaceName(event.target.value)}
            onKeyDown={(event) => {
              if (event.key === 'Enter') {
                handleCreate();
              }
            }}
          />
          <button className="toolbar-btn primary" type="button" disabled={busy} onClick={handleCreate}>
            Add
          </button>
        </div>

        <div className="project-list">
          {workspaces.length === 0 ? (
            <div className="repo-empty">No workspaces yet.</div>
          ) : null}

          {workspaces.map((workspace) => {
            const active = String(workspace.id) === String(activeWorkspaceId);
            const editing = String(editingWorkspaceId) === String(workspace.id);

            return (
              <div key={workspace.id} className={`project-row${active ? ' active' : ''}`}>
                <div className="project-row-main">
                  {editing ? (
                    <input
                      className="control-input"
                      value={editingName}
                      disabled={busy}
                      onChange={(event) => setEditingName(event.target.value)}
                      onKeyDown={(event) => {
                        if (event.key === 'Enter') {
                          submitRename(workspace);
                        }
                        if (event.key === 'Escape') {
                          setEditingWorkspaceId(null);
                          setEditingName('');
                        }
                      }}
                    />
                  ) : (
                    <>
                      <div className="project-row-title">{workspace.name}</div>
                      <div className="project-row-meta">
                        {workspace.sqlDialect ?? 'MYSQL'}{active ? ' · Active' : ''}
                      </div>
                    </>
                  )}
                </div>

                <div className="project-row-actions">
                  {editing ? (
                    <button className="toolbar-btn" type="button" disabled={busy} onClick={() => submitRename(workspace)}>
                      Save
                    </button>
                  ) : (
                    <button className="toolbar-btn" type="button" disabled={busy || active} onClick={() => onSelect?.(workspace.id)}>
                      Open
                    </button>
                  )}
                  <button className="toolbar-btn" type="button" disabled={busy} onClick={() => startRename(workspace)}>
                    Rename
                  </button>
                  <button className="toolbar-btn" type="button" disabled={busy} onClick={() => onDelete?.(workspace.id)}>
                    Delete
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      </section>
    </div>
  );
}
