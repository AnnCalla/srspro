/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.ast;

import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.ast.PostgresConstant;
import sqlancer.postgres.ast.PostgresExpression;

public class PostgresCollate
implements PostgresExpression {
    private final PostgresExpression expr;
    private final String collate;

    public PostgresCollate(PostgresExpression expr, String collate) {
        this.expr = expr;
        this.collate = collate;
    }

    public String getCollate() {
        return this.collate;
    }

    public PostgresExpression getExpr() {
        return this.expr;
    }

    @Override
    public PostgresSchema.PostgresDataType getExpressionType() {
        return this.expr.getExpressionType();
    }

    @Override
    public PostgresConstant getExpectedValue() {
        return null;
    }
}

