/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.ast;

import sqlancer.cockroachdb.ast.CockroachDBExpression;
import sqlancer.common.visitor.UnaryOperation;

public class CockroachDBAlias
implements UnaryOperation<CockroachDBExpression>,
CockroachDBExpression {
    private final CockroachDBExpression expr;
    private final String alias;

    public CockroachDBAlias(CockroachDBExpression expr, String alias) {
        this.expr = expr;
        this.alias = alias;
    }

    @Override
    public CockroachDBExpression getExpression() {
        return this.expr;
    }

    @Override
    public String getOperatorRepresentation() {
        return " as " + this.alias;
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

