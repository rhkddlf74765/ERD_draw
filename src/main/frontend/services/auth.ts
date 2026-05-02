import type { Session } from '../types';

const API_BASE = '';
const SESSION_KEY = 'erd-editor-session';

function saveSession(session: Session): void {
  localStorage.setItem(SESSION_KEY, JSON.stringify(session));
}

export function getSession(): Session | null {
  try {
    return JSON.parse(localStorage.getItem(SESSION_KEY) || 'null') as Session | null;
  } catch {
    return null;
  }
}

export function clearSession(): void {
  localStorage.removeItem(SESSION_KEY);
}

function normalizeSession(user: Partial<Session>): Session {
  return {
    id: Number(user.id),
    name: String(user.name ?? ''),
    email: String(user.email ?? ''),
    role: String(user.role ?? ''),
  };
}

async function parseResponse<T>(response: Response, fallbackMessage: string): Promise<T> {
  const data = await response.json().catch(() => null) as T | { message?: string } | null;
  if (!response.ok) {
    const message = typeof data === 'object' && data && 'message' in data ? data.message : undefined;
    throw new Error(message || fallbackMessage);
  }
  return data as T;
}

async function remoteRequest<T>(url: string, payload: unknown): Promise<T> {
  const response = await fetch(API_BASE + url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    credentials: 'include',
    body: JSON.stringify(payload),
  });

  return parseResponse<T>(response, 'Auth request failed.');
}

export async function fetchCurrentSession(): Promise<Session | null> {
  const response = await fetch('/api/auth/me', {
    method: 'GET',
    credentials: 'include',
    headers: { Accept: 'application/json' },
  });

  if (response.status === 401 || response.status === 403) {
    clearSession();
    return null;
  }

  const data = await parseResponse<{ user?: Partial<Session> } | Partial<Session>>(response, 'Failed to load current session.');
  const session = normalizeSession(('user' in data ? data.user : data) ?? {});
  saveSession(session);
  return session;
}

export async function signup(payload: { name: string; email: string; password: string }): Promise<Session> {
  const { name, email, password } = payload;
  if (!name || !email || !password) {
    throw new Error('Name, email, and password are required.');
  }

  const data = await remoteRequest<{ user?: Partial<Session> } | Partial<Session>>('/api/auth/signup', payload);
  const session = normalizeSession(('user' in data ? data.user : data) ?? {});
  saveSession(session);
  return session;
}

export async function requireSession(): Promise<Session | null> {
  const session = await fetchCurrentSession();
  if (!session) {
    window.location.href = '/login';
    return null;
  }
  return session;
}

export async function logout(): Promise<void> {
  await fetch('/api/auth/logout', {
    method: 'POST',
    credentials: 'include',
  }).catch(() => null);

  clearSession();
  window.location.href = '/login';
}
