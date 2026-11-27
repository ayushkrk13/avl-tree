/** Mirrors the JSON DTOs produced by the Java Spring Boot engine. */

export interface NodeDto {
  value: number;
  order: number;
  height: number;
  balanceFactor: number;
  left: NodeDto | null;
  right: NodeDto | null;
}

export interface Snapshot {
  index: number;
  operation: 'INSERT' | 'DELETE' | 'BUILD' | 'RESET';
  phase: string;
  title: string;
  explanation: string;
  rotationType: 'LL' | 'RR' | 'LR' | 'RL' | null;
  rotationStep: string | null;
  rotationTargetOrder: number | null;
  rotationDirection: 'LEFT' | 'RIGHT' | null;
  root: NodeDto | null;
  highlightedOrders: number[];
  insertedOrder: number | null;
  unbalancedOrder: number | null;
  rotationsSoFar: number;
}

export interface InsertRecord {
  order: number;
  value: number;
  active: boolean;
}

export interface RotationRecord {
  number: number;
  type: 'LL' | 'RR' | 'LR' | 'RL';
  operation: string;
  unbalancedValue: number;
  unbalancedOrder: number;
  balanceFactor: number;
  triggerValue: number;
  description: string;
}

export interface TreeState {
  root: NodeDto | null;
  nodeCount: number;
  height: number;
  rootValue: number | null;
  balanced: boolean;
  rotations: number;
  inorder: number[];
  preorder: number[];
  postorder: number[];
  insertionHistory: InsertRecord[];
  rotationHistory: RotationRecord[];
}

export interface OperationResult {
  success: boolean;
  message: string;
  steps: Snapshot[];
  state: TreeState;
}

export type RotationCase = 'LL' | 'RR' | 'LR' | 'RL';
