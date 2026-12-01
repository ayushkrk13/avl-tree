package com.avlvision.tree;

import java.util.Locale;

/** Supported tree formation types in the visualizer. */
public enum TreeType {
    AVL,
    BST,
    RED_BLACK,
    B_TREE,
    B_PLUS;

    public static TreeType fromParam(String raw) {
        if (raw == null || raw.isBlank()) {
            return AVL;
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT)
                .replace('-', '_')
                .replace(' ', '_')
                .replace("+", "_PLUS");
        return switch (normalized) {
            case "AVL" -> AVL;
            case "BST" -> BST;
            case "RED_BLACK", "REDBLACK", "RB" -> RED_BLACK;
            case "B_TREE", "BTREE", "B" -> B_TREE;
            case "B_PLUS", "BPLUS", "B__PLUS" -> B_PLUS;
            default -> throw new IllegalArgumentException("Unsupported tree type: " + raw);
        };
    }
}
