package com.avlvision.tree;

import com.avlvision.avl.NodeDto;
import com.avlvision.avl.OperationResult;
import com.avlvision.avl.TreeStateDto;

import java.util.ArrayList;
import java.util.List;

/**
 * B+ Tree (Order 3) engine.
 * Internal nodes store separator/routing keys only; all data keys live in linked leaf nodes.
 */
public class BPlusTree extends AbstractTreeEngine {

    private static final int MAX_KEYS = 2;
    private static final int MIN_KEYS = 1;

    private static final class BPlusNode {
        final int id;
        final boolean leaf;
        final List<Integer> keys = new ArrayList<>();
        final List<Integer> keyOrders = new ArrayList<>();
        final List<BPlusNode> children = new ArrayList<>();
        BPlusNode next;

        BPlusNode(int id, boolean leaf) {
            this.id = id;
            this.leaf = leaf;
        }
    }

    private BPlusNode root;
    private int nodeIdCounter;

    @Override
    public TreeType type() {
        return TreeType.B_PLUS;
    }

    @Override
    public synchronized OperationResult insert(int value) {
        if (containsInLeaves(value)) {
            return failure("Value " + value + " already exists in the B+ Tree.");
        }

        SnapshotRecorder rec = new SnapshotRecorder("INSERT");
        rec.snapshot("BEFORE", "BEFORE B+ TREE INSERT",
                "Route " + value + " down internal separators into its sorted leaf block (Order 3: max 2 keys).",
                null, null);

        int order = nextInsertionOrder(value);
        rec.insertedOrder = order;

        if (root == null) {
            root = new BPlusNode(++nodeIdCounter, true);
            root.keys.add(value);
            root.keyOrders.add(order);
            rec.highlightOrder(order);
            rec.highlightNode(root.id);
            rec.snapshot("BTREE_INSERT", "CREATE LEAF ROOT",
                    "Inserted " + value + " (#" + order + ") into the initial leaf node.",
                    null, null);
            rec.snapshot("BALANCED", "B+ TREE BALANCED",
                    "All data keys live in leaf nodes.",
                    null, null);
            return success("Inserted " + value + " (#" + order + ") into B+ Tree.", rec);
        }

        List<BPlusNode> path = new ArrayList<>();
        List<Integer> childIndices = new ArrayList<>();
        BPlusNode cur = root;
        while (!cur.leaf) {
            int idx = routingChildIndex(cur.keys, value);
            path.add(cur);
            childIndices.add(idx);
            cur = cur.children.get(idx);
        }

        int pos = insertPos(cur.keys, value);
        cur.keys.add(pos, value);
        cur.keyOrders.add(pos, order);
        rec.highlightOrder(order);
        rec.highlightNode(cur.id);

        if (cur.keys.size() <= MAX_KEYS) {
            rec.snapshot("BTREE_INSERT", "INSERT INTO LEAF",
                    "Inserted " + value + " (#" + order + ") into leaf " + cur.keys + " without splitting.",
                    null, null);
            rec.snapshot("BALANCED", "B+ TREE BALANCED",
                    "All data keys sit in linked leaves and all routing separators remain valid.",
                    null, null);
            return success("Inserted " + value + " (#" + order + ") into B+ Tree.", rec);
        }

        rec.unbalancedOrder = cur.id;
        rec.snapshot("UNBALANCED", "LEAF OVERFLOW (3 KEYS)",
                "Leaf holds 3 keys " + cur.keys + " (max is 2). Split leaf and COPY separator "
                        + cur.keys.get(1) + " up to parent.",
                "SPLIT", null);

        // Leaf split: right leaf keeps median so all data stays in leaves; copy separator upward.
        BPlusNode rightLeaf = new BPlusNode(++nodeIdCounter, true);
        rightLeaf.keys.add(cur.keys.get(1));
        rightLeaf.keys.add(cur.keys.get(2));
        rightLeaf.keyOrders.add(cur.keyOrders.get(1));
        rightLeaf.keyOrders.add(cur.keyOrders.get(2));
        rightLeaf.next = cur.next;
        cur.next = rightLeaf;

        int leftKey = cur.keys.get(0);
        int leftOrder = cur.keyOrders.get(0);
        cur.keys.clear();
        cur.keyOrders.clear();
        cur.keys.add(leftKey);
        cur.keyOrders.add(leftOrder);

        int separator = rightLeaf.keys.get(0);
        if (path.isEmpty()) {
            BPlusNode newRoot = new BPlusNode(++nodeIdCounter, false);
            newRoot.keys.add(separator);
            newRoot.keyOrders.add(-1);
            newRoot.children.add(cur);
            newRoot.children.add(rightLeaf);
            root = newRoot;

            addRebalanceRecord("SPLIT", "INSERT", separator, order, 0, value,
                    "Leaf split: copied " + separator + " into new internal root; linked leaves.");
            rec.highlightNode(newRoot.id);
            rec.highlightNode(cur.id);
            rec.highlightNode(rightLeaf.id);
            rec.snapshot("ROTATION", "LEAF SPLIT + COPY SEPARATOR",
                    "Split leaf into " + cur.keys + " → " + rightLeaf.keys + " and COPIED " + separator
                            + " up as an internal routing key.",
                    "SPLIT", null);
            rec.snapshot("BALANCED", "B+ TREE BALANCED",
                    "Data stays in linked leaves; internal node only routes searches.",
                    null, null);
            return success("Inserted " + value + " (#" + order + ") into B+ Tree.", rec);
        }

        BPlusNode parent = path.remove(path.size() - 1);
        int idx = childIndices.remove(childIndices.size() - 1);
        parent.keys.add(idx, separator);
        parent.keyOrders.add(idx, -1);
        parent.children.add(idx + 1, rightLeaf);

        addRebalanceRecord("SPLIT", "INSERT", separator, order, 0, value,
                "Leaf split: copied separator " + separator + " up to parent.");
        rec.highlightNode(parent.id);
        rec.highlightNode(cur.id);
        rec.highlightNode(rightLeaf.id);
        rec.snapshot("ROTATION", "LEAF SPLIT + COPY SEPARATOR",
                "Split leaf into " + cur.keys + " → " + rightLeaf.keys + " and COPIED routing key "
                        + separator + " into parent.",
                "SPLIT", null);

        BPlusNode internal = parent;
        while (internal.keys.size() > MAX_KEYS) {
            int promoted = internal.keys.get(1);
            BPlusNode rightInternal = new BPlusNode(++nodeIdCounter, false);
            rightInternal.keys.add(internal.keys.get(2));
            rightInternal.keyOrders.add(-1);
            rightInternal.children.add(internal.children.get(2));
            rightInternal.children.add(internal.children.get(3));

            int keepLeft = internal.keys.get(0);
            BPlusNode c0 = internal.children.get(0);
            BPlusNode c1 = internal.children.get(1);
            internal.keys.clear();
            internal.keyOrders.clear();
            internal.children.clear();
            internal.keys.add(keepLeft);
            internal.keyOrders.add(-1);
            internal.children.add(c0);
            internal.children.add(c1);

            if (path.isEmpty()) {
                BPlusNode newRoot = new BPlusNode(++nodeIdCounter, false);
                newRoot.keys.add(promoted);
                newRoot.keyOrders.add(-1);
                newRoot.children.add(internal);
                newRoot.children.add(rightInternal);
                root = newRoot;

                addRebalanceRecord("SPLIT", "INSERT", promoted, -1, 0, value,
                        "Internal split: pushed routing key " + promoted + " to new root.");
                rec.highlightNode(newRoot.id);
                rec.highlightNode(internal.id);
                rec.highlightNode(rightInternal.id);
                rec.snapshot("ROTATION", "INTERNAL SPLIT & PUSH UP",
                        "Internal node overflowed: pushed routing key " + promoted + " up into a new root.",
                        "SPLIT", null);
                break;
            }

            BPlusNode gp = path.remove(path.size() - 1);
            int pIdx = childIndices.remove(childIndices.size() - 1);
            gp.keys.add(pIdx, promoted);
            gp.keyOrders.add(pIdx, -1);
            gp.children.add(pIdx + 1, rightInternal);

            addRebalanceRecord("SPLIT", "INSERT", promoted, -1, 0, value,
                    "Internal split: pushed routing key " + promoted + " into ancestor.");
            rec.highlightNode(gp.id);
            rec.highlightNode(internal.id);
            rec.highlightNode(rightInternal.id);
            rec.snapshot("ROTATION", "INTERNAL SPLIT & PUSH UP",
                    "Internal node overflowed: pushed routing key " + promoted + " up to parent.",
                    "SPLIT", null);
            internal = gp;
        }

        rec.snapshot("BALANCED", "B+ TREE BALANCED",
                "All data keys are stored in linked leaves (" + height(root) + " levels).",
                null, null);
        return success("Inserted " + value + " (#" + order + ") into B+ Tree.", rec);
    }

    @Override
    public synchronized OperationResult delete(int value) {
        if (root == null) {
            return failure("Value " + value + " is not in the B+ Tree.");
        }

        List<BPlusNode> path = new ArrayList<>();
        List<Integer> childIndices = new ArrayList<>();
        BPlusNode cur = root;
        while (!cur.leaf) {
            int idx = routingChildIndex(cur.keys, value);
            path.add(cur);
            childIndices.add(idx);
            cur = cur.children.get(idx);
        }

        int keyIdx = cur.keys.indexOf(value);
        if (keyIdx == -1) {
            return failure("Value " + value + " is not in the B+ Tree.");
        }

        SnapshotRecorder rec = new SnapshotRecorder("DELETE");
        rec.snapshot("BEFORE", "BEFORE B+ TREE DELETE",
                "Locate " + value + " in its leaf block; rebalance leaves and internal separators if needed.",
                null, null);

        int removedOrder = cur.keyOrders.get(keyIdx);
        cur.keys.remove(keyIdx);
        cur.keyOrders.remove(keyIdx);
        deactivateOrder(removedOrder);

        rec.highlightNode(cur.id);
        rec.snapshot("BST_DELETE", "DELETE FROM LEAF",
                "Removed data key " + value + " (#" + removedOrder + ") from leaf.",
                null, null);

        if (cur != root && cur.keys.size() < MIN_KEYS) {
            BPlusNode parent = path.remove(path.size() - 1);
            int idx = childIndices.remove(childIndices.size() - 1);
            BPlusNode leftSib = idx > 0 ? parent.children.get(idx - 1) : null;
            BPlusNode rightSib = idx + 1 < parent.children.size() ? parent.children.get(idx + 1) : null;

            if (leftSib != null && leftSib.keys.size() > MIN_KEYS) {
                int last = leftSib.keys.size() - 1;
                cur.keys.add(0, leftSib.keys.remove(last));
                cur.keyOrders.add(0, leftSib.keyOrders.remove(last));
                parent.keys.set(idx - 1, cur.keys.get(0));

                addRebalanceRecord("BORROW", "DELETE", cur.keys.get(0), cur.keyOrders.get(0), 0, value,
                        "Borrowed key from left leaf and updated routing separator to " + cur.keys.get(0) + ".");
                rec.highlightNode(cur.id);
                rec.highlightNode(leftSib.id);
                rec.highlightNode(parent.id);
                rec.snapshot("ROTATION", "BORROW FROM LEFT LEAF",
                        "Moved " + cur.keys.get(0) + " from left leaf and updated parent separator.",
                        "BORROW", null);
            } else if (rightSib != null && rightSib.keys.size() > MIN_KEYS) {
                cur.keys.add(rightSib.keys.remove(0));
                cur.keyOrders.add(rightSib.keyOrders.remove(0));
                parent.keys.set(idx, rightSib.keys.get(0));

                addRebalanceRecord("BORROW", "DELETE", rightSib.keys.get(0), rightSib.keyOrders.get(0), 0, value,
                        "Borrowed key from right leaf and updated routing separator to " + rightSib.keys.get(0) + ".");
                rec.highlightNode(cur.id);
                rec.highlightNode(rightSib.id);
                rec.highlightNode(parent.id);
                rec.snapshot("ROTATION", "BORROW FROM RIGHT LEAF",
                        "Moved " + cur.keys.get(cur.keys.size() - 1) + " from right leaf and updated parent separator.",
                        "BORROW", null);
            } else if (leftSib != null) {
                leftSib.keys.addAll(cur.keys);
                leftSib.keyOrders.addAll(cur.keyOrders);
                leftSib.next = cur.next;
                int droppedSep = parent.keys.remove(idx - 1);
                parent.keyOrders.remove(idx - 1);
                parent.children.remove(idx);

                addRebalanceRecord("MERGE", "DELETE", droppedSep, -1, 0, value,
                        "Merged leaf into left sibling and removed separator " + droppedSep + ".");
                rec.highlightNode(leftSib.id);
                rec.highlightNode(parent.id);
                rec.snapshot("ROTATION", "MERGE LEAVES",
                        "Merged leaf into left sibling " + leftSib.keys + ", relinked next pointer, and dropped separator "
                                + droppedSep + ".",
                        "MERGE", null);
                rebalanceInternal(parent, path, childIndices, rec, value);
            } else if (rightSib != null) {
                cur.keys.addAll(rightSib.keys);
                cur.keyOrders.addAll(rightSib.keyOrders);
                cur.next = rightSib.next;
                int droppedSep = parent.keys.remove(idx);
                parent.keyOrders.remove(idx);
                parent.children.remove(idx + 1);

                addRebalanceRecord("MERGE", "DELETE", droppedSep, -1, 0, value,
                        "Merged right sibling into leaf and removed separator " + droppedSep + ".");
                rec.highlightNode(cur.id);
                rec.highlightNode(parent.id);
                rec.snapshot("ROTATION", "MERGE LEAVES",
                        "Merged right sibling into " + cur.keys + ", relinked next pointer, and dropped separator "
                                + droppedSep + ".",
                        "MERGE", null);
                rebalanceInternal(parent, path, childIndices, rec, value);
            }
        }

        if (root != null && root.leaf && root.keys.isEmpty()) {
            root = null;
        }
        refreshSeparators(root);

        rec.snapshot("BALANCED", "B+ TREE DELETE COMPLETE",
                "Leaf links and routing separators are consistent.",
                null, null);
        return success("Deleted " + value + " from B+ Tree.", rec);
    }

    private void rebalanceInternal(
            BPlusNode node,
            List<BPlusNode> path,
            List<Integer> childIndices,
            SnapshotRecorder rec,
            int triggerValue
    ) {
        BPlusNode cur = node;
        while (cur != root && cur.keys.size() < MIN_KEYS) {
            BPlusNode parent = path.remove(path.size() - 1);
            int idx = childIndices.remove(childIndices.size() - 1);
            BPlusNode leftSib = idx > 0 ? parent.children.get(idx - 1) : null;
            BPlusNode rightSib = idx + 1 < parent.children.size() ? parent.children.get(idx + 1) : null;

            if (leftSib != null && leftSib.keys.size() > MIN_KEYS) {
                int sep = parent.keys.get(idx - 1);
                cur.keys.add(0, sep);
                cur.keyOrders.add(0, -1);
                int last = leftSib.keys.size() - 1;
                parent.keys.set(idx - 1, leftSib.keys.remove(last));
                leftSib.keyOrders.remove(last);
                cur.children.add(0, leftSib.children.remove(leftSib.children.size() - 1));

                addRebalanceRecord("BORROW", "DELETE", sep, -1, 0, triggerValue,
                        "Internal borrow from left sibling via separator " + sep + ".");
                rec.highlightNode(cur.id);
                rec.highlightNode(leftSib.id);
                rec.snapshot("ROTATION", "INTERNAL BORROW LEFT",
                        "Borrowed routing key from left internal sibling via " + sep + ".",
                        "BORROW", null);
            } else if (rightSib != null && rightSib.keys.size() > MIN_KEYS) {
                int sep = parent.keys.get(idx);
                cur.keys.add(sep);
                cur.keyOrders.add(-1);
                parent.keys.set(idx, rightSib.keys.remove(0));
                rightSib.keyOrders.remove(0);
                cur.children.add(rightSib.children.remove(0));

                addRebalanceRecord("BORROW", "DELETE", sep, -1, 0, triggerValue,
                        "Internal borrow from right sibling via separator " + sep + ".");
                rec.highlightNode(cur.id);
                rec.highlightNode(rightSib.id);
                rec.snapshot("ROTATION", "INTERNAL BORROW RIGHT",
                        "Borrowed routing key from right internal sibling via " + sep + ".",
                        "BORROW", null);
            } else if (leftSib != null) {
                int sep = parent.keys.remove(idx - 1);
                parent.keyOrders.remove(idx - 1);
                leftSib.keys.add(sep);
                leftSib.keyOrders.add(-1);
                leftSib.keys.addAll(cur.keys);
                leftSib.keyOrders.addAll(cur.keyOrders);
                leftSib.children.addAll(cur.children);
                parent.children.remove(idx);

                addRebalanceRecord("MERGE", "DELETE", sep, -1, 0, triggerValue,
                        "Merged internal node with left sibling using separator " + sep + ".");
                rec.highlightNode(leftSib.id);
                rec.snapshot("ROTATION", "INTERNAL MERGE LEFT",
                        "Merged internal nodes with separator " + sep + ".",
                        "MERGE", null);
                if (parent == root && parent.keys.isEmpty()) {
                    root = leftSib;
                    return;
                }
                cur = parent;
            } else if (rightSib != null) {
                int sep = parent.keys.remove(idx);
                parent.keyOrders.remove(idx);
                cur.keys.add(sep);
                cur.keyOrders.add(-1);
                cur.keys.addAll(rightSib.keys);
                cur.keyOrders.addAll(rightSib.keyOrders);
                cur.children.addAll(rightSib.children);
                parent.children.remove(idx + 1);

                addRebalanceRecord("MERGE", "DELETE", sep, -1, 0, triggerValue,
                        "Merged internal node with right sibling using separator " + sep + ".");
                rec.highlightNode(cur.id);
                rec.snapshot("ROTATION", "INTERNAL MERGE RIGHT",
                        "Merged internal nodes with separator " + sep + ".",
                        "MERGE", null);
                if (parent == root && parent.keys.isEmpty()) {
                    root = cur;
                    return;
                }
                cur = parent;
            }
        }
        if (root != null && !root.leaf && root.keys.isEmpty() && root.children.size() == 1) {
            root = root.children.get(0);
        }
    }

    private void refreshSeparators(BPlusNode node) {
        if (node == null || node.leaf) return;
        for (int i = 0; i < node.keys.size(); i++) {
            refreshSeparators(node.children.get(i));
            refreshSeparators(node.children.get(i + 1));
            Integer rightMin = minLeafKey(node.children.get(i + 1));
            if (rightMin != null) {
                node.keys.set(i, rightMin);
            }
        }
    }

    private Integer minLeafKey(BPlusNode node) {
        BPlusNode cur = node;
        while (cur != null && !cur.leaf) {
            cur = cur.children.isEmpty() ? null : cur.children.get(0);
        }
        return cur == null || cur.keys.isEmpty() ? null : cur.keys.get(0);
    }

    @Override
    public synchronized TreeStateDto state() {
        List<Integer> in = new ArrayList<>();
        List<Integer> pre = new ArrayList<>();
        List<Integer> post = new ArrayList<>();
        leafScan(in);
        preorder(root, pre);
        postorder(root, post);
        boolean valid = isValidBPlusTree();
        return new TreeStateDto(
                toDto(root),
                in.size(),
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
                "B+ TREE INVARIANT (M=3)",
                valid ? "VALID · LINKED LEAVES" : "VIOLATION"
        );
    }

    public boolean isValidBPlusTree() {
        if (root == null) return true;
        return checkNode(root, 0, null) != -1;
    }

    private int checkNode(BPlusNode node, int depth, Integer expectedLeafDepth) {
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
        if (node.leaf) {
            return expectedLeafDepth == null || expectedLeafDepth == depth ? depth : -1;
        }
        if (node.children.size() != node.keys.size() + 1) {
            return -1;
        }
        Integer expected = expectedLeafDepth;
        for (BPlusNode child : node.children) {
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

    private boolean containsInLeaves(int value) {
        if (root == null) return false;
        BPlusNode cur = root;
        while (!cur.leaf) {
            cur = cur.children.get(routingChildIndex(cur.keys, value));
        }
        return cur.keys.contains(value);
    }

    private int routingChildIndex(List<Integer> keys, int value) {
        int i = 0;
        while (i < keys.size() && value >= keys.get(i)) {
            i++;
        }
        return i;
    }

    private int insertPos(List<Integer> keys, int value) {
        int i = 0;
        while (i < keys.size() && value > keys.get(i)) {
            i++;
        }
        return i;
    }

    private int height(BPlusNode node) {
        int h = 0;
        BPlusNode cur = node;
        while (cur != null) {
            h++;
            cur = cur.leaf ? null : cur.children.get(0);
        }
        return h;
    }

    private NodeDto toDto(BPlusNode node) {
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
                node.leaf,
                node.next == null ? null : node.next.id
        );
    }

    private void leafScan(List<Integer> out) {
        if (root == null) return;
        BPlusNode cur = root;
        while (!cur.leaf) {
            cur = cur.children.get(0);
        }
        while (cur != null) {
            out.addAll(cur.keys);
            cur = cur.next;
        }
    }

    private void preorder(BPlusNode node, List<Integer> out) {
        if (node == null) return;
        out.addAll(node.keys);
        for (BPlusNode child : node.children) {
            preorder(child, out);
        }
    }

    private void postorder(BPlusNode node, List<Integer> out) {
        if (node == null) return;
        for (BPlusNode child : node.children) {
            postorder(child, out);
        }
        out.addAll(node.keys);
    }
}
