/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.ast;

import sqlancer.common.visitor.UnaryOperation;
import sqlancer.postgres.ast.PostgresExpression;

public class PostgresAlias
implements UnaryOperation<PostgresExpression>,
PostgresExpression {
    private final PostgresExpression expr;
    private final String alias;

    public PostgresAlias(PostgresExpression expr, String alias) {
        this.expr = expr;
        this.alias = alias;
    }

    @Override
    public PostgresExpression getExpression() {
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

