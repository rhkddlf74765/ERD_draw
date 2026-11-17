import { HttpError, requestJson } from './httpClient.js';
import {
  clearStoredSession,
  normalizeSession,
  readStoredSession,
  storeSession,
} from './adapters/sessionAdapter.js';

export function getSession() {
  return readStoredSession();
}

export async function fetchCurrentSession() {
  try {
    const payload = await requestJson('/api/auth/me');
    return storeSession(normalizeSession(payload));
  } catch (error) {
    if (isAnonymousResponse(error)) {
      clearStoredSession();
      return null;
    }

    throw error;
  }
}

export async function signup(request) {
  validateSignupRequest(request);
  const payload = await requestJson('/api/auth/signup', {
    method: 'POST',
    body: request,
  });

  return normalizeSession(payload);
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
  await requestJson('/api/auth/logout', {
    method: 'POST',
  }).catch(() => null);

  clearStoredSession();
  window.location.href = '/login';
}

function validateSignupRequest(request) {
  if (!request?.name || !request?.email || !request?.password) {
    throw new Error('Name, email, and password are required.');
  }
}

function isAnonymousResponse(error) {
  return error instanceof HttpError && (error.status === 401 || error.status === 403);
}
