/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.ast;

import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.ast.PostgresConstant;
import sqlancer.postgres.ast.PostgresExpression;

public class PostgresPostfixText
implements PostgresExpression {
    private final PostgresExpression expr;
    private final String text;
    private final PostgresConstant expectedValue;
    private final PostgresSchema.PostgresDataType type;

    public PostgresPostfixText(PostgresExpression expr, String text, PostgresConstant expectedValue, PostgresSchema.PostgresDataType type) {
        this.expr = expr;
        this.text = text;
        this.expectedValue = expectedValue;
        this.type = type;
    }

    public PostgresExpression getExpr() {
        return this.expr;
    }

    public String getText() {
        return this.text;
    }

    @Override
    public PostgresConstant getExpectedValue() {
        return this.expectedValue;
    }

    @Override
    public PostgresSchema.PostgresDataType getExpressionType() {
        return this.type;
    }
}

