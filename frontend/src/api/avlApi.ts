import type { OperationResult, TreeState } from '../types';

/** All AVL decisions come from Java. The frontend only sends inputs and renders snapshots. */
const API_URL = (import.meta.env.VITE_API_URL as string | undefined) ?? 'http://localhost:8080/api';

async function request(path: string, options?: RequestInit): Promise<OperationResult> {
  const response = await fetch(`${API_URL}${path}`, {
    ...options,
    headers: { 'Content-Type': 'application/json', ...(options?.headers ?? {}) },
  });
  if (!response.ok) {
    throw new Error(`Backend returned ${response.status}`);
  }
  return (await response.json()) as OperationResult;
}

export const avlApi = {
  insert: (value: number) =>
    request('/avl/insert', { method: 'POST', body: JSON.stringify({ value }) }),

  insertAll: (values: number[]) =>
    request('/avl/insert', { method: 'POST', body: JSON.stringify({ values }) }),

  delete: (value: number) =>
    request('/avl/delete', { method: 'POST', body: JSON.stringify({ value }) }),

  build: (values: number[]) =>
    request('/avl/build', { method: 'POST', body: JSON.stringify({ values }) }),

  reset: () => request('/avl/reset', { method: 'POST' }),

  async state(): Promise<TreeState> {
    const response = await fetch(`${API_URL}/avl/state`);
    if (!response.ok) {
      throw new Error(`Backend returned ${response.status}`);
    }
    return (await response.json()) as TreeState;
  },
};
