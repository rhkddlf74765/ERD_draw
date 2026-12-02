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
          {/* 편집 중인 화면을 떠나지 않도록 새 탭에서 연다 */}
          <a className="toolbar-btn" href="/tutorial" target="_blank" rel="noopener">Help</a>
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
