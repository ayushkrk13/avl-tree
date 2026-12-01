package com.avlvision.avl;

import java.util.List;

/** Everything the UI needs to display live algorithm information. */
public record TreeStateDto(
        NodeDto root,
        int nodeCount,
        int height,
        Integer rootValue,
        boolean balanced,
        int rotations,
        List<Integer> inorder,
        List<Integer> preorder,
        List<Integer> postorder,
        List<InsertRecordDto> insertionHistory,
        List<RotationRecordDto> rotationHistory,
        String treeType,
        String invariantLabel,
        String invariantStatus
) {
    public TreeStateDto(
            NodeDto root,
            int nodeCount,
            int height,
            Integer rootValue,
            boolean balanced,
            int rotations,
            List<Integer> inorder,
            List<Integer> preorder,
            List<Integer> postorder,
            List<InsertRecordDto> insertionHistory,
            List<RotationRecordDto> rotationHistory
    ) {
        this(root, nodeCount, height, rootValue, balanced, rotations,
                inorder, preorder, postorder, insertionHistory, rotationHistory,
                "AVL", "AVL INVARIANT", balanced ? "BALANCED" : "UNBALANCED");
    }
}
