/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.ast.newast;

import sqlancer.common.ast.BinaryOperatorNode;
import sqlancer.common.ast.newast.Node;

public class NewUnaryPostfixOperatorNode<T>
implements Node<T> {
    protected final BinaryOperatorNode.Operator op;
    private final Node<T> expr;

    public NewUnaryPostfixOperatorNode(Node<T> expr, BinaryOperatorNode.Operator op) {
        this.expr = expr;
        this.op = op;
    }

    public String getOperatorRepresentation() {
        return this.op.getTextRepresentation();
    }

    public Node<T> getExpr() {
        return this.expr;
    }
}

