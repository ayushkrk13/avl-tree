package com.avlvision.avl;

import java.util.List;

/**
 * JSON view of one tree node (binary or multi-way).
 * {@code order} is the permanent insertion number and never changes during rebalancing.
 */
public record NodeDto(
        int value,
        int order,
        int height,
        int balanceFactor,
        NodeDto left,
        NodeDto right,
        int id,
        List<Integer> keys,
        List<Integer> keyOrders,
        List<NodeDto> children,
        String color,
        boolean leaf,
        Integer nextLeafId
) {
    public NodeDto(int value, int order, int height, int balanceFactor, NodeDto left, NodeDto right) {
        this(value, order, height, balanceFactor, left, right,
                order, List.of(value), List.of(order), List.of(), null,
                left == null && right == null, null);
    }

    public NodeDto(int value, int order, int height, int balanceFactor, NodeDto left, NodeDto right, String color) {
        this(value, order, height, balanceFactor, left, right,
                order, List.of(value), List.of(order), List.of(), color,
                left == null && right == null, null);
    }
}
