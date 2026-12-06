const GITHUB_URL = 'https://github.com/rhkddlf74765/ERD_draw';

/**
 * 편집기 상단바. 첫 화면과 같은 메뉴(ERD Editor, Docs, Workspaces, GitHub)를 둔다.
 * 작업 공간 이름은 편집기 제목 옆(Workspace: 이름)에 이미 있으므로 상단바에는 두지 않는다.
 * Docs·GitHub는 새 탭으로 연다. 같은 탭에서 열면 Enter 전에 입력하던 줄이 사라진다.
 * Workspaces는 다른 화면처럼 이동하지 않고 작업 공간 목록 창을 연다.
 * SQL 방언은 오른쪽 Dialect 버튼을 눌러 바꾼다(따로 Settings 버튼을 두지 않는다).
 * 방언 메뉴(settingsMenu)는 버튼 바로 아래에 뜨도록 버튼과 같은 자리에 그린다. 상단바가 좁은 화면에서 두 줄로 넘어가도 버튼을 따라간다.
 */
export function TopBar({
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
        <a className="brand-title brand-home-link" href="/">ERD Editor</a>
      </div>

      <nav className="topbar-nav" aria-label="main">
        <a href="/docs" target="_blank" rel="noopener">Docs</a>
        <button type="button" onClick={onOpenWorkspaces}>Workspaces</button>
        <a href={GITHUB_URL} target="_blank" rel="noopener noreferrer">GitHub</a>
      </nav>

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
