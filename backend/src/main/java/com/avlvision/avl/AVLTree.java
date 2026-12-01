package com.avlvision.avl;

import com.avlvision.tree.TreeEngine;
import com.avlvision.tree.TreeType;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * AVL tree engine - the single source of truth for all tree operations.
 *
 * <p>Every operation records a series of deep-copied snapshots. A double rotation records
 * both primitive rotations separately so that LR and RL can be animated step by step.
 * Each node carries a permanent {@code insertionOrder}; rotations move the node object,
 * never its identity.</p>
 */
public class AVLTree implements TreeEngine {

    @Override
    public TreeType type() {
        return TreeType.AVL;
    }

    /** Balance factor definition: BF = height(left) - height(right). */
    public static final class Node {
        int value;
        int insertionOrder;
        int height;
        Node left;
        Node right;

        Node(int value, int insertionOrder) {
            this.value = value;
            this.insertionOrder = insertionOrder;
            this.height = 1;
        }
    }

    private static final class InsertRecord {
        final int order;
        final int value;
        boolean active;

        InsertRecord(int order, int value) {
            this.order = order;
            this.value = value;
            this.active = true;
        }
    }

    private Node root;
    private int insertionCounter;
    private int rotationCount;
    private final List<InsertRecord> insertions = new ArrayList<>();
    private final List<RotationRecordDto> rotations = new ArrayList<>();

    // ------------------------------------------------------------------
    // Public API
    // ------------------------------------------------------------------

    /** Insert a value. Duplicates are rejected without consuming an insertion order. */
    public synchronized OperationResult insert(int value) {
        if (find(value) != null) {
            return failure("Value " + value + " already exists. Duplicates are ignored; no insertion order was assigned.");
        }

        Recorder rec = new Recorder("INSERT");
        rec.snapshot("BEFORE", "BEFORE INSERT",
                "Current tree before inserting " + value + ". First, compare the value with the root to find its BST position.",
                null, null);

        List<Node> path = new ArrayList<>();
        Node cursor = root;
        while (cursor != null) {
            path.add(cursor);
            cursor = value < cursor.value ? cursor.left : cursor.right;
        }

        Node node = new Node(value, ++insertionCounter);
        insertions.add(new InsertRecord(node.insertionOrder, value));
        if (path.isEmpty()) {
            root = node;
        } else {
            Node parent = path.get(path.size() - 1);
            if (value < parent.value) {
                parent.left = node;
            } else {
                parent.right = node;
            }
        }

        rec.insertedOrder = node.insertionOrder;
        rec.highlight(node.insertionOrder);
        rec.snapshot("BST_INSERT", "BST INSERT",
                "Insert " + value + " (#" + node.insertionOrder + ") as a leaf. Compare with each node: smaller values go left, larger values go right.",
                null, null);

        updateHeights(path);
        rec.snapshot("HEIGHTS", "UPDATE HEIGHTS",
                "Update heights bottom-up: height = 1 + max(left height, right height). The new leaf has height 1.",
                null, null);

        Node unbalanced = firstUnbalanced(path);
        rec.snapshot("BALANCE_FACTORS", "CALCULATE BALANCE FACTORS",
                "For every ancestor, BF = height(left) − height(right). " + describeFactors(path)
                        + (unbalanced == null ? " All nodes satisfy |BF| ≤ 1." : " The first violation is node " + unbalanced.value + "."),
                null, null);

        if (unbalanced == null) {
            rec.snapshot("BALANCED", "TREE BALANCED",
                    "Every balance factor is between -1 and +1. No rotation is needed.", null, null);
            return success("Inserted " + value + " (#" + node.insertionOrder + "). Tree is balanced.", rec);
        }

        int balance = balanceFactor(unbalanced);
        int childValue = balance > 0 ? unbalanced.left.value : unbalanced.right.value;
        String type;
        if (balance > 1) {
            type = value < childValue ? "LL" : "LR";
        } else {
            type = value > childValue ? "RR" : "RL";
        }

        rec.unbalancedOrder = unbalanced.insertionOrder;
        rec.highlight(unbalanced.insertionOrder);
        rec.snapshot("UNBALANCED", "UNBALANCE DETECTED: " + type, whyUnbalanced(unbalanced, balance, value, type), type, null);

        Node parent = parentOf(path, unbalanced);
        applyRotation(type, unbalanced, parent, rec, "INSERT", value);

        rec.snapshot("BALANCED", "TREE BALANCED",
                "After the rotation all balance factors are within [-1, +1]. Insertion-order labels stayed attached to their original nodes.",
                type, null);
        return success("Inserted " + value + " (#" + node.insertionOrder + ") with " + type + " rebalancing.", rec);
    }

    /** Delete a value. When two children exist, the in-order successor takes over value AND order. */
    public synchronized OperationResult delete(int value) {
        Node target = find(value);
        if (target == null) {
            return failure("Value " + value + " is not in the tree.");
        }

        Recorder rec = new Recorder("DELETE");
        rec.snapshot("BEFORE", "BEFORE DELETE",
                "Current tree before removing " + value + ". Locate the node with BST comparisons.",
                null, null);
        Node removalParent;
        int removedOrder = target.insertionOrder;

        if (target.left == null || target.right == null) {
            removalParent = parentOf(root, target);
            Node replacement = target.left != null ? target.left : target.right;
            attach(removalParent, target, replacement);
            deactivate(removedOrder);
            rec.snapshot("BST_DELETE", "BST DELETE",
                    "Remove " + value + " (#" + removedOrder + "). It has at most one child, so that child takes its place.",
                    null, null);
        } else {
            // Successor-based deletion: copy the successor's value and its insertion identity.
            Node successorParent = target;
            Node successor = target.right;
            while (successor.left != null) {
                successorParent = successor;
                successor = successor.left;
            }
            target.value = successor.value;
            target.insertionOrder = successor.insertionOrder;
            deactivate(removedOrder);

            Node successorChild = successor.right;
            if (successorParent == target) {
                target.right = successorChild;
            } else {
                successorParent.left = successorChild;
            }
            removalParent = successorParent;
            rec.snapshot("BST_DELETE", "BST DELETE",
                    "Remove " + value + " (#" + removedOrder + "). It has two children: the in-order successor "
                            + successor.value + " (#" + successor.insertionOrder + ") takes its place, carrying its original order label.",
                    null, null);
        }

        recomputeHeights(root);
        rec.snapshot("HEIGHTS", "UPDATE HEIGHTS",
                "Recalculate heights along the path from the removal point back to the root.", null, null);

        List<Node> path = removalParent == null ? List.of() : pathTo(root, removalParent);
        rec.snapshot("BALANCE_FACTORS", "CALCULATE BALANCE FACTORS",
                "Check balance factors from the removal point back to the root: " + describeFactors(path),
                null, null);

        boolean rotated = false;
        for (int i = path.size() - 1; i >= 0; i--) {
            Node node = path.get(i);
            int balance = balanceFactor(node);
            if (balance > 1 || balance < -1) {
                String type = deleteRotationCase(node);
                Node parent = i > 0 ? path.get(i - 1) : null;
                rec.unbalancedOrder = node.insertionOrder;
                rec.highlight(node.insertionOrder);
                applyRotation(type, node, parent, rec, "DELETE", value);
                rotated = true;
            }
        }

        recomputeHeights(root);
        rec.snapshot(rotated ? "ROTATED" : "BALANCED", rotated ? "REBALANCING COMPLETE" : "TREE BALANCED",
                rotated
                        ? "Deletion rebalancing is complete. All balance factors are back in [-1, +1]."
                        : "Deletion did not violate the AVL invariant. All balance factors are within [-1, +1].",
                rotated ? lastRotationType() : null, null);
        return success("Deleted " + value + ". Tree is " + (isBalanced() ? "balanced" : "unbalanced") + ".", rec);
    }

    /** Append several values to the existing tree, one by one, on one animation timeline. */
    public synchronized OperationResult insertMany(List<Integer> values) {
        BatchOutcome batch = insertValues(values);
        List<Snapshot> steps = new ArrayList<>();
        for (Snapshot snapshot : batch.steps()) {
            steps.add(new Snapshot(steps.size(), snapshot.operation(), snapshot.phase(), snapshot.title(),
                    snapshot.explanation(), snapshot.rotationType(), snapshot.rotationStep(),
                    snapshot.rotationTargetOrder(), snapshot.rotationDirection(), snapshot.root(),
                    snapshot.highlightedOrders(), snapshot.insertedOrder(), snapshot.unbalancedOrder(),
                    snapshot.rotationsSoFar()));
        }
        String message = "Inserted " + batch.inserted() + " value(s)" + ignoredSuffix(batch.ignored()) + ".";
        return new OperationResult(true, message, List.copyOf(steps), state());
    }

    /** Reset, then insert the given values one by one into a single animation timeline. */
    public synchronized OperationResult build(List<Integer> values) {
        resetInternal();
        Recorder resetRec = new Recorder("BUILD");
        resetRec.snapshot("RESET", "TREE RESET", "Tree cleared. Starting a fresh AVL tree.", null, null);
        List<Snapshot> all = new ArrayList<>(resetRec.steps);

        if (values == null || values.isEmpty()) {
            return new OperationResult(true, "Tree cleared.", List.copyOf(all), state());
        }

        BatchOutcome batch = insertValues(values);
        for (Snapshot snapshot : batch.steps()) {
            all.add(new Snapshot(all.size(), snapshot.operation(), snapshot.phase(), snapshot.title(),
                    snapshot.explanation(), snapshot.rotationType(), snapshot.rotationStep(),
                    snapshot.rotationTargetOrder(), snapshot.rotationDirection(), snapshot.root(),
                    snapshot.highlightedOrders(), snapshot.insertedOrder(), snapshot.unbalancedOrder(),
                    snapshot.rotationsSoFar()));
        }
        String message = "Built tree from " + batch.inserted() + " value(s)" + ignoredSuffix(batch.ignored()) + ".";
        return new OperationResult(true, message, List.copyOf(all), state());
    }

    private record BatchOutcome(int inserted, int ignored, List<Snapshot> steps) {
    }

    private BatchOutcome insertValues(List<Integer> values) {
        List<Snapshot> all = new ArrayList<>();
        int ignored = 0;
        int inserted = 0;
        for (Integer raw : values) {
            if (raw == null) {
                ignored++;
                continue;
            }
            OperationResult result = insert(raw);
            if (!result.success()) {
                ignored++;
                continue;
            }
            inserted++;
            all.addAll(result.steps());
        }
        return new BatchOutcome(inserted, ignored, all);
    }

    private String ignoredSuffix(int ignored) {
        return ignored > 0 ? "; " + ignored + " duplicate/invalid value(s) ignored" : "";
    }

    /** Clear the tree and all history. */
    public synchronized OperationResult reset() {
        resetInternal();
        Recorder rec = new Recorder("RESET");
        rec.snapshot("RESET", "TREE RESET", "Tree cleared. Insertion orders and rotation history were reset.", null, null);
        return success("Tree reset.", rec);
    }

    /** Live tree information without performing an operation. */
    public synchronized TreeStateDto state() {
        return new TreeStateDto(
                toDto(root),
                countNodes(root),
                height(root),
                root == null ? null : root.value,
                isBalanced(),
                rotationCount,
                inorderTraversal(),
                preorderTraversal(),
                postorderTraversal(),
                insertions.stream().map(r -> new InsertRecordDto(r.order, r.value, r.active)).toList(),
                List.copyOf(rotations)
        );
    }

    // ------------------------------------------------------------------
    // AVL primitives and the four named rotations
    // ------------------------------------------------------------------

    public int getHeight() {
        return height(root);
    }

    public int getHeight(Node node) {
        return height(node);
    }

    public int getBalanceFactor(Node node) {
        return balanceFactor(node);
    }

    public int getBalanceFactor(int value) {
        Node node = find(value);
        return balanceFactor(node);
    }

    private int height(Node node) {
        return node == null ? 0 : node.height;
    }

    private int balanceFactor(Node node) {
        return node == null ? 0 : height(node.left) - height(node.right);
    }

    /**
     * Right rotation (used by the LL case).
     * The left child becomes the new subtree root; the old root becomes its right child.
     * Heights are refreshed bottom-up after the pointers move.
     */
    private Node rotateRight(Node node) {
        Node pivot = node.left;
        if (pivot == null) {
            throw new IllegalStateException("Right rotation requires a left child.");
        }
        node.left = pivot.right;
        pivot.right = node;
        updateHeight(node);
        updateHeight(pivot);
        return pivot;
    }

    /**
     * Left rotation (used by the RR case).
     * The right child becomes the new subtree root; the old root becomes its left child.
     */
    private Node rotateLeft(Node node) {
        Node pivot = node.right;
        if (pivot == null) {
            throw new IllegalStateException("Left rotation requires a right child.");
        }
        node.right = pivot.left;
        pivot.left = node;
        updateHeight(node);
        updateHeight(pivot);
        return pivot;
    }

    /** LL: one right rotation around the unbalanced ancestor. */
    private Node performLLRotation(Node node, Node parent, Recorder rec, int trigger) {
        Node pivot = node.left;
        int balanceAtDetection = balanceFactor(node);
        Node newRoot = rotateRight(node);
        attach(parent, node, newRoot);
        addRotation("LL", node, balanceAtDetection, trigger, "Right rotation: " + pivot.value + " rises, " + node.value + " moves to its right.");
        rec.rotateAt(node.insertionOrder, "RIGHT");
        rec.highlight(pivot.insertionOrder);
        recomputeHeights(root);
        rec.snapshot("ROTATION", "RIGHT ROTATION (LL)",
                "The left subtree is too heavy. A right rotation lifts " + pivot.value + " above " + node.value
                        + ". Node order labels move with their nodes; nothing is renumbered.", "LL", null);
        return newRoot;
    }

    /** RR: one left rotation around the unbalanced ancestor. */
    private Node performRRRotation(Node node, Node parent, Recorder rec, int trigger) {
        Node pivot = node.right;
        int balanceAtDetection = balanceFactor(node);
        Node newRoot = rotateLeft(node);
        attach(parent, node, newRoot);
        addRotation("RR", node, balanceAtDetection, trigger, "Left rotation: " + pivot.value + " rises, " + node.value + " moves to its left.");
        rec.rotateAt(node.insertionOrder, "LEFT");
        rec.highlight(pivot.insertionOrder);
        recomputeHeights(root);
        rec.snapshot("ROTATION", "LEFT ROTATION (RR)",
                "The right subtree is too heavy. A left rotation lifts " + pivot.value + " above " + node.value
                        + ". Insertion-order labels remain attached to the original nodes.", "RR", null);
        return newRoot;
    }

    /** LR: first rotate left at the child, then right at the unbalanced ancestor. */
    private Node performLRRotation(Node node, Node parent, Recorder rec, int trigger) {
        Node child = node.left;
        Node middle = child.right;
        int balanceAtDetection = balanceFactor(node);

        Node newChild = rotateLeft(child);
        attach(node, child, newChild);
        addRotation("LR", node, balanceAtDetection, trigger, "Step 1 - left rotation at " + child.value + ".");
        rec.rotateAt(child.insertionOrder, "LEFT");
        rec.highlight(middle.insertionOrder);
        recomputeHeights(root);
        rec.snapshot("ROTATION", "LEFT ROTATION (LR STEP 1)",
                "The insertion went into the right subtree of the left child. First rotate left at " + child.value
                        + ": " + middle.value + " becomes the new left child of " + node.value + ".", "LR", "1 / 2");

        Node newRoot = rotateRight(node);
        attach(parent, node, newRoot);
        addRotation("LR", node, balanceAtDetection, trigger, "Step 2 - right rotation at " + node.value + ".");
        rec.rotateAt(node.insertionOrder, "RIGHT");
        rec.highlight(middle.insertionOrder);
        recomputeHeights(root);
        rec.snapshot("ROTATION", "RIGHT ROTATION (LR STEP 2)",
                "Now rotate right at " + node.value + ". " + middle.value + " becomes the subtree root with "
                        + child.value + " and " + node.value + " as its children.", "LR", "2 / 2");
        return newRoot;
    }

    /** RL: first rotate right at the child, then left at the unbalanced ancestor. */
    private Node performRLRotation(Node node, Node parent, Recorder rec, int trigger) {
        Node child = node.right;
        Node middle = child.left;
        int balanceAtDetection = balanceFactor(node);

        Node newChild = rotateRight(child);
        attach(node, child, newChild);
        addRotation("RL", node, balanceAtDetection, trigger, "Step 1 - right rotation at " + child.value + ".");
        rec.rotateAt(child.insertionOrder, "RIGHT");
        rec.highlight(middle.insertionOrder);
        recomputeHeights(root);
        rec.snapshot("ROTATION", "RIGHT ROTATION (RL STEP 1)",
                "The insertion went into the left subtree of the right child. First rotate right at " + child.value
                        + ": " + middle.value + " becomes the new right child of " + node.value + ".", "RL", "1 / 2");

        Node newRoot = rotateLeft(node);
        attach(parent, node, newRoot);
        addRotation("RL", node, balanceAtDetection, trigger, "Step 2 - left rotation at " + node.value + ".");
        rec.rotateAt(node.insertionOrder, "LEFT");
        rec.highlight(middle.insertionOrder);
        recomputeHeights(root);
        rec.snapshot("ROTATION", "LEFT ROTATION (RL STEP 2)",
                "Now rotate left at " + node.value + ". " + middle.value + " becomes the subtree root with "
                        + node.value + " and " + child.value + " as its children.", "RL", "2 / 2");
        return newRoot;
    }

    private void applyRotation(String type, Node node, Node parent, Recorder rec, String operation, int trigger) {
        switch (type) {
            case "LL" -> performLLRotation(node, parent, rec, trigger);
            case "RR" -> performRRRotation(node, parent, rec, trigger);
            case "LR" -> performLRRotation(node, parent, rec, trigger);
            case "RL" -> performRLRotation(node, parent, rec, trigger);
            default -> throw new IllegalArgumentException("Unknown rotation: " + type);
        }
    }

    // ------------------------------------------------------------------
    // Traversals and balance checks
    // ------------------------------------------------------------------

    public List<Integer> inorderTraversal() {
        List<Integer> out = new ArrayList<>();
        inorder(root, out);
        return out;
    }

    public List<Integer> preorderTraversal() {
        List<Integer> out = new ArrayList<>();
        preorder(root, out);
        return out;
    }

    public List<Integer> postorderTraversal() {
        List<Integer> out = new ArrayList<>();
        postorder(root, out);
        return out;
    }

    public boolean isBalanced() {
        return balanced(root);
    }

    // ------------------------------------------------------------------
    // Internal helpers
    // ------------------------------------------------------------------

    private String describeFactors(List<Node> path) {
        List<String> parts = new ArrayList<>();
        for (int i = path.size() - 1; i >= 0; i--) {
            Node node = path.get(i);
            parts.add(node.value + " (" + signed(balanceFactor(node)) + ")");
        }
        return parts.isEmpty() ? "Root-only tree has BF 0." : "Ancestors from bottom up: " + String.join(", ", parts) + ".";
    }

    private String whyUnbalanced(Node node, int balance, int insertedValue, String type) {
        String side = balance > 0 ? "left" : "right";
        String caseText = switch (type) {
            case "LL" -> "the insertion occurred in the left subtree of its left child";
            case "RR" -> "the insertion occurred in the right subtree of its right child";
            case "LR" -> "the insertion occurred in the right subtree of its left child";
            case "RL" -> "the insertion occurred in the left subtree of its right child";
            default -> "the insertion made one subtree too heavy";
        };
        return "Node " + node.value + " has balance factor " + signed(balance) + ". The " + side
                + " subtree is too heavy, and " + caseText + ". Case " + type + " requires "
                + switch (type) {
                    case "LL" -> "a right rotation.";
                    case "RR" -> "a left rotation.";
                    case "LR" -> "a left rotation followed by a right rotation.";
                    case "RL" -> "a right rotation followed by a left rotation.";
                    default -> "rebalancing.";
                };
    }

    private String deleteRotationCase(Node node) {
        if (balanceFactor(node) > 1) {
            return balanceFactor(node.left) >= 0 ? "LL" : "LR";
        }
        return balanceFactor(node.right) <= 0 ? "RR" : "RL";
    }

    private String lastRotationType() {
        return rotations.isEmpty() ? null : rotations.get(rotations.size() - 1).type();
    }

    private void addRotation(String type, Node node, int balanceAtDetection, int trigger, String description) {
        rotationCount++;
        rotations.add(new RotationRecordDto(rotationCount, type, lastOperation,
                node.value, node.insertionOrder, balanceAtDetection, trigger, description));
    }

    /** Set by the active Recorder so rotation history knows which operation triggered it. */
    private String lastOperation = "INSERT";

    private void attach(Node parent, Node oldChild, Node newChild) {
        if (parent == null) {
            root = newChild;
        } else if (parent.left == oldChild) {
            parent.left = newChild;
        } else {
            parent.right = newChild;
        }
    }

    private void updateHeight(Node node) {
        if (node != null) {
            node.height = 1 + Math.max(height(node.left), height(node.right));
        }
    }

    private void recomputeHeights(Node node) {
        if (node == null) {
            return;
        }
        recomputeHeights(node.left);
        recomputeHeights(node.right);
        updateHeight(node);
    }

    private void updateHeights(List<Node> path) {
        for (int i = path.size() - 1; i >= 0; i--) {
            updateHeight(path.get(i));
        }
    }

    private Node firstUnbalanced(List<Node> path) {
        for (int i = path.size() - 1; i >= 0; i--) {
            if (Math.abs(balanceFactor(path.get(i))) > 1) {
                return path.get(i);
            }
        }
        return null;
    }

    private Node parentOf(List<Node> path, Node node) {
        int index = path.indexOf(node);
        return index > 0 ? path.get(index - 1) : null;
    }

    private Node parentOf(Node treeRoot, Node node) {
        if (treeRoot == node) {
            return null;
        }
        Node cursor = treeRoot;
        while (cursor != null) {
            if ((cursor.left != null && cursor.left == node) || (cursor.right != null && cursor.right == node)) {
                return cursor;
            }
            cursor = node.value < cursor.value ? cursor.left : cursor.right;
        }
        return null;
    }

    private List<Node> pathTo(Node treeRoot, Node target) {
        List<Node> path = new ArrayList<>();
        Node cursor = treeRoot;
        while (cursor != null && cursor != target) {
            path.add(cursor);
            cursor = target.value < cursor.value ? cursor.left : cursor.right;
        }
        return path;
    }

    private Node find(int value) {
        Node cursor = root;
        while (cursor != null) {
            if (value == cursor.value) {
                return cursor;
            }
            cursor = value < cursor.value ? cursor.left : cursor.right;
        }
        return null;
    }

    private void deactivate(int order) {
        for (InsertRecord record : insertions) {
            if (record.order == order) {
                record.active = false;
            }
        }
    }

    private boolean balanced(Node node) {
        if (node == null) {
            return true;
        }
        if (Math.abs(balanceFactor(node)) > 1) {
            return false;
        }
        return balanced(node.left) && balanced(node.right);
    }

    private NodeDto toDto(Node node) {
        if (node == null) {
            return null;
        }
        return new NodeDto(node.value, node.insertionOrder, node.height, balanceFactor(node),
                toDto(node.left), toDto(node.right));
    }

    private int countNodes(Node node) {
        return node == null ? 0 : 1 + countNodes(node.left) + countNodes(node.right);
    }

    private void inorder(Node node, List<Integer> out) {
        if (node == null) return;
        inorder(node.left, out);
        out.add(node.value);
        inorder(node.right, out);
    }

    private void preorder(Node node, List<Integer> out) {
        if (node == null) return;
        out.add(node.value);
        preorder(node.left, out);
        preorder(node.right, out);
    }

    private void postorder(Node node, List<Integer> out) {
        if (node == null) return;
        postorder(node.left, out);
        postorder(node.right, out);
        out.add(node.value);
    }

    private String signed(int value) {
        return value > 0 ? "+" + value : String.valueOf(value);
    }

    private void resetInternal() {
        root = null;
        insertionCounter = 0;
        rotationCount = 0;
        insertions.clear();
        rotations.clear();
    }

    private OperationResult success(String message, Recorder rec) {
        return new OperationResult(true, message, List.copyOf(rec.steps), state());
    }

    private OperationResult failure(String message) {
        return new OperationResult(false, message, List.of(), state());
    }

    /** Collects snapshots and highlight sets for one operation. */
    private final class Recorder {
        final String operation;
        final List<Snapshot> steps = new ArrayList<>();
        final Set<Integer> highlights = new LinkedHashSet<>();
        Integer insertedOrder;
        Integer unbalancedOrder;
        Integer rotationTargetOrder;
        String rotationDirection;

        Recorder(String operation) {
            this.operation = operation;
            lastOperation = operation;
        }

        void highlight(int order) {
            highlights.add(order);
        }

        /** Records the exact node and direction for the primitive rotation in the next snapshot. */
        void rotateAt(int order, String direction) {
            rotationTargetOrder = order;
            rotationDirection = direction;
            highlight(order);
        }

        void snapshot(String phase, String title, String explanation, String rotationType, String rotationStep) {
            recomputeHeights(root);
            steps.add(new Snapshot(steps.size(), operation, phase, title, explanation, rotationType, rotationStep,
                    rotationTargetOrder, rotationDirection, toDto(root), List.copyOf(highlights),
                    insertedOrder, unbalancedOrder, rotationCount));
            highlights.clear();
            rotationTargetOrder = null;
            rotationDirection = null;
        }
    }
}
