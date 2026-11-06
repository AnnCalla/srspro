/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.ast;

import sqlancer.cockroachdb.ast.CockroachDBExpression;
import sqlancer.common.visitor.UnaryOperation;

public class CockroachDBOrderingTerm
implements UnaryOperation<CockroachDBExpression>,
CockroachDBExpression {
    private final CockroachDBExpression expr;
    private final boolean asc;

    public CockroachDBOrderingTerm(CockroachDBExpression expr, boolean asc) {
        this.expr = expr;
        this.asc = asc;
    }

    @Override
    public CockroachDBExpression getExpression() {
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

