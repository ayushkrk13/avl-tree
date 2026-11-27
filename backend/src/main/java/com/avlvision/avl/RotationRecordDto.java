package com.avlvision.avl;

/** One row of the rotation history table. */
public record RotationRecordDto(
        int number,
        String type,
        String operation,
        int unbalancedValue,
        int unbalancedOrder,
        int balanceFactor,
        int triggerValue,
        String description
) {
}
