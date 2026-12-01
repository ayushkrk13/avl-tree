package com.avlvision.api;

import com.avlvision.avl.OperationResult;
import com.avlvision.avl.TreeStateDto;
import com.avlvision.tree.TreeService;
import com.avlvision.tree.TreeType;
import org.springframework.stereotype.Service;

import java.util.List;

/** Holds the AVL engine delegation for backwards-compatible /api/avl endpoints. */
@Service
public class AvlService {

    private final TreeService treeService;

    public AvlService(TreeService treeService) {
        this.treeService = treeService;
    }

    public synchronized OperationResult insert(int value) {
        return treeService.insert(TreeType.AVL, value);
    }

    public synchronized OperationResult insertMany(List<Integer> values) {
        return treeService.insertMany(TreeType.AVL, values);
    }

    public synchronized OperationResult delete(int value) {
        return treeService.delete(TreeType.AVL, value);
    }

    public synchronized OperationResult build(List<Integer> values) {
        return treeService.build(TreeType.AVL, values);
    }

    public synchronized OperationResult reset() {
        return treeService.reset(TreeType.AVL);
    }

    public synchronized TreeStateDto state() {
        return treeService.state(TreeType.AVL);
    }
}
