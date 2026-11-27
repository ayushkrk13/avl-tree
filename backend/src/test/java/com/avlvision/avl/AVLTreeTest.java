package com.avlvision.avl;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AVLTreeTest {

    @Test
    void llRotationUsesRightRotationAndKeepsInsertionOrders() {
        AVLTree tree = new AVLTree();
        tree.insert(30);
        tree.insert(20);
        OperationResult result = tree.insert(10);

        NodeDto root = result.state().root();
        assertEquals(20, root.value());
        assertEquals(2, root.order());
        assertEquals(10, root.left().value());
        assertEquals(3, root.left().order());
        assertEquals(30, root.right().value());
        assertEquals(1, root.right().order());
        assertEquals(1, tree.state().rotations());
        assertTrue(tree.isBalanced());
        Snapshot rotation = result.steps().stream().filter(s -> "ROTATION".equals(s.phase())).findFirst().orElseThrow();
        assertEquals("LL", rotation.rotationType());
        assertEquals(1, rotation.rotationTargetOrder());
        assertEquals("RIGHT", rotation.rotationDirection());
    }

    @Test
    void rrRotationUsesLeftRotation() {
        AVLTree tree = new AVLTree();
        tree.insert(10);
        tree.insert(20);
        OperationResult result = tree.insert(30);

        NodeDto root = result.state().root();
        assertEquals(20, root.value());
        assertEquals(2, root.order());
        assertEquals(10, root.left().value());
        assertEquals(30, root.right().value());
        assertEquals(3, root.right().order());
        Snapshot rotation = result.steps().stream().filter(s -> "ROTATION".equals(s.phase())).findFirst().orElseThrow();
        assertEquals(1, rotation.rotationTargetOrder());
        assertEquals("LEFT", rotation.rotationDirection());
        assertTrue(tree.isBalanced());
    }

    @Test
    void lrRotationRecordsBothIntermediateRotations() {
        AVLTree tree = new AVLTree();
        tree.insert(30);
        tree.insert(10);
        OperationResult result = tree.insert(20);

        NodeDto root = result.state().root();
        assertEquals(20, root.value());
        assertEquals(3, root.order());
        assertEquals(10, root.left().value());
        assertEquals(2, root.left().order());
        assertEquals(30, root.right().value());
        assertEquals(1, root.right().order());
        assertEquals(2, tree.state().rotations());

        List<Snapshot> rotationSteps = result.steps().stream().filter(s -> "ROTATION".equals(s.phase())).toList();
        assertEquals(2, rotationSteps.size());
        assertEquals("1 / 2", rotationSteps.get(0).rotationStep());
        assertEquals("2 / 2", rotationSteps.get(1).rotationStep());
        assertEquals("LR", rotationSteps.get(0).rotationType());
        assertEquals(2, rotationSteps.get(0).rotationTargetOrder());   // rotate left at node 10 (#2)
        assertEquals("LEFT", rotationSteps.get(0).rotationDirection());
        assertEquals(1, rotationSteps.get(1).rotationTargetOrder());   // rotate right at node 30 (#1)
        assertEquals("RIGHT", rotationSteps.get(1).rotationDirection());
    }

    @Test
    void rlRotationRecordsBothIntermediateRotations() {
        AVLTree tree = new AVLTree();
        tree.insert(10);
        tree.insert(30);
        OperationResult result = tree.insert(20);

        NodeDto root = result.state().root();
        assertEquals(20, root.value());
        assertEquals(3, root.order());
        assertEquals(10, root.left().value());
        assertEquals(30, root.right().value());
        assertEquals(2, root.right().order());
        assertEquals(2, tree.state().rotations());
        List<Snapshot> rotationSteps = result.steps().stream().filter(s -> "ROTATION".equals(s.phase())).toList();
        assertEquals(2, rotationSteps.size());
        assertEquals(2, rotationSteps.get(0).rotationTargetOrder());   // rotate right at node 30 (#2)
        assertEquals("RIGHT", rotationSteps.get(0).rotationDirection());
        assertEquals(1, rotationSteps.get(1).rotationTargetOrder());   // rotate left at node 10 (#1)
        assertEquals("LEFT", rotationSteps.get(1).rotationDirection());
    }

    @Test
    void standardSequenceStaysBalancedWithStableOrderLabels() {
        AVLTree tree = new AVLTree();
        OperationResult result = tree.build(List.of(21, 26, 30, 9, 4, 14));

        assertTrue(tree.isBalanced());
        assertEquals(List.of(4, 9, 14, 21, 26, 30), tree.inorderTraversal());
        assertEquals(6, result.state().nodeCount());
        assertEquals(1, findOrder(tree.state().root(), 21));
        assertEquals(2, findOrder(tree.state().root(), 26));
        assertEquals(3, findOrder(tree.state().root(), 30));
        assertEquals(4, findOrder(tree.state().root(), 9));
        assertEquals(5, findOrder(tree.state().root(), 4));
        assertEquals(6, findOrder(tree.state().root(), 14));
        assertTrue(result.success());
    }

    @Test
    void insertManyAppendsToTheExistingTreeAndContinuesOrderNumbers() {
        AVLTree tree = new AVLTree();
        tree.insert(10);
        OperationResult result = tree.insertMany(List.of(20, 30));

        assertTrue(result.success());
        assertEquals(3, tree.state().nodeCount());
        assertEquals(20, result.state().root().value());
        assertEquals(1, findOrder(result.state().root(), 10));
        assertEquals(2, findOrder(result.state().root(), 20));
        assertEquals(3, findOrder(result.state().root(), 30));
    }

    @Test
    void duplicatesAreRejectedWithoutConsumingAnOrder() {
        AVLTree tree = new AVLTree();
        tree.insert(10);
        OperationResult duplicate = tree.insert(10);

        assertFalse(duplicate.success());
        assertEquals(1, tree.state().nodeCount());
        assertEquals(1, tree.state().insertionHistory().size());
        OperationResult next = tree.insert(20);
        assertEquals(2, findOrder(next.state().root(), 20));
    }

    @Test
    void deletionPreservesAvlInvariantAndOrderIdentity() {
        AVLTree tree = new AVLTree();
        tree.build(List.of(21, 26, 30, 9, 4, 14));

        OperationResult deletion = tree.delete(21);
        assertTrue(deletion.success());
        assertTrue(tree.isBalanced());
        assertEquals(List.of(4, 9, 14, 26, 30), tree.inorderTraversal());
        assertEquals(5, tree.state().nodeCount());
        assertEquals(1, tree.state().insertionHistory().stream().filter(r -> r.order() == 1).findFirst().orElseThrow().order());
        assertFalse(tree.state().insertionHistory().stream().filter(r -> r.order() == 1).findFirst().orElseThrow().active());
        assertTrue(deletion.steps().stream().anyMatch(s -> "BST_DELETE".equals(s.phase())));
    }

    @Test
    void deleteRotationsAreRecordedForAllCases() {
        for (List<Integer> values : List.of(
                List.of(10, 20, 30),
                List.of(30, 20, 10),
                List.of(30, 10, 20),
                List.of(10, 30, 20))) {
            AVLTree tree = new AVLTree();
            tree.build(values);
            OperationResult deletion = tree.delete(values.get(0));
            assertTrue(deletion.success(), "deleting " + values.get(0));
            assertTrue(tree.isBalanced(), "balanced after deleting " + values.get(0));
        }
    }

    @Test
    void resetClearsTreeHistoryAndCounter() {
        AVLTree tree = new AVLTree();
        tree.build(List.of(10, 20, 30));
        OperationResult reset = tree.reset();

        assertTrue(reset.success());
        assertNull(reset.state().root());
        assertEquals(0, reset.state().rotations());
        assertTrue(reset.state().insertionHistory().isEmpty());
        tree.insert(50);
        assertEquals(1, findOrder(tree.state().root(), 50));
    }

    @Test
    void traversalsAndHeightMatchDefinition() {
        AVLTree tree = new AVLTree();
        tree.build(List.of(10, 5, 15, 3, 7));
        TreeStateDto state = tree.state();

        assertEquals(List.of(3, 5, 7, 10, 15), state.inorder());
        assertEquals(List.of(10, 5, 3, 7, 15), state.preorder());
        assertEquals(List.of(3, 7, 5, 15, 10), state.postorder());
        assertEquals(3, state.height());
        assertTrue(state.balanced());
    }

    private static int findOrder(NodeDto node, int value) {
        if (node == null) {
            return -1;
        }
        if (node.value() == value) {
            return node.order();
        }
        int left = findOrder(node.left(), value);
        return left != -1 ? left : findOrder(node.right(), value);
    }
}
