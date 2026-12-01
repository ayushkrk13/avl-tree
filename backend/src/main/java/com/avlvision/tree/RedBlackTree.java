package com.avlvision.tree;

import com.avlvision.avl.NodeDto;
import com.avlvision.avl.OperationResult;
import com.avlvision.avl.TreeStateDto;

import java.util.ArrayList;
import java.util.List;

/**
 * Red-Black Tree engine following CLRS insertion and deletion fixup rules.
 * Emits step-by-step snapshots for BST insertion, Red-Red violations, recoloring, and rotations.
 */
public class RedBlackTree extends AbstractTreeEngine {

    private enum Color {
        RED, BLACK
    }

    private static final class Node {
        int value;
        int insertionOrder;
        Color color;
        int height = 1;
        Node left;
        Node right;
        Node parent;

        Node(int value, int insertionOrder, Color color) {
            this.value = value;
            this.insertionOrder = insertionOrder;
            this.color = color;
        }
    }

    private Node root;

    @Override
    public TreeType type() {
        return TreeType.RED_BLACK;
    }

    @Override
    public synchronized OperationResult insert(int value) {
        if (find(value) != null) {
            return failure("Value " + value + " already exists. Duplicates are ignored.");
        }

        SnapshotRecorder rec = new SnapshotRecorder("INSERT");
        rec.snapshot("BEFORE", "BEFORE RED-BLACK INSERT",
                "Insert " + value + " as a RED leaf, then repair any Red-Red violation upward.",
                null, null);

        Node parent = null;
        Node cursor = root;
        while (cursor != null) {
            parent = cursor;
            cursor = value < cursor.value ? cursor.left : cursor.right;
        }

        int order = nextInsertionOrder(value);
        Node z = new Node(value, order, Color.RED);
        z.parent = parent;
        if (parent == null) {
            root = z;
        } else if (value < parent.value) {
            parent.left = z;
        } else {
            parent.right = z;
        }

        recomputeHeights(root);
        rec.insertedOrder = order;
        rec.highlightOrder(order);
        rec.highlightNode(order);
        rec.snapshot("BST_INSERT", "INSERT RED NODE",
                "Inserted " + value + " (#" + order + ") as a RED node so black-height stays unchanged.",
                null, null);

        while (z != root && isRed(z.parent)) {
            Node p = z.parent;
            Node g = p.parent;
            if (p == g.left) {
                Node uncle = g.right;
                if (isRed(uncle)) {
                    rec.unbalancedOrder = g.insertionOrder;
                    rec.highlightOrder(z.insertionOrder);
                    rec.highlightOrder(p.insertionOrder);
                    rec.highlightOrder(uncle.insertionOrder);
                    rec.highlightNode(z.insertionOrder);
                    rec.highlightNode(p.insertionOrder);
                    rec.highlightNode(uncle.insertionOrder);
                    rec.snapshot("UNBALANCED", "RED-RED VIOLATION (RED UNCLE)",
                            "Node " + z.value + " and parent " + p.value + " are both RED, and uncle "
                                    + uncle.value + " is RED. Recoloring fixes this without rotating.",
                            "RECOLOR", null);

                    p.color = Color.BLACK;
                    uncle.color = Color.BLACK;
                    g.color = Color.RED;
                    addRebalanceRecord("RECOLOR", "INSERT", g.value, g.insertionOrder, 0, value,
                            "Recolor parent " + p.value + " & uncle " + uncle.value + " BLACK; grandparent " + g.value + " RED.");
                    rec.highlightOrder(p.insertionOrder);
                    rec.highlightOrder(uncle.insertionOrder);
                    rec.highlightOrder(g.insertionOrder);
                    rec.highlightNode(g.insertionOrder);
                    rec.snapshot("ROTATION", "RECOLOR (CASE 1)",
                            "Parent " + p.value + " and uncle " + uncle.value + " become BLACK; grandparent "
                                    + g.value + " becomes RED.",
                            "RECOLOR", null);
                    z = g;
                } else {
                    boolean triangle = z == p.right;
                    if (triangle) {
                        rec.unbalancedOrder = g.insertionOrder;
                        rec.highlightOrder(z.insertionOrder);
                        rec.highlightOrder(p.insertionOrder);
                        rec.snapshot("UNBALANCED", "RED-RED VIOLATION (LR TRIANGLE)",
                                "Parent " + p.value + " is RED and uncle is BLACK in a left-right triangle. Rotate left at "
                                        + p.value + " first.",
                                "LR", "1 / 2");
                        z = p;
                        rotateLeft(z);
                        recomputeHeights(root);
                        addRebalanceRecord("LR", "INSERT", z.value, z.insertionOrder, 0, value,
                                "Step 1: Left rotation at " + z.value + ".");
                        rec.rotateAt(z.insertionOrder, "LEFT");
                        rec.snapshot("ROTATION", "LEFT ROTATION (CASE 2)",
                                "Rotated left at " + z.value + " to align the RED nodes on the outer left spine.",
                                "LR", "1 / 2");
                        p = z.parent;
                        g = p.parent;
                    }
                    p.color = Color.BLACK;
                    g.color = Color.RED;
                    rotateRight(g);
                    recomputeHeights(root);
                    addRebalanceRecord(triangle ? "LR" : "LL", "INSERT", g.value, g.insertionOrder, 0, value,
                            "Right rotation at " + g.value + " and recolor " + p.value + " BLACK, " + g.value + " RED.");
                    rec.rotateAt(g.insertionOrder, "RIGHT");
                    rec.highlightOrder(p.insertionOrder);
                    rec.snapshot("ROTATION", triangle ? "RIGHT ROTATION + RECOLOR (CASE 3)" : "RIGHT ROTATION + RECOLOR",
                            "Rotated right at " + g.value + "; " + p.value + " becomes BLACK and " + g.value + " becomes RED.",
                            triangle ? "LR" : "LL", triangle ? "2 / 2" : null);
                }
            } else {
                Node uncle = g.left;
                if (isRed(uncle)) {
                    rec.unbalancedOrder = g.insertionOrder;
                    rec.highlightOrder(z.insertionOrder);
                    rec.highlightOrder(p.insertionOrder);
                    rec.highlightOrder(uncle.insertionOrder);
                    rec.snapshot("UNBALANCED", "RED-RED VIOLATION (RED UNCLE)",
                            "Node " + z.value + " and parent " + p.value + " are both RED, and uncle "
                                    + uncle.value + " is RED. Recoloring fixes this without rotating.",
                            "RECOLOR", null);

                    p.color = Color.BLACK;
                    uncle.color = Color.BLACK;
                    g.color = Color.RED;
                    addRebalanceRecord("RECOLOR", "INSERT", g.value, g.insertionOrder, 0, value,
                            "Recolor parent " + p.value + " & uncle " + uncle.value + " BLACK; grandparent " + g.value + " RED.");
                    rec.highlightOrder(p.insertionOrder);
                    rec.highlightOrder(uncle.insertionOrder);
                    rec.highlightOrder(g.insertionOrder);
                    rec.highlightNode(g.insertionOrder);
                    rec.snapshot("ROTATION", "RECOLOR (CASE 1)",
                            "Parent " + p.value + " and uncle " + uncle.value + " become BLACK; grandparent "
                                    + g.value + " becomes RED.",
                            "RECOLOR", null);
                    z = g;
                } else {
                    boolean triangle = z == p.left;
                    if (triangle) {
                        rec.unbalancedOrder = g.insertionOrder;
                        rec.highlightOrder(z.insertionOrder);
                        rec.highlightOrder(p.insertionOrder);
                        rec.snapshot("UNBALANCED", "RED-RED VIOLATION (RL TRIANGLE)",
                                "Parent " + p.value + " is RED and uncle is BLACK in a right-left triangle. Rotate right at "
                                        + p.value + " first.",
                                "RL", "1 / 2");
                        z = p;
                        rotateRight(z);
                        recomputeHeights(root);
                        addRebalanceRecord("RL", "INSERT", z.value, z.insertionOrder, 0, value,
                                "Step 1: Right rotation at " + z.value + ".");
                        rec.rotateAt(z.insertionOrder, "RIGHT");
                        rec.snapshot("ROTATION", "RIGHT ROTATION (CASE 2)",
                                "Rotated right at " + z.value + " to align the RED nodes on the outer right spine.",
                                "RL", "1 / 2");
                        p = z.parent;
                        g = p.parent;
                    }
                    p.color = Color.BLACK;
                    g.color = Color.RED;
                    rotateLeft(g);
                    recomputeHeights(root);
                    addRebalanceRecord(triangle ? "RL" : "RR", "INSERT", g.value, g.insertionOrder, 0, value,
                            "Left rotation at " + g.value + " and recolor " + p.value + " BLACK, " + g.value + " RED.");
                    rec.rotateAt(g.insertionOrder, "LEFT");
                    rec.highlightOrder(p.insertionOrder);
                    rec.snapshot("ROTATION", triangle ? "LEFT ROTATION + RECOLOR (CASE 3)" : "LEFT ROTATION + RECOLOR",
                            "Rotated left at " + g.value + "; " + p.value + " becomes BLACK and " + g.value + " becomes RED.",
                            triangle ? "RL" : "RR", triangle ? "2 / 2" : null);
                }
            }
        }

        if (root != null && root.color == Color.RED) {
            root.color = Color.BLACK;
            rec.highlightOrder(root.insertionOrder);
            rec.highlightNode(root.insertionOrder);
            rec.snapshot("ROTATION", "ENSURE BLACK ROOT",
                    "Root " + root.value + " is recolored BLACK. All paths keep equal black-height.",
                    "RECOLOR", null);
        }

        recomputeHeights(root);
        rec.snapshot("BALANCED", "RED-BLACK INVARIANTS RESTORED",
                "Root is BLACK, no consecutive RED nodes exist, and black-height is uniform (" + blackHeight(root) + ").",
                null, null);
        return success("Inserted " + value + " (#" + order + ") into Red-Black tree.", rec);
    }

    @Override
    public synchronized OperationResult delete(int value) {
        Node z = find(value);
        if (z == null) {
            return failure("Value " + value + " is not in the Red-Black tree.");
        }

        SnapshotRecorder rec = new SnapshotRecorder("DELETE");
        rec.snapshot("BEFORE", "BEFORE RED-BLACK DELETE",
                "Locate " + value + " and preserve black-height on every root-to-leaf path.",
                null, null);

        int removedOrder = z.insertionOrder;
        Color yOriginalColor;
        Node x;
        Node xParent;

        if (z.left == null) {
            yOriginalColor = z.color;
            x = z.right;
            xParent = z.parent;
            transplant(z, z.right);
            deactivateOrder(removedOrder);
        } else if (z.right == null) {
            yOriginalColor = z.color;
            x = z.left;
            xParent = z.parent;
            transplant(z, z.left);
            deactivateOrder(removedOrder);
        } else {
            Node y = minimum(z.right);
            yOriginalColor = y.color;
            z.value = y.value;
            z.insertionOrder = y.insertionOrder;
            x = y.right;
            xParent = y.parent;
            transplant(y, y.right);
            deactivateOrder(removedOrder);
        }

        recomputeHeights(root);
        rec.snapshot("BST_DELETE", "REMOVE NODE",
                "Removed " + value + " (#" + removedOrder + ")."
                        + (yOriginalColor == Color.BLACK ? " A BLACK node left the path, triggering black-height repair."
                        : " A RED node was removed, so black-height stays unchanged."),
                null, null);

        if (yOriginalColor == Color.BLACK) {
            deleteFixup(x, xParent, rec, value);
        }

        if (root != null) {
            root.color = Color.BLACK;
        }
        recomputeHeights(root);
        rec.snapshot("BALANCED", "RED-BLACK DELETE COMPLETE",
                "All Red-Black properties hold. Uniform black-height = " + blackHeight(root) + ".",
                null, null);
        return success("Deleted " + value + " from Red-Black tree.", rec);
    }

    private void deleteFixup(Node x, Node xParent, SnapshotRecorder rec, int triggerValue) {
        while (x != root && !isRed(x)) {
            if (x == xParent.left) {
                Node w = xParent.right;
                if (isRed(w)) {
                    w.color = Color.BLACK;
                    xParent.color = Color.RED;
                    rotateLeft(xParent);
                    recomputeHeights(root);
                    addRebalanceRecord("RR", "DELETE", xParent.value, xParent.insertionOrder, 0, triggerValue,
                            "Delete Case 1: rotate left at " + xParent.value + " and recolor sibling " + w.value + " BLACK.");
                    rec.rotateAt(xParent.insertionOrder, "LEFT");
                    rec.snapshot("ROTATION", "DELETE FIXUP: LEFT ROTATION",
                            "Sibling was RED. Rotated left at " + xParent.value + " to expose a BLACK sibling.",
                            "RR", null);
                    w = xParent.right;
                }
                if (w == null) {
                    x = xParent;
                    xParent = x.parent;
                    continue;
                }
                if (!isRed(w.left) && !isRed(w.right)) {
                    w.color = Color.RED;
                    addRebalanceRecord("RECOLOR", "DELETE", w.value, w.insertionOrder, 0, triggerValue,
                            "Delete Case 2: recolor sibling " + w.value + " RED and push deficit up.");
                    rec.highlightOrder(w.insertionOrder);
                    rec.highlightNode(w.insertionOrder);
                    rec.snapshot("ROTATION", "DELETE FIXUP: RECOLOR",
                            "Sibling " + w.value + " and its children are BLACK; recolored " + w.value + " RED.",
                            "RECOLOR", null);
                    x = xParent;
                    xParent = x.parent;
                } else {
                    if (!isRed(w.right)) {
                        if (w.left != null) {
                            w.left.color = Color.BLACK;
                        }
                        w.color = Color.RED;
                        rotateRight(w);
                        recomputeHeights(root);
                        addRebalanceRecord("RL", "DELETE", w.value, w.insertionOrder, 0, triggerValue,
                                "Delete Case 3: rotate right at sibling " + w.value + ".");
                        rec.rotateAt(w.insertionOrder, "RIGHT");
                        rec.snapshot("ROTATION", "DELETE FIXUP: RIGHT ROTATION",
                                "Near nephew was RED. Rotated right at " + w.value + ".",
                                "RL", "1 / 2");
                        w = xParent.right;
                    }
                    if (w != null) {
                        w.color = xParent.color;
                        xParent.color = Color.BLACK;
                        if (w.right != null) {
                            w.right.color = Color.BLACK;
                        }
                        rotateLeft(xParent);
                        recomputeHeights(root);
                        addRebalanceRecord("RR", "DELETE", xParent.value, xParent.insertionOrder, 0, triggerValue,
                                "Delete Case 4: rotate left at " + xParent.value + " to restore black-height.");
                        rec.rotateAt(xParent.insertionOrder, "LEFT");
                        rec.snapshot("ROTATION", "DELETE FIXUP: LEFT ROTATION",
                                "Far nephew was RED. Rotated left at " + xParent.value + " and recolored to absorb double-black.",
                                "RR", null);
                    }
                    x = root;
                    xParent = null;
                }
            } else {
                Node w = xParent.left;
                if (isRed(w)) {
                    w.color = Color.BLACK;
                    xParent.color = Color.RED;
                    rotateRight(xParent);
                    recomputeHeights(root);
                    addRebalanceRecord("LL", "DELETE", xParent.value, xParent.insertionOrder, 0, triggerValue,
                            "Delete Case 1: rotate right at " + xParent.value + " and recolor sibling " + w.value + " BLACK.");
                    rec.rotateAt(xParent.insertionOrder, "RIGHT");
                    rec.snapshot("ROTATION", "DELETE FIXUP: RIGHT ROTATION",
                            "Sibling was RED. Rotated right at " + xParent.value + " to expose a BLACK sibling.",
                            "LL", null);
                    w = xParent.left;
                }
                if (w == null) {
                    x = xParent;
                    xParent = x.parent;
                    continue;
                }
                if (!isRed(w.right) && !isRed(w.left)) {
                    w.color = Color.RED;
                    addRebalanceRecord("RECOLOR", "DELETE", w.value, w.insertionOrder, 0, triggerValue,
                            "Delete Case 2: recolor sibling " + w.value + " RED and push deficit up.");
                    rec.highlightOrder(w.insertionOrder);
                    rec.highlightNode(w.insertionOrder);
                    rec.snapshot("ROTATION", "DELETE FIXUP: RECOLOR",
                            "Sibling " + w.value + " and its children are BLACK; recolored " + w.value + " RED.",
                            "RECOLOR", null);
                    x = xParent;
                    xParent = x.parent;
                } else {
                    if (!isRed(w.left)) {
                        if (w.right != null) {
                            w.right.color = Color.BLACK;
                        }
                        w.color = Color.RED;
                        rotateLeft(w);
                        recomputeHeights(root);
                        addRebalanceRecord("LR", "DELETE", w.value, w.insertionOrder, 0, triggerValue,
                                "Delete Case 3: rotate left at sibling " + w.value + ".");
                        rec.rotateAt(w.insertionOrder, "LEFT");
                        rec.snapshot("ROTATION", "DELETE FIXUP: LEFT ROTATION",
                                "Near nephew was RED. Rotated left at " + w.value + ".",
                                "LR", "1 / 2");
                        w = xParent.left;
                    }
                    if (w != null) {
                        w.color = xParent.color;
                        xParent.color = Color.BLACK;
                        if (w.left != null) {
                            w.left.color = Color.BLACK;
                        }
                        rotateRight(xParent);
                        recomputeHeights(root);
                        addRebalanceRecord("LL", "DELETE", xParent.value, xParent.insertionOrder, 0, triggerValue,
                                "Delete Case 4: rotate right at " + xParent.value + " to restore black-height.");
                        rec.rotateAt(xParent.insertionOrder, "RIGHT");
                        rec.snapshot("ROTATION", "DELETE FIXUP: RIGHT ROTATION",
                                "Far nephew was RED. Rotated right at " + xParent.value + " and recolored to absorb double-black.",
                                "LL", null);
                    }
                    x = root;
                    xParent = null;
                }
            }
        }
        if (x != null) {
            x.color = Color.BLACK;
        }
    }

    @Override
    public synchronized TreeStateDto state() {
        List<Integer> in = new ArrayList<>();
        List<Integer> pre = new ArrayList<>();
        List<Integer> post = new ArrayList<>();
        inorder(root, in);
        preorder(root, pre);
        postorder(root, post);
        boolean valid = isValidRedBlack();
        return new TreeStateDto(
                toDto(root),
                countNodes(root),
                height(root),
                root == null ? null : root.value,
                valid,
                rebalanceCount,
                in,
                pre,
                post,
                insertHistoryDtos(),
                rebalanceHistoryDtos(),
                type().name(),
                "RED-BLACK INVARIANT",
                valid ? "VALID · BH=" + blackHeight(root) : "VIOLATION"
        );
    }

    public boolean isValidRedBlack() {
        if (root == null) return true;
        if (root.color != Color.BLACK) return false;
        return checkBlackHeight(root) != -1;
    }

    private int checkBlackHeight(Node node) {
        if (node == null) return 1;
        if (node.color == Color.RED && (isRed(node.left) || isRed(node.right))) {
            return -1;
        }
        int leftBh = checkBlackHeight(node.left);
        int rightBh = checkBlackHeight(node.right);
        if (leftBh == -1 || rightBh == -1 || leftBh != rightBh) {
            return -1;
        }
        return leftBh + (node.color == Color.BLACK ? 1 : 0);
    }

    private int blackHeight(Node node) {
        int bh = 0;
        Node cursor = node;
        while (cursor != null) {
            if (cursor.color == Color.BLACK) {
                bh++;
            }
            cursor = cursor.left;
        }
        return bh;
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

    private void rotateLeft(Node x) {
        Node y = x.right;
        x.right = y.left;
        if (y.left != null) {
            y.left.parent = x;
        }
        y.parent = x.parent;
        if (x.parent == null) {
            root = y;
        } else if (x == x.parent.left) {
            x.parent.left = y;
        } else {
            x.parent.right = y;
        }
        y.left = x;
        x.parent = y;
    }

    private void rotateRight(Node y) {
        Node x = y.left;
        y.left = x.right;
        if (x.right != null) {
            x.right.parent = y;
        }
        x.parent = y.parent;
        if (y.parent == null) {
            root = x;
        } else if (y == y.parent.left) {
            y.parent.left = x;
        } else {
            y.parent.right = x;
        }
        x.right = y;
        y.parent = x;
    }

    private void transplant(Node u, Node v) {
        if (u.parent == null) {
            root = v;
        } else if (u == u.parent.left) {
            u.parent.left = v;
        } else {
            u.parent.right = v;
        }
        if (v != null) {
            v.parent = u.parent;
        }
    }

    private Node minimum(Node node) {
        while (node.left != null) {
            node = node.left;
        }
        return node;
    }

    private Node find(int value) {
        Node cursor = root;
        while (cursor != null) {
            if (value == cursor.value) return cursor;
            cursor = value < cursor.value ? cursor.left : cursor.right;
        }
        return null;
    }

    private boolean isRed(Node node) {
        return node != null && node.color == Color.RED;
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

    private int countNodes(Node node) {
        return node == null ? 0 : 1 + countNodes(node.left) + countNodes(node.right);
    }

    private NodeDto toDto(Node node) {
        if (node == null) return null;
        return new NodeDto(node.value, node.insertionOrder, node.height, balanceFactor(node),
                toDto(node.left), toDto(node.right), node.color.name());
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
