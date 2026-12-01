package com.avlvision.tree;

import java.util.List;

/** Static educational catalog: definitions, formation rules, complexities, and examples per tree type. */
public final class TreeCatalog {

    private static final List<TreeDefinitionDto> CATALOG = List.of(
            new TreeDefinitionDto(
                    TreeType.AVL.name(),
                    "AVL Tree",
                    "AVL",
                    "Strict height-balanced BST (|BF| ≤ 1)",
                    "A self-balancing binary search tree invented by Adelson-Velsky and Landis. After every insertion or deletion, each ancestor's balance factor BF = height(left) − height(right) is kept within [-1, +1] via single or double rotations.",
                    List.of(
                            "Ordering: left < node < right at every node.",
                            "Strict invariant: |BF| ≤ 1 across the entire tree.",
                            "Four fixes: LL (Right), RR (Left), LR (Left→Right), RL (Right→Left).",
                            "Insertion orders stay permanently attached to their original nodes."
                    ),
                    "O(log n)",
                    "O(log n)",
                    "O(log n)",
                    "Lookup-heavy in-memory indexes needing minimal tree height.",
                    false,
                    false,
                    true,
                    List.of(
                            new TreeExampleDto("LL", "Right Rotation", List.of(30, 20, 10),
                                    "Left-left imbalance at 30 fixed by one right rotation."),
                            new TreeExampleDto("RR", "Left Rotation", List.of(10, 20, 30),
                                    "Right-right imbalance at 10 fixed by one left rotation."),
                            new TreeExampleDto("LR", "Left → Right", List.of(30, 10, 20),
                                    "Inner zig-zag: rotate left at 10, then right at 30."),
                            new TreeExampleDto("RL", "Right → Left", List.of(10, 30, 20),
                                    "Inner zig-zag: rotate right at 30, then left at 10."),
                            new TreeExampleDto("MIX", "Mixed Sequence", List.of(21, 26, 30, 9, 4, 14),
                                    "Multiple insertions showing RR and LR rotations with permanent #orders.")
                    )
            ),
            new TreeDefinitionDto(
                    TreeType.BST.name(),
                    "Binary Search Tree",
                    "BST",
                    "Ordered binary tree with no automatic balancing",
                    "The foundational ordered binary tree: every key in the left subtree is smaller than the node, and every key in the right subtree is larger. Because a plain BST never rotates, its height depends entirely on insertion order.",
                    List.of(
                            "Ordering: left < node < right at every node.",
                            "Zero rotations: newly inserted keys always stay as leaves.",
                            "Balanced insertion order yields ~log₂(n) depth.",
                            "Sorted inputs skew into a chain of height n (O(n) worst case)."
                    ),
                    "O(h) · O(n) worst",
                    "O(h) · O(n) worst",
                    "O(h) · O(n) worst",
                    "Understanding BST ordering and comparing skew vs. self-balancing trees.",
                    false,
                    false,
                    false,
                    List.of(
                            new TreeExampleDto("EVEN", "Balanced Shape", List.of(20, 10, 30, 5, 15, 25, 35),
                                    "Root-first ordering builds a balanced 3-level tree without rotations."),
                            new TreeExampleDto("SKEW-R", "Ascending Skew", List.of(10, 20, 30, 40, 50),
                                    "Sorted values degenerate into a right-leaning chain (height 5)."),
                            new TreeExampleDto("SKEW-L", "Descending Skew", List.of(50, 40, 30, 20, 10),
                                    "Descending values skew left — switch to AVL to contrast!"),
                            new TreeExampleDto("MIX", "Unrotated Mix", List.of(21, 26, 30, 9, 4, 14),
                                    "Notice |BF| > 1 nodes stay unrotated unlike in AVL.")
                    )
            ),
            new TreeDefinitionDto(
                    TreeType.RED_BLACK.name(),
                    "Red-Black Tree",
                    "RED-BLACK",
                    "Color-balanced BST with O(log n) worst-case height",
                    "A self-balancing BST where every node is colored RED or BLACK. Instead of enforcing |BF| ≤ 1, it enforces equal black-height on all paths, trading slightly taller worst-case height for fewer rotations on inserts and deletes.",
                    List.of(
                            "Root is always BLACK; null leaves are treated as BLACK.",
                            "No two consecutive RED nodes (RED parent cannot have a RED child).",
                            "Every root-to-null path has the same number of BLACK nodes.",
                            "Violations repair via fast recoloring (RED uncle) or ≤ 2 rotations."
                    ),
                    "O(log n)",
                    "O(log n)",
                    "O(log n)",
                    "Write-heavy ordered maps and sets (Java TreeMap, C++ std::map).",
                    false,
                    true,
                    true,
                    List.of(
                            new TreeExampleDto("COLOR", "Red-Uncle Recolor", List.of(10, 5, 15, 3),
                                    "Inserting 3 causes a Red-Red violation resolved purely by recoloring."),
                            new TreeExampleDto("TRI", "Triangle LR Fix", List.of(30, 10, 20),
                                    "Black uncle + LR triangle triggers a left rotation then right rotation + recolor."),
                            new TreeExampleDto("ASC", "Ascending Growth", List.of(10, 20, 30, 40, 50, 60),
                                    "Sorted inserts stay balanced with alternating recolors and left rotations."),
                            new TreeExampleDto("MIX", "Mixed Sequence", List.of(21, 26, 30, 9, 4, 14),
                                    "Compare final structure and rotation count against AVL.")
                    )
            ),
            new TreeDefinitionDto(
                    TreeType.B_TREE.name(),
                    "B-Tree (Order 3)",
                    "B-TREE",
                    "Multi-way balanced search tree (2-3 tree, max 2 keys/node)",
                    "A height-balanced multi-way search tree built for disk and page-oriented storage. In Order 3 (a 2-3 tree), each node holds 1–2 sorted keys and up to 3 children. When a node overflows (3 keys), it splits and promotes its median key upward.",
                    List.of(
                            "Order m = 3: max 2 keys (3 children) per node; min 1 key for non-roots.",
                            "Keys inside each node stay sorted; children partition key ranges.",
                            "Overflow (3 keys) splits the node and promotes the middle key up.",
                            "All leaf nodes always sit at the exact same depth."
                    ),
                    "O(log n)",
                    "O(log n)",
                    "O(log n)",
                    "File systems and storage engines minimizing disk block reads.",
                    true,
                    false,
                    false,
                    List.of(
                            new TreeExampleDto("SPLIT", "Root Split", List.of(10, 20, 30),
                                    "3rd key overflows the root: median 20 rises to form a 2-level tree."),
                            new TreeExampleDto("GROW", "Cascading Splits", List.of(10, 20, 30, 40, 50, 60, 70),
                                    "Watch splits propagate upward to form a 3-level B-Tree."),
                            new TreeExampleDto("MIX", "Multi-Way Mix", List.of(21, 26, 30, 9, 4, 14),
                                    "Non-sequential keys sorted inside multi-key blocks."),
                            new TreeExampleDto("DEL", "Borrow / Merge Ready", List.of(10, 20, 30, 40, 50),
                                    "Build this, then delete 10 or 40 to watch key borrowing and merging.")
                    )
            ),
            new TreeDefinitionDto(
                    TreeType.B_PLUS.name(),
                    "B+ Tree (Order 3)",
                    "B+ TREE",
                    "Indexed multi-way tree with linked leaves for range scans",
                    "A database-optimized extension of the B-Tree. Internal nodes hold separator/routing keys only, ALL actual data records live in the bottom leaf layer, and leaves are linked left-to-right (→) for instant range scans.",
                    List.of(
                            "Internal nodes store routing keys only (marked as router blocks).",
                            "Every inserted data key and permanent #order lives in a leaf node.",
                            "Leaf split COPIES the separator key up (value stays in the right leaf).",
                            "Leaves form a linked list (→) for fast ordered & range traversal."
                    ),
                    "O(log n)",
                    "O(log n)",
                    "O(log n)",
                    "Database indexes (MySQL InnoDB, PostgreSQL) and range queries.",
                    true,
                    false,
                    false,
                    List.of(
                            new TreeExampleDto("COPY", "Leaf Split & Copy", List.of(10, 20, 30),
                                    "Splitting [10,20,30] keeps 20 in the right leaf AND copies 20 up as a router."),
                            new TreeExampleDto("CHAIN", "Linked Leaf Chain", List.of(10, 20, 30, 40, 50, 60, 70),
                                    "Builds a 3-level B+ index with linked leaf blocks along the bottom."),
                            new TreeExampleDto("MIX", "Mixed Routing", List.of(21, 26, 30, 9, 4, 14),
                                    "See how data keys settle into sorted, linked leaves."),
                            new TreeExampleDto("DEL", "Leaf Underflow Setup", List.of(5, 10, 15, 20, 25, 30),
                                    "Build this, then delete 5 or 20 to see leaf borrow/merge & router updates.")
                    )
            )
    );

    private TreeCatalog() {
    }

    public static List<TreeDefinitionDto> all() {
        return CATALOG;
    }

    public static TreeDefinitionDto get(TreeType type) {
        return CATALOG.stream()
                .filter(d -> d.id().equals(type.name()))
                .findFirst()
                .orElseThrow();
    }
}
