import {
  createWorkspace,
  deleteWorkspace as deleteWorkspaceRequest,
  fetchWorkspaces,
  selectWorkspace,
  updateWorkspace as updateWorkspaceRequest,
} from '../services/api.js';

function toProject(workspace) {
  return {
    id: workspace.id,
    name: workspace.name,
    sqlDialect: workspace.sqlDialect ?? 'MYSQL',
    updatedAt: workspace.updatedAt,
    createdAt: workspace.createdAt,
    lines: Array.isArray(workspace.lines) && workspace.lines.length > 0
      ? workspace.lines
      : [{ lineNumber: 0, content: '', indent: 0 }],
    lineMappings: Array.isArray(workspace.lineMappings) ? workspace.lineMappings : [],
    erdDiagram: workspace.erdDiagram ?? { diagramData: { nodes: [], edges: [] } },
    relationalDiagram: workspace.relationalDiagram ?? { diagramData: { nodes: [], edges: [] } },
    relationalModelContent: '',
    sqlContent: '',
    selected: workspace.selected ?? false,
  };
}

function toPayload(project) {
  return {
    name: project.name,
    sqlDialect: project.sqlDialect,
  };
}

export async function getProjects() {
  const workspaces = await fetchWorkspaces();
  return workspaces.map(toProject);
}

export async function ensureDefaultProject() {
  return getProjects();
}

export async function createProject(name) {
  const trimmed = (name || '').trim();
  const created = await createWorkspace({
    name: trimmed || 'New Workspace',
  });
  return toProject(created);
}

export async function updateProject(projectId, updater) {
  const current = await getProject(projectId);
  if (!current) {
    return null;
  }

  const baseProject = JSON.parse(JSON.stringify(current));
  const updated = typeof updater === 'function' ? updater(baseProject) : { ...baseProject, ...updater };
  const response = await updateWorkspaceRequest(projectId, toPayload(updated));
  return toProject(response);
}

export async function deleteProject(projectId) {
  await deleteWorkspaceRequest(projectId);
  return getProjects();
}

export async function getProject(projectId) {
  const projects = await getProjects();
  return projects.find((project) => String(project.id) === String(projectId)) ?? null;
}

export async function setActiveProject(projectId) {
  const response = await selectWorkspace(projectId);
  return toProject(response);
}
