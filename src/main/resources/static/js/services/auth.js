const API_BASE = '';
const SESSION_KEY = 'erd-editor-session';

function saveSession(session) {
  localStorage.setItem(SESSION_KEY, JSON.stringify(session));
}

export function getSession() {
  try {
    return JSON.parse(localStorage.getItem(SESSION_KEY) || 'null');
  } catch {
    return null;
  }
}

export function clearSession() {
  localStorage.removeItem(SESSION_KEY);
}

function normalizeSession(user) {
  return {
    id: user.id,
    name: user.name,
    email: user.email,
    role: user.role,
  };
}

async function parseResponse(response, fallbackMessage) {
  const data = await response.json().catch(() => null);
  if (!response.ok) {
    throw new Error(data?.message || fallbackMessage);
  }
  return data;
}

async function remoteRequest(url, payload) {
  const response = await fetch(API_BASE + url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    credentials: 'include',
    body: JSON.stringify(payload),
  });

  return parseResponse(response, 'Auth request failed.');
}

export async function fetchCurrentSession() {
  const response = await fetch('/api/auth/me', {
    method: 'GET',
    credentials: 'include',
    headers: { Accept: 'application/json' },
  });

  if (response.status === 401 || response.status === 403) {
    clearSession();
    return null;
  }

  const data = await parseResponse(response, 'Failed to load current session.');
  const session = normalizeSession(data.user ?? data);
  saveSession(session);
  return session;
}

export async function signup({ name, email, password }) {
  if (!name || !email || !password) {
    throw new Error('Name, email, and password are required.');
  }

  const data = await remoteRequest('/api/auth/signup', { name, email, password });
  const session = normalizeSession(data.user ?? data);
  saveSession(session);
  return session;
}

export async function requireSession() {
  const session = await fetchCurrentSession();
  if (!session) {
    window.location.href = '/login';
    return null;
  }
  return session;
}

export async function logout() {
  await fetch('/api/auth/logout', {
    method: 'POST',
    credentials: 'include',
  }).catch(() => null);

  clearSession();
  window.location.href = '/login';
}
