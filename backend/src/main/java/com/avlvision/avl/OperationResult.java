package com.avlvision.avl;

import java.util.List;

/** Result of an API operation: status message, animation steps and final state. */
public record OperationResult(
        boolean success,
        String message,
        List<Snapshot> steps,
        TreeStateDto state
) {
}
