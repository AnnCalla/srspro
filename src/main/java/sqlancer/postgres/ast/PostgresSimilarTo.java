/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.ast;

import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.ast.PostgresConstant;
import sqlancer.postgres.ast.PostgresExpression;

public class PostgresSimilarTo
implements PostgresExpression {
    private final PostgresExpression string;
    private final PostgresExpression similarTo;
    private final PostgresExpression escapeCharacter;

    public PostgresSimilarTo(PostgresExpression string, PostgresExpression similarTo, PostgresExpression escapeCharacter) {
        this.string = string;
        this.similarTo = similarTo;
        this.escapeCharacter = escapeCharacter;
    }

    public PostgresExpression getString() {
        return this.string;
    }

    public PostgresExpression getSimilarTo() {
        return this.similarTo;
    }

    public PostgresExpression getEscapeCharacter() {
        return this.escapeCharacter;
    }

    @Override
    public PostgresSchema.PostgresDataType getExpressionType() {
        return PostgresSchema.PostgresDataType.BOOLEAN;
    }

    @Override
    public PostgresConstant getExpectedValue() {
        return null;
    }
}

