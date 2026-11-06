/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.ast;

import sqlancer.common.ast.BinaryNode;

public abstract class BinaryOperatorNode<T, O extends BinaryOperatorNode.Operator>
extends BinaryNode<T> {
    private final O op;

    protected BinaryOperatorNode(T left, T right, O op) {
        super(left, right);
        this.op = op;
    }

    @Override
    public String getOperatorRepresentation() {
        return this.op.getTextRepresentation();
    }

    public O getOp() {
        return this.op;
    }

    public static interface Operator {
        public String getTextRepresentation();
    }
}

