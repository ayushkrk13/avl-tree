package com.avlvision.tree;

import com.avlvision.avl.NodeDto;
import com.avlvision.avl.OperationResult;
import com.avlvision.avl.TreeStateDto;

import java.util.ArrayList;
import java.util.List;

/**
 * Standard unbalanced Binary Search Tree (BST) engine.
 * Preserves the BST ordering property without performing rotations, so skewed inputs stay skewed.
 */
public class BinarySearchTree extends AbstractTreeEngine {

    private static final class Node {
        int value;
        int insertionOrder;
        int height = 1;
        Node left;
        Node right;

        Node(int value, int insertionOrder) {
            this.value = value;
            this.insertionOrder = insertionOrder;
        }
    }

    private Node root;

    @Override
    public TreeType type() {
        return TreeType.BST;
    }

    @Override
    public synchronized OperationResult insert(int value) {
        if (find(value) != null) {
            return failure("Value " + value + " already exists. Duplicates are ignored in this BST.");
        }

        SnapshotRecorder rec = new SnapshotRecorder("INSERT");
        rec.snapshot("BEFORE", "BEFORE BST INSERT",
                "Compare " + value + " down the tree: smaller values go left, larger values go right.",
                null, null);

        List<Node> path = new ArrayList<>();
        Node cursor = root;
        while (cursor != null) {
            path.add(cursor);
            cursor = value < cursor.value ? cursor.left : cursor.right;
        }

        int order = nextInsertionOrder(value);
        Node node = new Node(value, order);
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

        recomputeHeights(root);
        rec.insertedOrder = order;
        rec.highlightOrder(order);
        rec.highlightNode(order);
        rec.snapshot("BST_INSERT", "BST LEAF INSERT",
                "Placed " + value + " (#" + order + ") as a leaf after " + path.size() + " comparison(s). BST never rotates.",
                null, null);

        Node skewed = deepestSkewed(path);
        if (skewed != null) {
            rec.unbalancedOrder = skewed.insertionOrder;
            rec.highlightOrder(skewed.insertionOrder);
            rec.highlightNode(skewed.insertionOrder);
            rec.snapshot("SKEWED", "NO REBALANCING (SKEWED)",
                    "Node " + skewed.value + " has |BF| = " + Math.abs(balanceFactor(skewed))
                            + " > 1, but a plain BST keeps this shape without rotating.",
                    null, null);
        } else {
            rec.snapshot("BALANCED", "BST INSERT COMPLETE",
                    "BST invariant holds (left < parent < right). Current heights happen to stay within |BF| ≤ 1.",
                    null, null);
        }

        return success("Inserted " + value + " (#" + order + ") into BST.", rec);
    }

    @Override
    public synchronized OperationResult delete(int value) {
        Node target = find(value);
        if (target == null) {
            return failure("Value " + value + " is not in the BST.");
        }

        SnapshotRecorder rec = new SnapshotRecorder("DELETE");
        rec.snapshot("BEFORE", "BEFORE BST DELETE",
                "Locate " + value + " in the BST and replace it using standard 0/1/2-child rules.",
                null, null);

        int removedOrder = target.insertionOrder;
        if (target.left == null || target.right == null) {
            Node parent = parentOf(target);
            Node replacement = target.left != null ? target.left : target.right;
            if (parent == null) {
                root = replacement;
            } else if (parent.left == target) {
                parent.left = replacement;
            } else {
                parent.right = replacement;
            }
            deactivateOrder(removedOrder);
            recomputeHeights(root);
            rec.snapshot("BST_DELETE", "BST DELETE",
                    "Removed " + value + " (#" + removedOrder + ") and promoted its single child (if any).",
                    null, null);
        } else {
            Node succParent = target;
            Node succ = target.right;
            while (succ.left != null) {
                succParent = succ;
                succ = succ.left;
            }
            target.value = succ.value;
            target.insertionOrder = succ.insertionOrder;
            deactivateOrder(removedOrder);
            if (succParent == target) {
                target.right = succ.right;
            } else {
                succParent.left = succ.right;
            }
            recomputeHeights(root);
            rec.highlightOrder(target.insertionOrder);
            rec.highlightNode(target.insertionOrder);
            rec.snapshot("BST_DELETE", "BST DELETE (SUCCESSOR)",
                    "Removed " + value + " (#" + removedOrder + "). In-order successor " + target.value
                            + " (#" + target.insertionOrder + ") replaced it.",
                    null, null);
        }

        rec.snapshot("BALANCED", "BST DELETE COMPLETE",
                "BST ordering preserved. No rotations were performed.", null, null);
        return success("Deleted " + value + " from BST.", rec);
    }

    @Override
    public synchronized TreeStateDto state() {
        List<Integer> in = new ArrayList<>();
        List<Integer> pre = new ArrayList<>();
        List<Integer> post = new ArrayList<>();
        inorder(root, in);
        preorder(root, pre);
        postorder(root, post);
        boolean heightBalanced = isHeightBalanced(root);
        return new TreeStateDto(
                toDto(root),
                countNodes(root),
                height(root),
                root == null ? null : root.value,
                heightBalanced,
                0,
                in,
                pre,
                post,
                insertHistoryDtos(),
                rebalanceHistoryDtos(),
                type().name(),
                "BST INVARIANT",
                heightBalanced ? "ORDER VALID (EVEN)" : "ORDER VALID (SKEWED)"
        );
    }

    @Override
    protected void resetInternal() {
        root = null;
        resetSharedState();
    }

    @Override
    protected NodeDto snapshotRoot() {
        return toDto(root);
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

    private Node parentOf(Node target) {
        Node parent = null;
        Node cursor = root;
        while (cursor != null && cursor != target) {
            parent = cursor;
            cursor = target.value < cursor.value ? cursor.left : cursor.right;
        }
        return parent;
    }

    private Node deepestSkewed(List<Node> path) {
        for (int i = path.size() - 1; i >= 0; i--) {
            if (Math.abs(balanceFactor(path.get(i))) > 1) {
                return path.get(i);
            }
        }
        return null;
    }

    private int height(Node node) {
        return node == null ? 0 : node.height;
    }

    private int balanceFactor(Node node) {
        return node == null ? 0 : height(node.left) - height(node.right);
    }

    private void recomputeHeights(Node node) {
        if (node == null) return;
        recomputeHeights(node.left);
        recomputeHeights(node.right);
        node.height = 1 + Math.max(height(node.left), height(node.right));
    }

    private boolean isHeightBalanced(Node node) {
        if (node == null) return true;
        return Math.abs(balanceFactor(node)) <= 1 && isHeightBalanced(node.left) && isHeightBalanced(node.right);
    }

    private int countNodes(Node node) {
        return node == null ? 0 : 1 + countNodes(node.left) + countNodes(node.right);
    }

    private NodeDto toDto(Node node) {
        if (node == null) return null;
        return new NodeDto(node.value, node.insertionOrder, node.height, balanceFactor(node),
                toDto(node.left), toDto(node.right));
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
}
