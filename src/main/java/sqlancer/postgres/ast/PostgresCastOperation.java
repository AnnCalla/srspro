/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.ast;

import sqlancer.postgres.PostgresCompoundDataType;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.ast.PostgresConstant;
import sqlancer.postgres.ast.PostgresExpression;

public class PostgresCastOperation
implements PostgresExpression {
    private final PostgresExpression expression;
    private final PostgresCompoundDataType type;

    public PostgresCastOperation(PostgresExpression expression, PostgresCompoundDataType type) {
        if (expression == null) {
            throw new AssertionError();
        }
        this.expression = expression;
        this.type = type;
    }

    @Override
    public PostgresSchema.PostgresDataType getExpressionType() {
        return this.type.getDataType();
    }

    @Override
    public PostgresConstant getExpectedValue() {
        PostgresConstant expectedValue = this.expression.getExpectedValue();
        if (expectedValue == null) {
            return null;
        }
        return expectedValue.cast(this.type.getDataType());
    }

    public PostgresExpression getExpression() {
        return this.expression;
    }

    public PostgresSchema.PostgresDataType getType() {
        return this.type.getDataType();
    }

    public PostgresCompoundDataType getCompoundType() {
        return this.type;
    }
}

