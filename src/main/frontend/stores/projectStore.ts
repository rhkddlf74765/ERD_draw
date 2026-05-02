import { createWorkspace, deleteWorkspace, fetchWorkspaces, selectWorkspace, updateWorkspace } from '../services/api';
import type { LineData, LineMappingSnapshot, WorkspaceProject } from '../types';

interface RawWorkspace {
  id: number;
  name: string;
  updatedAt?: string;
  createdAt?: string;
  lines?: LineData[];
  displayMode?: string;
  lineMappings?: LineMappingSnapshot[];
  erdDiagram?: WorkspaceProject['erdDiagram'];
  relationalDiagram?: WorkspaceProject['relationalDiagram'];
  selected?: boolean;
}

function toProject(workspace: RawWorkspace): WorkspaceProject {
  return {
    id: workspace.id,
    name: workspace.name,
    updatedAt: workspace.updatedAt,
    createdAt: workspace.createdAt,
    lines: Array.isArray(workspace.lines) && workspace.lines.length > 0
      ? workspace.lines
      : [{ lineNumber: 0, content: '', indent: 0 }],
    settings: {
      displayMode: workspace.displayMode ?? 'DUAL_MODEL',
    },
    lineMappings: Array.isArray(workspace.lineMappings) ? workspace.lineMappings : [],
    erdDiagram: workspace.erdDiagram ?? { diagramData: { nodes: [], edges: [] } },
    relationalDiagram: workspace.relationalDiagram ?? { diagramData: { nodes: [], edges: [] } },
    relationalModelContent: '',
    sqlContent: '',
    selected: workspace.selected ?? false,
  };
}

function toPayload(project: WorkspaceProject) {
  return {
    name: project.name,
    displayMode: project.settings.displayMode,
  };
}

export async function getProjects(): Promise<WorkspaceProject[]> {
  const workspaces = await fetchWorkspaces() as RawWorkspace[];
  return workspaces.map(toProject);
}

export async function ensureDefaultProject(): Promise<WorkspaceProject[]> {
  const projects = await getProjects();
  if (projects.length > 0) {
    return projects;
  }

  const created = await createWorkspace({ name: 'Default Workspace' }) as RawWorkspace;
  return [toProject(created)];
}

export async function createProject(name: string): Promise<WorkspaceProject> {
  const trimmed = name.trim();
  const created = await createWorkspace({ name: trimmed || 'New Workspace' }) as RawWorkspace;
  return toProject(created);
}

export async function updateProject(
  projectId: number,
  updater: WorkspaceProject | ((project: WorkspaceProject) => WorkspaceProject),
): Promise<WorkspaceProject | null> {
  const current = await getProject(projectId);
  if (!current) {
    return null;
  }

  const baseProject = JSON.parse(JSON.stringify(current)) as WorkspaceProject;
  const updated = typeof updater === 'function' ? updater(baseProject) : updater;
  const response = await updateWorkspace(projectId, toPayload(updated)) as RawWorkspace;
  return toProject(response);
}

export async function deleteProject(projectId: number): Promise<WorkspaceProject[]> {
  await deleteWorkspace(projectId);
  return getProjects();
}

export async function getProject(projectId: number): Promise<WorkspaceProject | null> {
  const projects = await getProjects();
  return projects.find((project) => String(project.id) === String(projectId)) ?? null;
}

export async function setActiveProject(projectId: number): Promise<WorkspaceProject> {
  const response = await selectWorkspace(projectId) as RawWorkspace;
  return toProject(response);
}
