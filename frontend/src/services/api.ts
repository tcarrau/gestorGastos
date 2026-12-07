const API_URL = import.meta.env.VITE_API_URL ?? 'http://localhost:8080/api';

export async function apiFetch<T>(endpoint: string, options?: RequestInit): Promise<T> {
  const headers: HeadersInit = {
    ...(options?.body ? { 'Content-Type': 'application/json' } : {}),
    ...options?.headers,
  };

  const response = await fetch(`${API_URL}${endpoint}`, {
    ...options,
    headers,
  });

  if (!response.ok) {
    let message = `HTTP ${response.status}: ${response.statusText}`;
    try {
      const body = (await response.json()) as { message?: string; detail?: string; error?: string };
      if (body.message) {
        message = body.message;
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
