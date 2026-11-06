/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.ast.newast;

import java.util.List;
import sqlancer.common.ast.newast.Node;

public class NewInOperatorNode<T>
implements Node<T> {
    private final Node<T> left;
    private final List<Node<T>> right;
    private final boolean isNegated;

    public NewInOperatorNode(Node<T> left, List<Node<T>> right, boolean isNegated) {
        this.left = left;
        this.right = right;
        this.isNegated = isNegated;
    }

    public Node<T> getLeft() {
        return this.left;
    }

    public List<Node<T>> getRight() {
        return this.right;
    }

    public boolean isNegated() {
        return this.isNegated;
    }
}

