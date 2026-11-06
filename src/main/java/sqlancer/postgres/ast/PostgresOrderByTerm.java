/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.ast;

import sqlancer.Randomly;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.ast.PostgresConstant;
import sqlancer.postgres.ast.PostgresExpression;

public class PostgresOrderByTerm
implements PostgresExpression {
    private final PostgresOrder order;
    private final PostgresExpression expr;

    public PostgresOrderByTerm(PostgresExpression expr, PostgresOrder order) {
        this.expr = expr;
        this.order = order;
    }

    public PostgresOrder getOrder() {
        return this.order;
    }

    public PostgresExpression getExpr() {
        return this.expr;
    }

    @Override
    public PostgresConstant getExpectedValue() {
        throw new AssertionError(this);
    }

    @Override
    public PostgresSchema.PostgresDataType getExpressionType() {
        return null;
    }

    public static enum PostgresOrder {
        ASC,
        DESC;


        public static PostgresOrder getRandomOrder() {
            return Randomly.fromOptions(PostgresOrder.values());
        }
    }
}

