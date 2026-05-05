export interface WorkspaceDom {
  editorRoot: HTMLElement;
  renderStatus: HTMLElement;
  repoB: HTMLElement;
  erdContent: HTMLElement;
  erdSortBtn: HTMLButtonElement;
  erdToggleBtn: HTMLButtonElement;
  erdExportBtn: HTMLButtonElement;
  erdExportDropdown: HTMLElement;
  erdExportPngBtn: HTMLButtonElement;
  erdExportPdfBtn: HTMLButtonElement;
  relationalContent: HTMLElement;
  relationalSortBtn: HTMLButtonElement;
  relationalToggleBtn: HTMLButtonElement;
  relationalExportBtn: HTMLButtonElement;
  relationalExportDropdown: HTMLElement;
  relationalExportPngBtn: HTMLButtonElement;
  relationalExportPdfBtn: HTMLButtonElement;
  sqlContent: HTMLElement;
  sqlToggleBtn: HTMLButtonElement;
  sqlCopyBtn: HTMLButtonElement;
  diagramOverlay: HTMLElement;
  diagramCanvas: HTMLCanvasElement;
  relationalDiagramOverlay: HTMLElement;
  relationalDiagramCanvas: HTMLCanvasElement;
  relationalErrorBox: HTMLElement;
  accountName: HTMLElement;
  accountMenuBtn: HTMLButtonElement;
  accountDropdown: HTMLElement;
  drawRelationalBtn: HTMLButtonElement;
  getSqlBtn: HTMLButtonElement;
  logoutBtn: HTMLButtonElement;
  goSignupBtn: HTMLButtonElement;
  placeholderDropdown: HTMLElement;
  projectModalBackdrop: HTMLElement;
  settingsMenuBtn: HTMLButtonElement;
  settingsDropdown: HTMLElement;
  settingsDialectSelect: HTMLSelectElement;
  saveSettingsBtn: HTMLButtonElement;
  projectMenuBtn: HTMLButtonElement;
  closeProjectModal: HTMLButtonElement;
  createProjectBtn: HTMLButtonElement;
  newProjectName: HTMLInputElement;
  projectList: HTMLElement;
  loadProjectBtn: HTMLButtonElement;
  activeProjectChip: HTMLElement;
  toast: HTMLElement;
}

function mustGet<T extends HTMLElement>(id: string): T {
  const element = document.getElementById(id);
  if (!element) {
    throw new Error(`Missing DOM element: ${id}`);
  }
  return element as T;
}

export function getWorkspaceDom(): WorkspaceDom {
  return {
    editorRoot: mustGet('editor-root'),
    renderStatus: mustGet('render-status'),
    repoB: mustGet('repo-b'),
    erdContent: mustGet('erd-content'),
    erdSortBtn: mustGet('erd-sort-btn'),
    erdToggleBtn: mustGet('erd-toggle-btn'),
    erdExportBtn: mustGet('erd-export-btn'),
    erdExportDropdown: mustGet('erd-export-dropdown'),
    erdExportPngBtn: mustGet('erd-export-png-btn'),
    erdExportPdfBtn: mustGet('erd-export-pdf-btn'),
    relationalContent: mustGet('relational-content'),
    relationalSortBtn: mustGet('relational-sort-btn'),
    relationalToggleBtn: mustGet('relational-toggle-btn'),
    relationalExportBtn: mustGet('relational-export-btn'),
    relationalExportDropdown: mustGet('relational-export-dropdown'),
    relationalExportPngBtn: mustGet('relational-export-png-btn'),
    relationalExportPdfBtn: mustGet('relational-export-pdf-btn'),
    sqlContent: mustGet('sql-content'),
    sqlToggleBtn: mustGet('sql-toggle-btn'),
    sqlCopyBtn: mustGet('sql-copy-btn'),
    diagramOverlay: mustGet('diagram-overlay'),
    diagramCanvas: mustGet('diagram-canvas'),
    relationalDiagramOverlay: mustGet('relational-diagram-overlay'),
    relationalDiagramCanvas: mustGet('relational-diagram-canvas'),
    relationalErrorBox: mustGet('relational-error-box'),
    accountName: mustGet('account-name'),
    accountMenuBtn: mustGet('account-menu-btn'),
    accountDropdown: mustGet('account-dropdown'),
    drawRelationalBtn: mustGet('draw-relational-btn'),
    getSqlBtn: mustGet('get-sql-btn'),
    logoutBtn: mustGet('logout-btn'),
    goSignupBtn: mustGet('go-signup-btn'),
    placeholderDropdown: mustGet('placeholder-dropdown'),
    settingsMenuBtn: mustGet('settings-menu-btn'),
    settingsDropdown: mustGet('settings-dropdown'),
    settingsDialectSelect: mustGet('settings-dialect-select'),
    saveSettingsBtn: mustGet('save-settings-btn'),
    projectModalBackdrop: mustGet('project-modal-backdrop'),
    projectMenuBtn: mustGet('project-menu-btn'),
    closeProjectModal: mustGet('close-project-modal'),
    createProjectBtn: mustGet('create-project-btn'),
    newProjectName: mustGet('new-project-name'),
    projectList: mustGet('project-list'),
    loadProjectBtn: mustGet('load-project-btn'),
    activeProjectChip: mustGet('active-project-chip'),
    toast: mustGet('toast'),
  };
}
