package com.avlvision.avl;

/**
 * JSON view of one AVL node.
 * {@code order} is the permanent insertion number and never changes during rotations.
 */
public record NodeDto(
        int value,
        int order,
        int height,
        int balanceFactor,
        NodeDto left,
        NodeDto right
) {
}
