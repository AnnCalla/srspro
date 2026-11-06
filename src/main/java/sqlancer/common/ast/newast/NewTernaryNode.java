/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.ast.newast;

import sqlancer.common.ast.newast.Node;

public class NewTernaryNode<T>
implements Node<T> {
    protected final Node<T> left;
    protected final Node<T> middle;
    protected final Node<T> right;
    private final String leftStr;
    private final String rightStr;

    public NewTernaryNode(Node<T> left, Node<T> middle, Node<T> right, String leftStr, String rightStr) {
        this.left = left;
        this.middle = middle;
        this.right = right;
        this.leftStr = leftStr;
        this.rightStr = rightStr;
    }

    public Node<T> getLeft() {
        return this.left;
    }

    public Node<T> getMiddle() {
        return this.middle;
    }

    public Node<T> getRight() {
        return this.right;
    }

    public String getLeftStr() {
        return this.leftStr;
    }

    public String getRightStr() {
        return this.rightStr;
    }
}

