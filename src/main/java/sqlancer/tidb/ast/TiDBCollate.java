/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.ast;

import sqlancer.common.ast.UnaryNode;
import sqlancer.common.visitor.UnaryOperation;
import sqlancer.tidb.ast.TiDBExpression;

public class TiDBCollate
extends UnaryNode<TiDBExpression>
implements TiDBExpression {
    private final String collate;

    public TiDBCollate(TiDBExpression expr, String text) {
        super(expr);
        this.collate = text;
    }

    @Override
    public String getOperatorRepresentation() {
        return String.format("COLLATE '%s'", this.collate);
    }

    @Override
    public UnaryOperation.OperatorKind getOperatorKind() {
        return UnaryOperation.OperatorKind.POSTFIX;
    }
}

