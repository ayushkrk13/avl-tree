package com.avlvision.tree;

import com.avlvision.avl.NodeDto;
import com.avlvision.avl.OperationResult;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TreeEnginesTest {

    @Test
    void bstPreservesOrderWithoutRotating() {
        BinarySearchTree bst = new BinarySearchTree();
        OperationResult res = bst.build(List.of(10, 20, 30, 40));

        assertTrue(res.success());
        assertEquals(4, res.state().height());
        assertEquals(0, res.state().rotations());
        assertFalse(res.state().balanced());
        assertEquals(List.of(10, 20, 30, 40), res.state().inorder());

        OperationResult del = bst.delete(20);
        assertTrue(del.success());
        assertEquals(List.of(10, 30, 40), del.state().inorder());
    }

    @Test
    void redBlackTreeMaintainsInvariantsAcrossInsertAndDelete() {
        RedBlackTree rb = new RedBlackTree();
        List<Integer> values = List.of(21, 26, 30, 9, 4, 14, 28, 18, 15, 10, 2, 3, 7, 35, 40, 1);
        for (int v : values) {
            OperationResult r = rb.insert(v);
            assertTrue(r.success(), "Insert failed for " + v);
            assertTrue(rb.isValidRedBlack(), "RB invariant violated after insert " + v);
        }

        List<Integer> expected = new ArrayList<>(values);
        expected.sort(Integer::compareTo);
        assertEquals(expected, rb.state().inorder());

        for (int v : List.of(21, 9, 30, 4, 15, 1, 40, 14, 26, 10, 2, 3, 7, 18, 28, 35)) {
            OperationResult d = rb.delete(v);
            assertTrue(d.success(), "Delete failed for " + v);
            assertTrue(rb.isValidRedBlack(), "RB invariant violated after delete " + v);
        }
        assertEquals(0, rb.state().nodeCount());
    }

    @Test
    void bTreeMaintainsOrderThreeInvariantsAcrossSplitsAndMerges() {
        BTree btree = new BTree();
        List<Integer> values = new ArrayList<>();
        for (int i = 1; i <= 20; i++) {
            values.add(i * 5);
        }
        OperationResult build = btree.build(values);
        assertTrue(build.success());
        assertTrue(btree.isValidBTree());
        assertEquals(values, btree.state().inorder());
        assertTrue(btree.state().height() >= 3);

        for (int v : List.of(50, 5, 100, 35, 10, 15, 20, 25, 30, 40, 45, 55, 60, 65, 70, 75, 80, 85, 90, 95)) {
            OperationResult del = btree.delete(v);
            assertTrue(del.success(), "Delete failed for " + v);
            assertTrue(btree.isValidBTree(), "B-Tree invariant violated after delete " + v);
        }
        assertEquals(0, btree.state().nodeCount());
    }

    @Test
    void bPlusTreeKeepsDataInLinkedLeavesAndMaintainsInvariants() {
        BPlusTree bplus = new BPlusTree();
        List<Integer> values = List.of(21, 26, 30, 9, 4, 14, 35, 40, 2, 18, 25, 50, 1, 7);
        OperationResult build = bplus.build(values);
        assertTrue(build.success());
        assertTrue(bplus.isValidBPlusTree());

        List<Integer> sorted = new ArrayList<>(values);
        sorted.sort(Integer::compareTo);
        assertEquals(sorted, bplus.state().inorder());
        assertAllLeavesLinked(bplus.state().root(), sorted);

        for (int v : List.of(21, 4, 30, 50, 1, 9, 14, 18, 25, 26, 35, 40, 2, 7)) {
            OperationResult del = bplus.delete(v);
            assertTrue(del.success(), "Delete failed for " + v);
            assertTrue(bplus.isValidBPlusTree(), "B+ invariant violated after delete " + v);
        }
        assertEquals(0, bplus.state().nodeCount());
    }

    private static void assertAllLeavesLinked(NodeDto root, List<Integer> expectedSorted) {
        assertNotNull(root);
        List<NodeDto> leaves = new ArrayList<>();
        collectLeaves(root, leaves);
        List<Integer> scanned = new ArrayList<>();
        for (int i = 0; i < leaves.size(); i++) {
            NodeDto leaf = leaves.get(i);
            scanned.addAll(leaf.keys());
            if (i + 1 < leaves.size()) {
                assertEquals(leaves.get(i + 1).id(), leaf.nextLeafId());
            } else {
                assertNull(leaf.nextLeafId());
            }
        }
        assertEquals(expectedSorted, scanned);
    }

    private static void collectLeaves(NodeDto node, List<NodeDto> leaves) {
        if (node.leaf()) {
            leaves.add(node);
            return;
        }
        for (NodeDto child : node.children()) {
            collectLeaves(child, leaves);
        }
    }
}
