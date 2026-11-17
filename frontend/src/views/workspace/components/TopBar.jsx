export function TopBar({
  workspaceName,
  sqlDialect,
  onToggleSettings,
  onOpenWorkspaces,
  onLogout,
}) {
  return (
    <header className="topbar">
      <div className="topbar-left">
        <div className="brand-block">
          <div className="brand-title">ERD Editor</div>
          <div className="brand-subtitle">{workspaceName}</div>
        </div>

        <nav className="toolbar-menu" aria-label="workspace settings">
          <button className="toolbar-btn" type="button" onClick={onToggleSettings}>Settings</button>
          <button className="toolbar-btn" type="button" onClick={onOpenWorkspaces}>Workspaces</button>
        </nav>
      </div>

      <div className="topbar-right">
        <div className="toolbar-control user-pill">
          <span className="control-label">Dialect</span>
          <span className="account-btn">{sqlDialect}</span>
        </div>
        <button type="button" className="toolbar-btn accent" onClick={onLogout}>Log out</button>
      </div>
    </header>
  );
}
