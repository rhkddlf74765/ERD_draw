/**
 * 편집기 상단바. SQL 방언은 오른쪽 Dialect 버튼을 눌러 바꾼다(따로 Settings 버튼을 두지 않는다).
 * 왼쪽 위 ERD Editor는 첫 화면(/)으로 가는 링크다.
 * 방언 메뉴(settingsMenu)는 버튼 바로 아래에 뜨도록 버튼과 같은 자리에 그린다. 상단바가 좁은 화면에서 두 줄로 넘어가도 버튼을 따라간다.
 */
export function TopBar({
  workspaceName,
  sqlDialect,
  settingsOpen = false,
  settingsMenu = null,
  onToggleSettings,
  onOpenWorkspaces,
  onLogout,
}) {
  return (
    <header className="topbar">
      <div className="topbar-left">
        <div className="brand-block">
          <a className="brand-title brand-home-link" href="/">ERD Editor</a>
          <div className="brand-subtitle">{workspaceName}</div>
        </div>

        <nav className="toolbar-menu" aria-label="workspace menu">
          <button className="toolbar-btn" type="button" onClick={onOpenWorkspaces}>Workspaces</button>
        </nav>
      </div>

      <div className="topbar-right">
        <div className="dialect-anchor">
          <button
            type="button"
            className="toolbar-control user-pill dialect-toggle"
            aria-haspopup="dialog"
            aria-expanded={settingsOpen}
            aria-label={`SQL dialect: ${sqlDialect}. Change dialect`}
            onClick={onToggleSettings}
          >
            <span className="control-label">Dialect</span>
            <span className="account-btn">
              {sqlDialect}
              <span className="caret" aria-hidden="true">▾</span>
            </span>
          </button>
          {settingsMenu}
        </div>
        <button type="button" className="toolbar-btn accent" onClick={onLogout}>Log out</button>
      </div>
    </header>
  );
}
