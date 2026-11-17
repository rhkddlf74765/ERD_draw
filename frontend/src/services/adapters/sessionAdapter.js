const SESSION_KEY = 'erd-editor-session';

export function normalizeSession(rawSession) {
  const source = rawSession?.user && typeof rawSession.user === 'object'
    ? rawSession.user
    : rawSession;

  if (!source || typeof source !== 'object' || source.id == null) {
    return null;
  }

  return {
    id: source.id,
    name: String(source.name ?? ''),
    email: String(source.email ?? ''),
    role: String(source.role ?? ''),
  };
}

export function readStoredSession() {
  try {
    return normalizeSession(JSON.parse(localStorage.getItem(SESSION_KEY) || 'null'));
  } catch {
    return null;
  }
}

export function storeSession(session) {
  const normalized = normalizeSession(session);

  if (!normalized) {
    clearStoredSession();
    return null;
  }

  localStorage.setItem(SESSION_KEY, JSON.stringify(normalized));
  return normalized;
}

export function clearStoredSession() {
  localStorage.removeItem(SESSION_KEY);
}
