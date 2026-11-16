export class HttpError extends Error {
  constructor(message, { status, payload } = {}) {
    super(message);
    this.name = 'HttpError';
    this.status = status ?? 0;
    this.payload = payload ?? null;
  }
}

export async function requestJson(path, options = {}) {
  const response = await fetch(path, buildFetchOptions(options));
  const payload = await parseResponseBody(response);

  if (!response.ok) {
    throw new HttpError(resolveErrorMessage(payload, response.statusText), {
      status: response.status,
      payload,
    });
  }

  return payload;
}

function buildFetchOptions(options) {
  const headers = {
    Accept: 'application/json',
    ...(options.headers ?? {}),
  };

  if (options.body !== undefined) {
    headers['Content-Type'] = headers['Content-Type'] ?? 'application/json';
  }

  return {
    method: options.method ?? 'GET',
    credentials: options.credentials ?? 'include',
    headers,
    signal: options.signal,
    body: options.body === undefined
      ? undefined
      : JSON.stringify(options.body),
  };
}

async function parseResponseBody(response) {
  if (response.status === 204) {
    return null;
  }

  const contentType = response.headers.get('content-type') ?? '';

  if (!contentType.includes('application/json')) {
    return response.text();
  }

  return response.json();
}

function resolveErrorMessage(payload, fallback) {
  if (payload && typeof payload === 'object') {
    return String(payload.message ?? payload.error ?? fallback);
  }

  if (typeof payload === 'string' && payload.trim().length > 0) {
    return payload;
  }

  return fallback || 'Request failed';
}
