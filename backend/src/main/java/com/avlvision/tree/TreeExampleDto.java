package com.avlvision.tree;

import java.util.List;

/** Curated interactive sequence demonstrating a specific tree formation behavior. */
public record TreeExampleDto(
        String tag,
        String title,
        List<Integer> values,
        String note
) {
}
