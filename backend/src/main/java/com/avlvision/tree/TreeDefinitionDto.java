package com.avlvision.tree;

import java.util.List;

/** Definition, structural rules, complexity, and worked examples for one tree formation. */
public record TreeDefinitionDto(
        String id,
        String name,
        String shortLabel,
        String tagline,
        String definition,
        List<String> rules,
        String searchComplexity,
        String insertComplexity,
        String deleteComplexity,
        String bestFor,
        boolean multiWay,
        boolean usesColors,
        boolean usesRotations,
        List<TreeExampleDto> examples
) {
}
