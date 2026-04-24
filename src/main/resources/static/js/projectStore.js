import {
  createWorkspace,
  deleteWorkspace as deleteWorkspaceRequest,
  fetchWorkspaces,
  selectWorkspace,
  updateWorkspace as updateWorkspaceRequest,
} from './api.js';

function parseLines(raw) {
  if (!raw) {
    return [{ lineNumber: 0, content: '', indent: 0 }];
  }

  try {
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) && parsed.length > 0
      ? parsed
      : [{ lineNumber: 0, content: '', indent: 0 }];
  } catch {
    return [{ lineNumber: 0, content: '', indent: 0 }];
  }
}

function toProject(workspace) {
  return {
    id: workspace.id,
    name: workspace.name,
    updatedAt: workspace.updatedAt,
    createdAt: workspace.createdAt,
    lines: parseLines(workspace.dslContent),
    settings: {
      displayMode: workspace.displayMode ?? 'BOTH',
      realtime: workspace.realtimeEnabled ?? true,
    },
    relationalModelContent: workspace.relationalModelContent ?? '',
    sqlContent: workspace.sqlContent ?? '',
    selected: workspace.selected ?? false,
  };
}

function toPayload(project) {
  return {
    name: project.name,
    dslContent: JSON.stringify(project.lines ?? [{ lineNumber: 0, content: '', indent: 0 }]),
    relationalModelContent: project.relationalModelContent ?? '',
    sqlContent: project.sqlContent ?? '',
    displayMode: project.settings?.displayMode ?? 'BOTH',
    realtimeEnabled: project.settings?.realtime ?? true,
  };
}

export async function getProjects() {
  const workspaces = await fetchWorkspaces();
  return workspaces.map(toProject);
}

export async function ensureDefaultProject() {
  const projects = await getProjects();
  if (projects.length > 0) {
    return projects;
  }

  const created = await createWorkspace({
    name: 'Default Workspace',
    dslContent: JSON.stringify([{ lineNumber: 0, content: '', indent: 0 }]),
    displayMode: 'BOTH',
    realtimeEnabled: true,
  });

  return [toProject(created)];
}

export async function createProject(name) {
  const trimmed = (name || '').trim();
  const created = await createWorkspace({
    name: trimmed || 'New Workspace',
    dslContent: JSON.stringify([{ lineNumber: 0, content: '', indent: 0 }]),
    displayMode: 'BOTH',
    realtimeEnabled: true,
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
