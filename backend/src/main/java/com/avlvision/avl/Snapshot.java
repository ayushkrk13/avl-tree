package com.avlvision.avl;

import java.util.List;

/**
 * A complete, immutable picture of the tree at one moment in an operation.
 * The frontend animates between consecutive snapshots.
 */
public record Snapshot(
        int index,
        String operation,          // INSERT | DELETE | BUILD | RESET
        String phase,              // BST_INSERT | HEIGHTS | UNBALANCED | ROTATION | BALANCED ...
        String title,
        String explanation,
        String rotationType,       // LL | RR | LR | RL | null
        String rotationStep,       // "1 / 2" for double rotations, null otherwise
        Integer rotationTargetOrder, // node the primitive rotation is applied to
        String rotationDirection,  // LEFT | RIGHT | null
        NodeDto root,
        List<Integer> highlightedOrders,
        Integer insertedOrder,     // order label of the freshly inserted node, if any
        Integer unbalancedOrder,   // order label of the first unbalanced ancestor, if any
        int rotationsSoFar
) {
}
