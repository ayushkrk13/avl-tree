import type { OperationResult, TreeDefinition, TreeState, TreeType } from '../types';

/** All tree decisions come from Java. The frontend only sends inputs and renders snapshots. */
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

export const treeApi = {
  async catalog(): Promise<TreeDefinition[]> {
    const response = await fetch(`${API_URL}/tree/catalog`);
    if (!response.ok) {
      throw new Error(`Backend returned ${response.status}`);
    }
    return (await response.json()) as TreeDefinition[];
  },

  insert: (type: TreeType, value: number) =>
    request(`/tree/${type}/insert`, { method: 'POST', body: JSON.stringify({ value }) }),

  insertAll: (type: TreeType, values: number[]) =>
    request(`/tree/${type}/insert`, { method: 'POST', body: JSON.stringify({ values }) }),

  delete: (type: TreeType, value: number) =>
    request(`/tree/${type}/delete`, { method: 'POST', body: JSON.stringify({ value }) }),

  build: (type: TreeType, values: number[]) =>
    request(`/tree/${type}/build`, { method: 'POST', body: JSON.stringify({ values }) }),

  reset: (type: TreeType) => request(`/tree/${type}/reset`, { method: 'POST' }),

  async state(type: TreeType): Promise<TreeState> {
    const response = await fetch(`${API_URL}/tree/${type}/state`);
    if (!response.ok) {
      throw new Error(`Backend returned ${response.status}`);
    }
    return (await response.json()) as TreeState;
  },
};

export const avlApi = {
  insert: (value: number) => treeApi.insert('AVL', value),
  insertAll: (values: number[]) => treeApi.insertAll('AVL', values),
  delete: (value: number) => treeApi.delete('AVL', value),
  build: (values: number[]) => treeApi.build('AVL', values),
  reset: () => treeApi.reset('AVL'),
  state: () => treeApi.state('AVL'),
};
