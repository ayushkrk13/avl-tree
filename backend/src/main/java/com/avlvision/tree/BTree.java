package com.avlvision.tree;

import com.avlvision.avl.NodeDto;
import com.avlvision.avl.OperationResult;
import com.avlvision.avl.TreeStateDto;

import java.util.ArrayList;
import java.util.List;

/**
 * B-Tree (Order 3 / 2-3 Tree) engine.
 * Every node holds at most 2 keys (3 children) and all leaves sit at the same depth.
 */
public class BTree extends AbstractTreeEngine {

    private static final int MAX_KEYS = 2;
    private static final int MIN_KEYS = 1;

    private static final class BNode {
        final int id;
        final List<Integer> keys = new ArrayList<>();
        final List<Integer> keyOrders = new ArrayList<>();
        final List<BNode> children = new ArrayList<>();

        BNode(int id) {
            this.id = id;
        }

        boolean isLeaf() {
            return children.isEmpty();
        }
    }

    private BNode root;
    private int nodeIdCounter;

    @Override
    public TreeType type() {
        return TreeType.B_TREE;
    }

    @Override
    public synchronized OperationResult insert(int value) {
        if (contains(root, value)) {
            return failure("Value " + value + " already exists in the B-Tree.");
        }

        SnapshotRecorder rec = new SnapshotRecorder("INSERT");
        rec.snapshot("BEFORE", "BEFORE B-TREE INSERT",
                "Locate the target leaf for " + value + " (Order 3: max 2 keys per node).",
                null, null);

        int order = nextInsertionOrder(value);
        rec.insertedOrder = order;

        if (root == null) {
            root = new BNode(++nodeIdCounter);
            root.keys.add(value);
            root.keyOrders.add(order);
            rec.highlightOrder(order);
            rec.highlightNode(root.id);
            rec.snapshot("BTREE_INSERT", "CREATE ROOT NODE",
                    "Inserted " + value + " (#" + order + ") into a new root node.",
                    null, null);
            rec.snapshot("BALANCED", "B-TREE BALANCED",
                    "All leaves are at depth 1 and every node has at most 2 keys.",
                    null, null);
            return success("Inserted " + value + " (#" + order + ") into B-Tree.", rec);
        }

        List<BNode> path = new ArrayList<>();
        List<Integer> childIndices = new ArrayList<>();
        BNode cur = root;
        while (!cur.isLeaf()) {
            int idx = childIndexFor(cur.keys, value);
            path.add(cur);
            childIndices.add(idx);
            cur = cur.children.get(idx);
        }

        int insertPos = childIndexFor(cur.keys, value);
        cur.keys.add(insertPos, value);
        cur.keyOrders.add(insertPos, order);
        rec.highlightOrder(order);
        rec.highlightNode(cur.id);

        if (cur.keys.size() <= MAX_KEYS) {
            rec.snapshot("BTREE_INSERT", "INSERT INTO LEAF",
                    "Inserted " + value + " (#" + order + ") into leaf " + cur.keys + " (no overflow).",
                    null, null);
            rec.snapshot("BALANCED", "B-TREE BALANCED",
                    "Every node satisfies 1 ≤ keys ≤ 2 and all leaves stay at the same depth.",
                    null, null);
            return success("Inserted " + value + " (#" + order + ") into B-Tree.", rec);
        }

        rec.unbalancedOrder = cur.id;
        rec.snapshot("UNBALANCED", "NODE OVERFLOW (3 KEYS)",
                "Leaf temporarily holds 3 keys " + cur.keys + " (max is 2). Promote median key "
                        + cur.keys.get(1) + " upward and split.",
                "SPLIT", null);

        while (cur.keys.size() > MAX_KEYS) {
            int promotedKey = cur.keys.get(1);
            int promotedOrder = cur.keyOrders.get(1);

            BNode right = new BNode(++nodeIdCounter);
            right.keys.add(cur.keys.get(2));
            right.keyOrders.add(cur.keyOrders.get(2));
            if (!cur.isLeaf()) {
                right.children.add(cur.children.get(2));
                right.children.add(cur.children.get(3));
            }

            int leftKey = cur.keys.get(0);
            int leftOrder = cur.keyOrders.get(0);
            cur.keys.clear();
            cur.keyOrders.clear();
            cur.keys.add(leftKey);
            cur.keyOrders.add(leftOrder);
            if (!cur.isLeaf()) {
                BNode c0 = cur.children.get(0);
                BNode c1 = cur.children.get(1);
                cur.children.clear();
                cur.children.add(c0);
                cur.children.add(c1);
            }

            if (path.isEmpty()) {
                BNode newRoot = new BNode(++nodeIdCounter);
                newRoot.keys.add(promotedKey);
                newRoot.keyOrders.add(promotedOrder);
                newRoot.children.add(cur);
                newRoot.children.add(right);
                root = newRoot;

                addRebalanceRecord("SPLIT", "INSERT", promotedKey, promotedOrder, 0, value,
                        "Root split: promoted " + promotedKey + " into a new root.");
                rec.highlightOrder(promotedOrder);
                rec.highlightNode(newRoot.id);
                rec.highlightNode(cur.id);
                rec.highlightNode(right.id);
                rec.snapshot("ROTATION", "ROOT SPLIT & PROMOTION",
                        "Promoted median " + promotedKey + " to a new root; split children into "
                                + cur.keys + " and " + right.keys + ".",
                        "SPLIT", null);
                break;
            }

            BNode parent = path.remove(path.size() - 1);
            int idx = childIndices.remove(childIndices.size() - 1);
            parent.keys.add(idx, promotedKey);
            parent.keyOrders.add(idx, promotedOrder);
            parent.children.add(idx + 1, right);

            addRebalanceRecord("SPLIT", "INSERT", promotedKey, promotedOrder, 0, value,
                    "Node split: promoted " + promotedKey + " into parent " + parent.keys + ".");
            rec.highlightOrder(promotedOrder);
            rec.highlightNode(parent.id);
            rec.highlightNode(cur.id);
            rec.highlightNode(right.id);
            rec.snapshot("ROTATION", "SPLIT & PROMOTE MEDIAN",
                    "Promoted " + promotedKey + " into parent; left node keeps " + cur.keys
                            + " and right node holds " + right.keys + ".",
                    "SPLIT", null);

            cur = parent;
        }

        rec.snapshot("BALANCED", "B-TREE BALANCED",
                "B-Tree invariants restored: every node has 1–2 keys and all leaves share depth " + height(root) + ".",
                null, null);
        return success("Inserted " + value + " (#" + order + ") into B-Tree.", rec);
    }

    @Override
    public synchronized OperationResult delete(int value) {
        if (root == null) {
            return failure("Value " + value + " is not in the B-Tree.");
        }

        List<BNode> path = new ArrayList<>();
        List<Integer> childIndices = new ArrayList<>();
        BNode target = root;
        int foundIdx = -1;

        while (target != null) {
            int i = 0;
            while (i < target.keys.size() && value > target.keys.get(i)) {
                i++;
            }
            if (i < target.keys.size() && target.keys.get(i) == value) {
                foundIdx = i;
                break;
            }
            if (target.isLeaf()) {
                target = null;
                break;
            }
            path.add(target);
            childIndices.add(i);
            target = target.children.get(i);
        }

        if (target == null || foundIdx == -1) {
            return failure("Value " + value + " is not in the B-Tree.");
        }

        SnapshotRecorder rec = new SnapshotRecorder("DELETE");
        rec.snapshot("BEFORE", "BEFORE B-TREE DELETE",
                "Locate " + value + " and maintain at least 1 key per non-root node.",
                null, null);

        int removedOrder = target.keyOrders.get(foundIdx);
        BNode cur;
        if (!target.isLeaf()) {
            path.add(target);
            childIndices.add(foundIdx);
            BNode pred = target.children.get(foundIdx);
            while (!pred.isLeaf()) {
                int lastChild = pred.children.size() - 1;
                path.add(pred);
                childIndices.add(lastChild);
                pred = pred.children.get(lastChild);
            }
            int lastKeyIdx = pred.keys.size() - 1;
            int predVal = pred.keys.remove(lastKeyIdx);
            int predOrder = pred.keyOrders.remove(lastKeyIdx);
            target.keys.set(foundIdx, predVal);
            target.keyOrders.set(foundIdx, predOrder);
            deactivateOrder(removedOrder);

            rec.highlightNode(target.id);
            rec.highlightNode(pred.id);
            rec.highlightOrder(predOrder);
            rec.snapshot("BST_DELETE", "REPLACE WITH PREDECESSOR",
                    "Replaced internal key " + value + " with predecessor " + predVal + " from leaf.",
                    null, null);
            cur = pred;
        } else {
            target.keys.remove(foundIdx);
            target.keyOrders.remove(foundIdx);
            deactivateOrder(removedOrder);
            rec.highlightNode(target.id);
            rec.snapshot("BST_DELETE", "REMOVE FROM LEAF",
                    "Removed " + value + " (#" + removedOrder + ") from leaf.",
                    null, null);
            cur = target;
        }

        while (cur != root && cur.keys.size() < MIN_KEYS) {
            BNode parent = path.remove(path.size() - 1);
            int idx = childIndices.remove(childIndices.size() - 1);
            BNode leftSib = idx > 0 ? parent.children.get(idx - 1) : null;
            BNode rightSib = idx + 1 < parent.children.size() ? parent.children.get(idx + 1) : null;

            if (leftSib != null && leftSib.keys.size() > MIN_KEYS) {
                int sepKey = parent.keys.get(idx - 1);
                int sepOrder = parent.keyOrders.get(idx - 1);
                cur.keys.add(0, sepKey);
                cur.keyOrders.add(0, sepOrder);

                int borrowIdx = leftSib.keys.size() - 1;
                parent.keys.set(idx - 1, leftSib.keys.remove(borrowIdx));
                parent.keyOrders.set(idx - 1, leftSib.keyOrders.remove(borrowIdx));
                if (!leftSib.isLeaf()) {
                    cur.children.add(0, leftSib.children.remove(leftSib.children.size() - 1));
                }

                addRebalanceRecord("BORROW", "DELETE", sepKey, sepOrder, 0, value,
                        "Borrowed from left sibling via parent separator " + sepKey + ".");
                rec.highlightNode(parent.id);
                rec.highlightNode(cur.id);
                rec.highlightNode(leftSib.id);
                rec.snapshot("ROTATION", "BORROW FROM LEFT SIBLING",
                        "Pulled separator " + sepKey + " down and rotated left sibling's largest key up.",
                        "BORROW", null);
            } else if (rightSib != null && rightSib.keys.size() > MIN_KEYS) {
                int sepKey = parent.keys.get(idx);
                int sepOrder = parent.keyOrders.get(idx);
                cur.keys.add(sepKey);
                cur.keyOrders.add(sepOrder);

                parent.keys.set(idx, rightSib.keys.remove(0));
                parent.keyOrders.set(idx, rightSib.keyOrders.remove(0));
                if (!rightSib.isLeaf()) {
                    cur.children.add(rightSib.children.remove(0));
                }

                addRebalanceRecord("BORROW", "DELETE", sepKey, sepOrder, 0, value,
                        "Borrowed from right sibling via parent separator " + sepKey + ".");
                rec.highlightNode(parent.id);
                rec.highlightNode(cur.id);
                rec.highlightNode(rightSib.id);
                rec.snapshot("ROTATION", "BORROW FROM RIGHT SIBLING",
                        "Pulled separator " + sepKey + " down and rotated right sibling's smallest key up.",
                        "BORROW", null);
            } else if (leftSib != null) {
                int sepKey = parent.keys.remove(idx - 1);
                int sepOrder = parent.keyOrders.remove(idx - 1);
                leftSib.keys.add(sepKey);
                leftSib.keyOrders.add(sepOrder);
                leftSib.keys.addAll(cur.keys);
                leftSib.keyOrders.addAll(cur.keyOrders);
                leftSib.children.addAll(cur.children);
                parent.children.remove(idx);

                addRebalanceRecord("MERGE", "DELETE", sepKey, sepOrder, 0, value,
                        "Merged node with left sibling and parent separator " + sepKey + ".");
                rec.highlightNode(leftSib.id);
                rec.highlightNode(parent.id);
                rec.snapshot("ROTATION", "MERGE WITH LEFT SIBLING",
                        "Pulled separator " + sepKey + " down to merge into " + leftSib.keys + ".",
                        "MERGE", null);
                if (parent == root && parent.keys.isEmpty()) {
                    root = leftSib;
                    break;
                }
                cur = parent;
            } else if (rightSib != null) {
                int sepKey = parent.keys.remove(idx);
                int sepOrder = parent.keyOrders.remove(idx);
                cur.keys.add(sepKey);
                cur.keyOrders.add(sepOrder);
                cur.keys.addAll(rightSib.keys);
                cur.keyOrders.addAll(rightSib.keyOrders);
                cur.children.addAll(rightSib.children);
                parent.children.remove(idx + 1);

                addRebalanceRecord("MERGE", "DELETE", sepKey, sepOrder, 0, value,
                        "Merged node with right sibling and parent separator " + sepKey + ".");
                rec.highlightNode(cur.id);
                rec.highlightNode(parent.id);
                rec.snapshot("ROTATION", "MERGE WITH RIGHT SIBLING",
                        "Pulled separator " + sepKey + " down to merge into " + cur.keys + ".",
                        "MERGE", null);
                if (parent == root && parent.keys.isEmpty()) {
                    root = cur;
                    break;
                }
                cur = parent;
            }
        }

        if (root != null && root.keys.isEmpty() && root.isLeaf()) {
            root = null;
        }

        rec.snapshot("BALANCED", "B-TREE DELETE COMPLETE",
                "Every remaining node satisfies B-Tree key bounds and uniform leaf depth.",
                null, null);
        return success("Deleted " + value + " from B-Tree.", rec);
    }

    @Override
    public synchronized TreeStateDto state() {
        List<Integer> in = new ArrayList<>();
        List<Integer> pre = new ArrayList<>();
        List<Integer> post = new ArrayList<>();
        inorder(root, in);
        preorder(root, pre);
        postorder(root, post);
        boolean valid = isValidBTree();
        return new TreeStateDto(
                toDto(root),
                countKeys(root),
                height(root),
                root == null || root.keys.isEmpty() ? null : root.keys.get(0),
                valid,
                rebalanceCount,
                in,
                pre,
                post,
                insertHistoryDtos(),
                rebalanceHistoryDtos(),
                type().name(),
                "B-TREE INVARIANT (M=3)",
                valid ? "VALID · ORDER 3" : "VIOLATION"
        );
    }

    public boolean isValidBTree() {
        if (root == null) return true;
        Integer leafDepth = checkNode(root, 0, null);
        return leafDepth != null && leafDepth >= 0;
    }

    private Integer checkNode(BNode node, int depth, Integer expectedLeafDepth) {
        if (node != root && (node.keys.size() < MIN_KEYS || node.keys.size() > MAX_KEYS)) {
            return -1;
        }
        if (node == root && node.keys.size() > MAX_KEYS) {
            return -1;
        }
        for (int i = 1; i < node.keys.size(); i++) {
            if (node.keys.get(i - 1) >= node.keys.get(i)) {
                return -1;
            }
        }
        if (node.isLeaf()) {
            return expectedLeafDepth == null || expectedLeafDepth == depth ? depth : -1;
        }
        if (node.children.size() != node.keys.size() + 1) {
            return -1;
        }
        Integer expected = expectedLeafDepth;
        for (BNode child : node.children) {
            int childDepth = checkNode(child, depth + 1, expected);
            if (childDepth == -1) return -1;
            expected = childDepth;
        }
        return expected;
    }

    @Override
    protected void resetInternal() {
        root = null;
        nodeIdCounter = 0;
        resetSharedState();
    }

    @Override
    protected NodeDto snapshotRoot() {
        return toDto(root);
    }

    private boolean contains(BNode node, int value) {
        BNode cur = node;
        while (cur != null) {
            int i = 0;
            while (i < cur.keys.size() && value > cur.keys.get(i)) {
                i++;
            }
            if (i < cur.keys.size() && cur.keys.get(i) == value) {
                return true;
            }
            if (cur.isLeaf()) {
                return false;
            }
            cur = cur.children.get(i);
        }
        return false;
    }

    private int childIndexFor(List<Integer> keys, int value) {
        int i = 0;
        while (i < keys.size() && value > keys.get(i)) {
            i++;
        }
        return i;
    }

    private int height(BNode node) {
        int h = 0;
        BNode cur = node;
        while (cur != null) {
            h++;
            cur = cur.isLeaf() ? null : cur.children.get(0);
        }
        return h;
    }

    private int countKeys(BNode node) {
        if (node == null) return 0;
        int total = node.keys.size();
        for (BNode child : node.children) {
            total += countKeys(child);
        }
        return total;
    }

    private NodeDto toDto(BNode node) {
        if (node == null) return null;
        List<NodeDto> childDtos = node.children.stream().map(this::toDto).toList();
        int primaryVal = node.keys.isEmpty() ? 0 : node.keys.get(0);
        int primaryOrd = node.keyOrders.isEmpty() ? node.id : node.keyOrders.get(0);
        return new NodeDto(
                primaryVal,
                primaryOrd,
                height(node),
                0,
                null,
                null,
                node.id,
                List.copyOf(node.keys),
                List.copyOf(node.keyOrders),
                childDtos,
                null,
                node.isLeaf(),
                null
        );
    }

    private void inorder(BNode node, List<Integer> out) {
        if (node == null) return;
        for (int i = 0; i < node.keys.size(); i++) {
            if (!node.isLeaf()) {
                inorder(node.children.get(i), out);
            }
            out.add(node.keys.get(i));
        }
        if (!node.isLeaf()) {
            inorder(node.children.get(node.keys.size()), out);
        }
    }

    private void preorder(BNode node, List<Integer> out) {
        if (node == null) return;
        out.addAll(node.keys);
        for (BNode child : node.children) {
            preorder(child, out);
        }
    }

    private void postorder(BNode node, List<Integer> out) {
        if (node == null) return;
        for (BNode child : node.children) {
            postorder(child, out);
        }
        out.addAll(node.keys);
    }
}
