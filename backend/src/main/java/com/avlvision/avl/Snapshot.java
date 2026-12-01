package com.avlvision.avl;

import java.util.List;

/**
 * A complete, immutable picture of the tree at one moment in an operation.
 * The frontend animates between consecutive snapshots.
 */
public record Snapshot(
        int index,
        String operation,            // INSERT | DELETE | BUILD | RESET
        String phase,                // BST_INSERT | HEIGHTS | UNBALANCED | ROTATION | BALANCED ...
        String title,
        String explanation,
        String rotationType,         // LL | RR | LR | RL | RECOLOR | SPLIT | BORROW | MERGE | null
        String rotationStep,         // "1 / 2" for double rotations, null otherwise
        Integer rotationTargetOrder, // node the primitive rotation is applied to
        String rotationDirection,    // LEFT | RIGHT | null
        NodeDto root,
        List<Integer> highlightedOrders,
        Integer insertedOrder,       // order label of the freshly inserted node, if any
        Integer unbalancedOrder,     // order label of the first unbalanced ancestor, if any
        int rotationsSoFar,
        List<Integer> highlightedNodeIds
) {
    public Snapshot(
            int index,
            String operation,
            String phase,
            String title,
            String explanation,
            String rotationType,
            String rotationStep,
            Integer rotationTargetOrder,
            String rotationDirection,
            NodeDto root,
            List<Integer> highlightedOrders,
            Integer insertedOrder,
            Integer unbalancedOrder,
            int rotationsSoFar
    ) {
        this(index, operation, phase, title, explanation, rotationType, rotationStep,
                rotationTargetOrder, rotationDirection, root, highlightedOrders,
                insertedOrder, unbalancedOrder, rotationsSoFar, highlightedOrders);
    }
}
