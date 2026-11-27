package com.avlvision.avl;

/** One row of the insertion-order history table. */
public record InsertRecordDto(int order, int value, boolean active) {
}
