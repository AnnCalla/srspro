/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.ast;

import sqlancer.common.ast.BinaryOperatorNode;
import sqlancer.common.ast.UnaryNode;

public abstract class UnaryOperatorNode<T, O extends BinaryOperatorNode.Operator>
extends UnaryNode<T> {
    protected final O op;

    protected UnaryOperatorNode(T expr, O op) {
        super(expr);
        this.op = op;
    }

    @Override
    public String getOperatorRepresentation() {
        return this.op.getTextRepresentation();
    }
}

