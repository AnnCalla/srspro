/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.ast.newast;

import sqlancer.common.ast.BinaryOperatorNode;
import sqlancer.common.ast.newast.Node;

public class NewBinaryOperatorNode<T>
implements Node<T> {
    protected final BinaryOperatorNode.Operator op;
    protected final Node<T> left;
    protected final Node<T> right;

    public NewBinaryOperatorNode(Node<T> left, Node<T> right, BinaryOperatorNode.Operator op) {
        this.left = left;
        this.right = right;
        this.op = op;
    }

    public String getOperatorRepresentation() {
        return this.op.getTextRepresentation();
    }

    public Node<T> getLeft() {
        return this.left;
    }

    public Node<T> getRight() {
        return this.right;
    }
}

