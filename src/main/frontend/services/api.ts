import type { DiagramCommandResponse, DiagramData } from '../types';

const API_BASE = '';

async function request<T>(path: string, options: { method?: string; body?: unknown } = {}): Promise<T> {
  const { method = 'GET', body } = options;
  const response = await fetch(API_BASE + path, {
    method,
    credentials: 'include',
    headers: body ? { 'Content-Type': 'application/json' } : undefined,
    body: body ? JSON.stringify(body) : undefined,
  });

  const data = await response.json().catch(() => null) as T | { message?: string } | null;
  if (!response.ok) {
    const message = typeof data === 'object' && data && 'message' in data ? data.message : undefined;
    throw new Error(message || 'Server request failed.');
  }
  return data as T;
}

export function createLine(payload: {
  workspaceId: number;
  lineNumber: number;
  content: string;
  displayMode: string;
}): Promise<DiagramCommandResponse> {
  return request(`/api/workspaces/${encodeURIComponent(payload.workspaceId)}/lines`, {
    method: 'POST',
    body: payload,
  });
}

export function deleteLine(payload: {
  workspaceId: number;
  lineNumber: number;
  displayMode: string;
}): Promise<DiagramCommandResponse> {
  const query = new URLSearchParams({ displayMode: payload.displayMode });
  return request(`/api/workspaces/${encodeURIComponent(payload.workspaceId)}/lines/${payload.lineNumber}?${query.toString()}`, {
    method: 'DELETE',
  });
}

export function insertLineSlot(payload: {
  workspaceId: number;
  lineNumber: number;
  displayMode: string;
}): Promise<DiagramCommandResponse> {
  const query = new URLSearchParams({ displayMode: payload.displayMode });
  return request(`/api/workspaces/${encodeURIComponent(payload.workspaceId)}/lines/${payload.lineNumber}/insert?${query.toString()}`, {
    method: 'POST',
  });
}

export function fetchWorkspaces(): Promise<unknown[]> {
  return request('/api/workspaces');
}

export function createWorkspace(body: unknown): Promise<unknown> {
  return request('/api/workspaces', {
    method: 'POST',
    body,
  });
}

export function updateWorkspace(workspaceId: number, body: unknown): Promise<unknown> {
  return request(`/api/workspaces/${encodeURIComponent(workspaceId)}`, {
    method: 'PUT',
    body,
  });
}

export function saveWorkspaceDiagram(payload: {
  workspaceId: number;
  diagramType: string;
  nodes: DiagramData['nodes'];
  edges: DiagramData['edges'];
}): Promise<unknown> {
  return request(`/api/workspaces/${encodeURIComponent(payload.workspaceId)}/diagrams/${encodeURIComponent(payload.diagramType)}`, {
    method: 'PUT',
    body: {
      nodes: Array.isArray(payload.nodes) ? payload.nodes : [],
      edges: Array.isArray(payload.edges) ? payload.edges : [],
    },
  });
}

export function deleteWorkspace(workspaceId: number): Promise<unknown> {
  return request(`/api/workspaces/${encodeURIComponent(workspaceId)}`, {
    method: 'DELETE',
  });
}

export function selectWorkspace(workspaceId: number): Promise<unknown> {
  return request(`/api/workspaces/${encodeURIComponent(workspaceId)}/select`, {
    method: 'POST',
    body: {},
  });
}
