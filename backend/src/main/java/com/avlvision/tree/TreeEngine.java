package com.avlvision.tree;

import com.avlvision.avl.OperationResult;
import com.avlvision.avl.TreeStateDto;

import java.util.List;

/** Common contract implemented by every tree formation engine. */
public interface TreeEngine {

    TreeType type();

    OperationResult insert(int value);

    OperationResult insertMany(List<Integer> values);

    OperationResult delete(int value);

    OperationResult build(List<Integer> values);

    OperationResult reset();

    TreeStateDto state();
}
