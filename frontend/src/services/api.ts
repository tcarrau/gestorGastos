import type { AuthSession } from '../types';

const API_URL = import.meta.env.VITE_API_URL ?? 'http://localhost:8080/api';
const AUTH_STORAGE_KEY = 'gestor_gastos_auth';
export const AUTH_UNAUTHORIZED_EVENT = 'auth:unauthorized';

export function loadStoredSession(): AuthSession | null {
  try {
    const raw = localStorage.getItem(AUTH_STORAGE_KEY);
    if (!raw) return null;
    return JSON.parse(raw) as AuthSession;
  } catch {
    return null;
  }
}

export function saveStoredSession(session: AuthSession | null): void {
  if (session) {
    localStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(session));
  } else {
    localStorage.removeItem(AUTH_STORAGE_KEY);
  }
}

export async function apiFetch<T>(endpoint: string, options?: RequestInit): Promise<T> {
  const session = loadStoredSession();
  const headers: HeadersInit = {
    ...(options?.body ? { 'Content-Type': 'application/json' } : {}),
    ...(session?.token ? { Authorization: `Bearer ${session.token}` } : {}),
    ...options?.headers,
  };

  const response = await fetch(`${API_URL}${endpoint}`, {
    ...options,
    headers,
  });

  if (!response.ok) {
    if (response.status === 401 && !endpoint.startsWith('/auth/')) {
      saveStoredSession(null);
      window.dispatchEvent(new Event(AUTH_UNAUTHORIZED_EVENT));
    }

    let message = `HTTP ${response.status}: ${response.statusText}`;
    try {
      const body = (await response.json()) as {
        message?: string;
        detail?: string;
        error?: string;
        fieldErrors?: Record<string, string>;
      };
      if (body.message) {
        message = body.message;
      } else if (body.fieldErrors && Object.keys(body.fieldErrors).length > 0) {
        message = Object.values(body.fieldErrors).join('. ');
      } else if (body.detail) {
        message = body.detail;
      } else if (body.error) {
        message = `${response.status} ${body.error}`;
      }
    } catch {
      // ignore non-JSON error bodies
    }
    throw new Error(message);
  }

  return response.json() as Promise<T>;
}
