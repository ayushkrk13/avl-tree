/** Mirrors the JSON DTOs produced by the Java Spring Boot engine. */

export type TreeType = 'AVL' | 'BST' | 'RED_BLACK' | 'B_TREE' | 'B_PLUS';

export interface NodeDto {
  value: number;
  order: number;
  height: number;
  balanceFactor: number;
  left: NodeDto | null;
  right: NodeDto | null;
  id: number;
  keys: number[];
  keyOrders: number[];
  children: NodeDto[];
  color: 'RED' | 'BLACK' | null;
  leaf: boolean;
  nextLeafId: number | null;
}

export interface Snapshot {
  index: number;
  operation: 'INSERT' | 'DELETE' | 'BUILD' | 'RESET';
  phase: string;
  title: string;
  explanation: string;
  rotationType: string | null;
  rotationStep: string | null;
  rotationTargetOrder: number | null;
  rotationDirection: string | null;
  root: NodeDto | null;
  highlightedOrders: number[];
  highlightedNodeIds?: number[];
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
  type: string;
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
  treeType?: TreeType;
  invariantLabel?: string;
  invariantStatus?: string;
}

export interface OperationResult {
  success: boolean;
  message: string;
  steps: Snapshot[];
  state: TreeState;
}

export interface TreeExample {
  tag: string;
  title: string;
  values: number[];
  note: string;
}

export interface TreeDefinition {
  id: TreeType;
  name: string;
  shortLabel: string;
  tagline: string;
  definition: string;
  rules: string[];
  searchComplexity: string;
  insertComplexity: string;
  deleteComplexity: string;
  bestFor: string;
  multiWay: boolean;
  usesColors: boolean;
  usesRotations: boolean;
  examples: TreeExample[];
}

export type RotationCase = 'LL' | 'RR' | 'LR' | 'RL';
