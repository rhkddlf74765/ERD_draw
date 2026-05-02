export interface WorkspaceDom {
  editorRoot: HTMLElement;
  displayMode: HTMLSelectElement;
  renderStatus: HTMLElement;
  repoA: HTMLElement;
  repoB: HTMLElement;
  diagramOverlay: HTMLElement;
  diagramCanvas: HTMLCanvasElement;
  accountName: HTMLElement;
  accountMenuBtn: HTMLButtonElement;
  accountDropdown: HTMLElement;
  logoutBtn: HTMLButtonElement;
  goSignupBtn: HTMLButtonElement;
  placeholderDropdown: HTMLElement;
  projectModalBackdrop: HTMLElement;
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
    displayMode: mustGet('display-mode'),
    renderStatus: mustGet('render-status'),
    repoA: mustGet('repo-a'),
    repoB: mustGet('repo-b'),
    diagramOverlay: mustGet('diagram-overlay'),
    diagramCanvas: mustGet('diagram-canvas'),
    accountName: mustGet('account-name'),
    accountMenuBtn: mustGet('account-menu-btn'),
    accountDropdown: mustGet('account-dropdown'),
    logoutBtn: mustGet('logout-btn'),
    goSignupBtn: mustGet('go-signup-btn'),
    placeholderDropdown: mustGet('placeholder-dropdown'),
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
