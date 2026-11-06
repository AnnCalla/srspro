/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.ast;

import sqlancer.common.visitor.UnaryOperation;
import sqlancer.tidb.ast.TiDBExpression;

public class TiDBOrderingTerm
implements UnaryOperation<TiDBExpression>,
TiDBExpression {
    private final TiDBExpression expr;
    private final boolean asc;

    public TiDBOrderingTerm(TiDBExpression expr, boolean asc) {
        this.expr = expr;
        this.asc = asc;
    }

    @Override
    public TiDBExpression getExpression() {
        return this.expr;
    }

    @Override
    public String getOperatorRepresentation() {
        return this.asc ? "ASC" : "DESC";
    }

    @Override
    public UnaryOperation.OperatorKind getOperatorKind() {
        return UnaryOperation.OperatorKind.POSTFIX;
    }

    @Override
    public boolean omitBracketsWhenPrinting() {
        return true;
    }
}

