/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.ast;

import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.ast.PostgresConstant;
import sqlancer.postgres.ast.PostgresExpression;

public class PostgresColumnValue
implements PostgresExpression {
    private final PostgresSchema.PostgresColumn c;
    private final PostgresConstant expectedValue;

    public PostgresColumnValue(PostgresSchema.PostgresColumn c, PostgresConstant expectedValue) {
        this.c = c;
        this.expectedValue = expectedValue;
    }

    @Override
    public PostgresSchema.PostgresDataType getExpressionType() {
        return (PostgresSchema.PostgresDataType)((Object)this.c.getType());
    }

    @Override
    public PostgresConstant getExpectedValue() {
        return this.expectedValue;
    }

    public static PostgresColumnValue create(PostgresSchema.PostgresColumn c, PostgresConstant expected) {
        return new PostgresColumnValue(c, expected);
    }

    public PostgresSchema.PostgresColumn getColumn() {
        return this.c;
    }
}

