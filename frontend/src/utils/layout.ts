import type { NodeDto } from '../types';

export interface Point {
  x: number;
  y: number;
}

export interface LaidOutNode {
  node: NodeDto;
  x: number;
  y: number;
  width: number;
  height: number;
}

export interface LaidOutEdge {
  id: string;
  from: Point;
  to: Point;
}

export interface LeafLink {
  id: string;
  from: Point;
  to: Point;
}

export interface TreeLayout {
  nodes: LaidOutNode[];
  edges: LaidOutEdge[];
  leafLinks: LeafLink[];
  width: number;
  height: number;
  byOrder: Map<number, LaidOutNode>;
  byId: Map<number, LaidOutNode>;
}

const X_GAP = 96;
const Y_GAP = 122;
const PADDING = 78;
const MIN_WIDTH = 640;
const MIN_HEIGHT = 400;

const MULTI_KEY_WIDTH = 48;
const MULTI_NODE_HEIGHT = 46;
const MULTI_SIBLING_GAP = 26;

/** Binary tree layout: in-order rank decides x, depth decides y. */
export function layoutTree(root: NodeDto | null, multiWay = false): TreeLayout {
  if (multiWay) {
    return layoutMultiWayTree(root);
  }

  const nodes: LaidOutNode[] = [];
  let rank = 0;
  let maxDepth = 0;

  const visit = (node: NodeDto | null, depth: number) => {
    if (!node) return;
    maxDepth = Math.max(maxDepth, depth);
    visit(node.left, depth + 1);
    nodes.push({
      node,
      x: PADDING + rank++ * X_GAP,
      y: PADDING + depth * Y_GAP,
      width: 54,
      height: 54,
    });
    visit(node.right, depth + 1);
  };
  visit(root, 0);

  const byOrder = new Map<number, LaidOutNode>();
  const byId = new Map<number, LaidOutNode>();
  nodes.forEach((item) => {
    byOrder.set(item.node.order, item);
    byId.set(item.node.id ?? item.node.order, item);
  });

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
    leafLinks: [],
    width: Math.max(MIN_WIDTH, nodes.length * X_GAP + PADDING * 2),
    height: Math.max(MIN_HEIGHT, (maxDepth + 1) * Y_GAP + PADDING * 2),
    byOrder,
    byId,
  };
}

function multiBoxWidth(node: NodeDto): number {
  const keyCount = Math.max(1, node.keys?.length ?? 1);
  return Math.max(70, keyCount * MULTI_KEY_WIDTH + 16);
}

function layoutMultiWayTree(root: NodeDto | null): TreeLayout {
  const nodes: LaidOutNode[] = [];
  const edges: LaidOutEdge[] = [];
  const leafLinks: LeafLink[] = [];
  const byOrder = new Map<number, LaidOutNode>();
  const byId = new Map<number, LaidOutNode>();

  if (!root) {
    return { nodes, edges, leafLinks, width: MIN_WIDTH, height: MIN_HEIGHT, byOrder, byId };
  }

  const widths = new Map<number, number>();
  let maxDepth = 0;

  const measure = (node: NodeDto, depth: number): number => {
    maxDepth = Math.max(maxDepth, depth);
    const boxW = multiBoxWidth(node);
    const children = node.children ?? [];
    if (children.length === 0) {
      widths.set(node.id, boxW);
      return boxW;
    }
    const childrenTotal = children.reduce((sum, child) => sum + measure(child, depth + 1), 0)
      + (children.length - 1) * MULTI_SIBLING_GAP;
    const total = Math.max(boxW, childrenTotal);
    widths.set(node.id, total);
    return total;
  };

  const totalTreeWidth = measure(root, 0);
  const canvasWidth = Math.max(MIN_WIDTH, totalTreeWidth + PADDING * 2);
  const startX = (canvasWidth - totalTreeWidth) / 2;

  const place = (node: NodeDto, leftX: number, depth: number): LaidOutNode => {
    const boxW = multiBoxWidth(node);
    const subtreeW = widths.get(node.id) ?? boxW;
    const children = node.children ?? [];
    const y = PADDING + depth * Y_GAP;
    let x = leftX + subtreeW / 2;

    const placedChildren: LaidOutNode[] = [];
    if (children.length > 0) {
      const childrenTotal = children.reduce((sum, c) => sum + (widths.get(c.id) ?? multiBoxWidth(c)), 0)
        + (children.length - 1) * MULTI_SIBLING_GAP;
      let cursor = leftX + Math.max(0, (subtreeW - childrenTotal) / 2);
      for (const child of children) {
        const childW = widths.get(child.id) ?? multiBoxWidth(child);
        placedChildren.push(place(child, cursor, depth + 1));
        cursor += childW + MULTI_SIBLING_GAP;
      }
      x = (placedChildren[0].x + placedChildren[placedChildren.length - 1].x) / 2;
    }

    const laid: LaidOutNode = { node, x, y, width: boxW, height: MULTI_NODE_HEIGHT };
    nodes.push(laid);
    byId.set(node.id, laid);
    (node.keyOrders ?? []).forEach((ord) => {
      if (ord > 0) byOrder.set(ord, laid);
    });

    const keyCount = Math.max(1, node.keys?.length ?? 1);
    const cellW = boxW / keyCount;
    placedChildren.forEach((child, idx) => {
      const anchorX = x - boxW / 2 + idx * cellW;
      edges.push({
        id: `${node.id}-${child.node.id}`,
        from: { x: anchorX, y: y + MULTI_NODE_HEIGHT / 2 },
        to: { x: child.x, y: child.y - MULTI_NODE_HEIGHT / 2 },
      });
    });

    return laid;
  };

  place(root, startX, 0);

  nodes.forEach((item) => {
    if (item.node.nextLeafId != null) {
      const next = byId.get(item.node.nextLeafId);
      if (next) {
        leafLinks.push({
          id: `leaf-${item.node.id}-${next.node.id}`,
          from: { x: item.x + item.width / 2, y: item.y },
          to: { x: next.x - next.width / 2 - 4, y: next.y },
        });
      }
    }
  });

  return {
    nodes,
    edges,
    leafLinks,
    width: canvasWidth,
    height: Math.max(MIN_HEIGHT, (maxDepth + 1) * Y_GAP + PADDING * 2),
    byOrder,
    byId,
  };
}

export const edgePath = (edge: LaidOutEdge) =>
  `M ${edge.from.x} ${edge.from.y} C ${edge.from.x} ${(edge.from.y + edge.to.y) / 2}, ${edge.to.x} ${(edge.from.y + edge.to.y) / 2}, ${edge.to.x} ${edge.to.y}`;
