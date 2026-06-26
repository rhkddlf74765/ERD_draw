import type { DiagramCommandResponse, DiagramData } from '../types';

const API_BASE = '';

async function extractResponsePayload(response: Response): Promise<unknown> {
  const contentType = response.headers.get('content-type') ?? '';

  if (contentType.includes('application/json')) {
    return response.json().catch(() => null);
  }

  const text = await response.text().catch(() => '');
  return text ? { message: text } : null;
}

async function request<T>(path: string, options: { method?: string; body?: unknown } = {}): Promise<T> {
  const { method = 'GET', body } = options;
  const response = await fetch(API_BASE + path, {
    method,
    credentials: 'include',
    headers: body ? { 'Content-Type': 'application/json' } : undefined,
    body: body ? JSON.stringify(body) : undefined,
  });

  const data = await extractResponsePayload(response) as T | { message?: string } | null;
  if (!response.ok) {
    const message = typeof data === 'object' && data && 'message' in data ? data.message : undefined;
    throw new Error(message || 'Server request failed.');
  }
  return data as T;
}

export function createLine(payload: {
  workspaceId: number;
  lineId?: string;
  lineNumber: number;
  content: string;
  indent?: number;
}): Promise<DiagramCommandResponse> {
  return request(`/api/workspaces/${encodeURIComponent(payload.workspaceId)}/lines`, {
    method: 'POST',
    body: payload,
  });
}

export function deleteLine(payload: {
  workspaceId: number;
  lineId?: string;
  lineNumber: number;
}): Promise<DiagramCommandResponse> {
  return request(`/api/workspaces/${encodeURIComponent(payload.workspaceId)}/lines/${encodeURIComponent(payload.lineId ?? String(payload.lineNumber))}`, {
    method: 'DELETE',
  });
}

export function drawRelationalModel(workspaceId: number): Promise<DiagramCommandResponse> {
  return request(`/api/workspaces/${encodeURIComponent(workspaceId)}/draw-relational`, {
    method: 'POST',
    body: {},
  });
}

export function getSql(workspaceId: number): Promise<DiagramCommandResponse> {
  return request(`/api/workspaces/${encodeURIComponent(workspaceId)}/sql`, {
    method: 'POST',
    body: {},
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
  diagramType: 'ERD' | 'RELATIONAL';
  nodes: DiagramData['nodes'];
  edges: DiagramData['edges'];
}): Promise<unknown> {
  return request(`/api/workspaces/${encodeURIComponent(payload.workspaceId)}/diagrams`, {
    method: 'PUT',
    body: {
      diagramType: payload.diagramType,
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
