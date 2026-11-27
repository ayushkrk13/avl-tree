import type { NodeDto } from '../types';

export interface Point {
  x: number;
  y: number;
}

export interface LaidOutNode {
  node: NodeDto;
  x: number;
  y: number;
}

export interface LaidOutEdge {
  id: string;
  from: Point;
  to: Point;
}

export interface TreeLayout {
  nodes: LaidOutNode[];
  edges: LaidOutEdge[];
  width: number;
  height: number;
  byOrder: Map<number, LaidOutNode>;
}

const X_GAP = 96;
const Y_GAP = 122;
const PADDING = 78;
const MIN_WIDTH = 640;
const MIN_HEIGHT = 400;

/**
 * Tidy-ish layout: in-order rank decides x, depth decides y.
 * Order labels are used as stable identities, so nodes keep their animation keys
 * while moving to new structural positions after a rotation.
 */
export function layoutTree(root: NodeDto | null): TreeLayout {
  const nodes: LaidOutNode[] = [];
  let rank = 0;
  let maxDepth = 0;

  const visit = (node: NodeDto | null, depth: number) => {
    if (!node) return;
    maxDepth = Math.max(maxDepth, depth);
    visit(node.left, depth + 1);
    nodes.push({ node, x: PADDING + rank++ * X_GAP, y: PADDING + depth * Y_GAP });
    visit(node.right, depth + 1);
  };
  visit(root, 0);

  const byOrder = new Map<number, LaidOutNode>();
  nodes.forEach((item) => byOrder.set(item.node.order, item));

  const edges: LaidOutEdge[] = [];
  nodes.forEach((item) => {
    if (item.node.left) {
      const child = byOrder.get(item.node.left.order);
      if (child) edges.push({ id: `${item.node.order}-${child.node.order}`, from: item, to: child });
    }
    if (item.node.right) {
      const child = byOrder.get(item.node.right.order);
      if (child) edges.push({ id: `${item.node.order}-${child.node.order}`, from: item, to: child });
    }
  });

  return {
    nodes,
    edges,
    width: Math.max(MIN_WIDTH, nodes.length * X_GAP + PADDING * 2),
    height: Math.max(MIN_HEIGHT, (maxDepth + 1) * Y_GAP + PADDING * 2),
    byOrder,
  };
}

export const edgePath = (edge: LaidOutEdge) =>
  `M ${edge.from.x} ${edge.from.y} C ${edge.from.x} ${(edge.from.y + edge.to.y) / 2}, ${edge.to.x} ${(edge.from.y + edge.to.y) / 2}, ${edge.to.x} ${edge.to.y}`;
