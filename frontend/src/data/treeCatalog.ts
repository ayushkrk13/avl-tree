import type { TreeDefinition, TreeType } from '../types';

/** Local mirror of backend TreeCatalog so definitions & examples work immediately on startup. */
export const FALLBACK_CATALOG: TreeDefinition[] = [
  {
    id: 'AVL',
    name: 'AVL Tree',
    shortLabel: 'AVL',
    tagline: 'Strict height-balanced BST (|BF| ≤ 1)',
    definition:
      'A self-balancing binary search tree invented by Adelson-Velsky and Landis. After every insertion or deletion, each ancestor maintains a balance factor BF = height(left) − height(right) within [-1, +1] via single or double rotations.',
    rules: [
      'Ordering: left < node < right at every node.',
      'Strict invariant: |BF| ≤ 1 across the entire tree.',
      'Four fixes: LL (Right), RR (Left), LR (Left→Right), RL (Right→Left).',
      'Insertion orders stay permanently attached to their original nodes.',
    ],
    searchComplexity: 'O(log n)',
    insertComplexity: 'O(log n)',
    deleteComplexity: 'O(log n)',
    bestFor: 'Lookup-heavy in-memory indexes needing minimal tree height.',
    multiWay: false,
    usesColors: false,
    usesRotations: true,
    examples: [
      { tag: 'LL', title: 'Right Rotation', values: [30, 20, 10], note: 'Left-left imbalance at 30 fixed by one right rotation.' },
      { tag: 'RR', title: 'Left Rotation', values: [10, 20, 30], note: 'Right-right imbalance at 10 fixed by one left rotation.' },
      { tag: 'LR', title: 'Left → Right', values: [30, 10, 20], note: 'Inner zig-zag: rotate left at 10, then right at 30.' },
      { tag: 'RL', title: 'Right → Left', values: [10, 30, 20], note: 'Inner zig-zag: rotate right at 30, then left at 10.' },
      { tag: 'MIX', title: 'Mixed Sequence', values: [21, 26, 30, 9, 4, 14], note: 'Multiple insertions showing RR and LR rotations with permanent #orders.' },
    ],
  },
  {
    id: 'BST',
    name: 'Binary Search Tree',
    shortLabel: 'BST',
    tagline: 'Ordered binary tree with no automatic balancing',
    definition:
      'The foundational ordered binary tree: every key in the left subtree is smaller than the node, and every key in the right subtree is larger. Because a plain BST never rotates, its height depends entirely on insertion order.',
    rules: [
      'Ordering: left < node < right at every node.',
      'Zero rotations: newly inserted keys always stay as leaves.',
      'Balanced insertion order yields ~log₂(n) depth.',
      'Sorted inputs skew into a chain of height n (O(n) worst case).',
    ],
    searchComplexity: 'O(h) · O(n) worst',
    insertComplexity: 'O(h) · O(n) worst',
    deleteComplexity: 'O(h) · O(n) worst',
    bestFor: 'Understanding BST ordering and comparing skew vs. self-balancing trees.',
    multiWay: false,
    usesColors: false,
    usesRotations: false,
    examples: [
      { tag: 'EVEN', title: 'Balanced Shape', values: [20, 10, 30, 5, 15, 25, 35], note: 'Root-first ordering builds a balanced 3-level tree without rotations.' },
      { tag: 'SKEW-R', title: 'Ascending Skew', values: [10, 20, 30, 40, 50], note: 'Sorted values degenerate into a right-leaning chain (height 5).' },
      { tag: 'SKEW-L', title: 'Descending Skew', values: [50, 40, 30, 20, 10], note: 'Descending values skew left — switch to AVL to contrast!' },
      { tag: 'MIX', title: 'Unrotated Mix', values: [21, 26, 30, 9, 4, 14], note: 'Notice |BF| > 1 nodes stay unrotated unlike in AVL.' },
    ],
  },
  {
    id: 'RED_BLACK',
    name: 'Red-Black Tree',
    shortLabel: 'RED-BLACK',
    tagline: 'Color-balanced BST with O(log n) worst-case height',
    definition:
      'A self-balancing BST where every node is colored RED or BLACK. Instead of enforcing |BF| ≤ 1, it enforces equal black-height on all paths, trading slightly taller worst-case height for fewer rotations on inserts and deletes.',
    rules: [
      'Root is always BLACK; null leaves are treated as BLACK.',
      'No two consecutive RED nodes (RED parent cannot have a RED child).',
      'Every root-to-null path has the same number of BLACK nodes.',
      'Violations repair via fast recoloring (RED uncle) or ≤ 2 rotations.',
    ],
    searchComplexity: 'O(log n)',
    insertComplexity: 'O(log n)',
    deleteComplexity: 'O(log n)',
    bestFor: 'Write-heavy ordered maps and sets (Java TreeMap, C++ std::map).',
    multiWay: false,
    usesColors: true,
    usesRotations: true,
    examples: [
      { tag: 'COLOR', title: 'Red-Uncle Recolor', values: [10, 5, 15, 3], note: 'Inserting 3 causes a Red-Red violation resolved purely by recoloring.' },
      { tag: 'TRI', title: 'Triangle LR Fix', values: [30, 10, 20], note: 'Black uncle + LR triangle triggers a left rotation then right rotation + recolor.' },
      { tag: 'ASC', title: 'Ascending Growth', values: [10, 20, 30, 40, 50, 60], note: 'Sorted inserts stay balanced with alternating recolors and left rotations.' },
      { tag: 'MIX', title: 'Mixed Sequence', values: [21, 26, 30, 9, 4, 14], note: 'Compare final structure and rotation count against AVL.' },
    ],
  },
  {
    id: 'B_TREE',
    name: 'B-Tree (Order 3)',
    shortLabel: 'B-TREE',
    tagline: 'Multi-way balanced search tree (2-3 tree, max 2 keys/node)',
    definition:
      'A height-balanced multi-way search tree built for disk and page-oriented storage. In Order 3 (a 2-3 tree), each node holds 1–2 sorted keys and up to 3 children. When a node overflows (3 keys), it splits and promotes its median key upward.',
    rules: [
      'Order m = 3: max 2 keys (3 children) per node; min 1 key for non-roots.',
      'Keys inside each node stay sorted; children partition key ranges.',
      'Overflow (3 keys) splits the node and promotes the middle key up.',
      'All leaf nodes always sit at the exact same depth.',
    ],
    searchComplexity: 'O(log n)',
    insertComplexity: 'O(log n)',
    deleteComplexity: 'O(log n)',
    bestFor: 'File systems and storage engines minimizing disk block reads.',
    multiWay: true,
    usesColors: false,
    usesRotations: false,
    examples: [
      { tag: 'SPLIT', title: 'Root Split', values: [10, 20, 30], note: '3rd key overflows the root: median 20 rises to form a 2-level tree.' },
      { tag: 'GROW', title: 'Cascading Splits', values: [10, 20, 30, 40, 50, 60, 70], note: 'Watch splits propagate upward to form a 3-level B-Tree.' },
      { tag: 'MIX', title: 'Multi-Way Mix', values: [21, 26, 30, 9, 4, 14], note: 'Non-sequential keys sorted inside multi-key blocks.' },
      { tag: 'DEL', title: 'Borrow / Merge Ready', values: [10, 20, 30, 40, 50], note: 'Build this, then delete 10 or 40 to watch key borrowing and merging.' },
    ],
  },
  {
    id: 'B_PLUS',
    name: 'B+ Tree (Order 3)',
    shortLabel: 'B+ TREE',
    tagline: 'Indexed multi-way tree with linked leaves for range scans',
    definition:
      'A database-optimized extension of the B-Tree. Internal nodes hold separator/routing keys only, ALL actual data records live in the bottom leaf layer, and leaves are linked left-to-right (→) for instant range scans.',
    rules: [
      'Internal nodes store routing keys only (marked as router blocks).',
      'Every inserted data key and permanent #order lives in a leaf node.',
      'Leaf split COPIES the separator key up (value stays in the right leaf).',
      'Leaves form a linked list (→) for fast ordered & range traversal.',
    ],
    searchComplexity: 'O(log n)',
    insertComplexity: 'O(log n)',
    deleteComplexity: 'O(log n)',
    bestFor: 'Database indexes (MySQL InnoDB, PostgreSQL) and range queries.',
    multiWay: true,
    usesColors: false,
    usesRotations: false,
    examples: [
      { tag: 'COPY', title: 'Leaf Split & Copy', values: [10, 20, 30], note: 'Splitting [10,20,30] keeps 20 in the right leaf AND copies 20 up as a router.' },
      { tag: 'CHAIN', title: 'Linked Leaf Chain', values: [10, 20, 30, 40, 50, 60, 70], note: 'Builds a 3-level B+ index with linked leaf blocks along the bottom.' },
      { tag: 'MIX', title: 'Mixed Routing', values: [21, 26, 30, 9, 4, 14], note: 'See how data keys settle into sorted, linked leaves.' },
      { tag: 'DEL', title: 'Leaf Underflow Setup', values: [5, 10, 15, 20, 25, 30], note: 'Build this, then delete 5 or 20 to see leaf borrow/merge & router updates.' },
    ],
  },
];

export function findDefinition(catalog: TreeDefinition[], type: TreeType): TreeDefinition {
  return catalog.find((item) => item.id === type) ?? FALLBACK_CATALOG[0];
}
