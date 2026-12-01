package com.avlvision.tree;

import com.avlvision.avl.AVLTree;
import com.avlvision.avl.OperationResult;
import com.avlvision.avl.TreeStateDto;
import org.springframework.stereotype.Service;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Manages one live tree engine instance per supported tree formation type. */
@Service
public class TreeService {

    private final Map<TreeType, TreeEngine> engines = new EnumMap<>(TreeType.class);

    public TreeService() {
        engines.put(TreeType.AVL, new AVLTree());
        engines.put(TreeType.BST, new BinarySearchTree());
        engines.put(TreeType.RED_BLACK, new RedBlackTree());
        engines.put(TreeType.B_TREE, new BTree());
        engines.put(TreeType.B_PLUS, new BPlusTree());
    }

    public TreeEngine engine(TreeType type) {
        return engines.get(type == null ? TreeType.AVL : type);
    }

    public List<TreeDefinitionDto> catalog() {
        return TreeCatalog.all();
    }

    public OperationResult insert(TreeType type, int value) {
        return engine(type).insert(value);
    }

    public OperationResult insertMany(TreeType type, List<Integer> values) {
        return engine(type).insertMany(values);
    }

    public OperationResult delete(TreeType type, int value) {
        return engine(type).delete(value);
    }

    public OperationResult build(TreeType type, List<Integer> values) {
        return engine(type).build(values);
    }

    public OperationResult reset(TreeType type) {
        return engine(type).reset();
    }

    public TreeStateDto state(TreeType type) {
        return engine(type).state();
    }
}
