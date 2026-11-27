package com.avlvision.api;

import com.avlvision.avl.AVLTree;
import com.avlvision.avl.OperationResult;
import com.avlvision.avl.TreeStateDto;
import org.springframework.stereotype.Service;

import java.util.List;

/** Holds the single AVL tree instance for this demo session. */
@Service
public class AvlService {

    private final AVLTree tree = new AVLTree();

    public synchronized OperationResult insert(int value) {
        return tree.insert(value);
    }

    public synchronized OperationResult insertMany(List<Integer> values) {
        return tree.insertMany(values);
    }

    public synchronized OperationResult delete(int value) {
        return tree.delete(value);
    }

    public synchronized OperationResult build(List<Integer> values) {
        return tree.build(values);
    }

    public synchronized OperationResult reset() {
        return tree.reset();
    }

    public synchronized TreeStateDto state() {
        return tree.state();
    }
}
