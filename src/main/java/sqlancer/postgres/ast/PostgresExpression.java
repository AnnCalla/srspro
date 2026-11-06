/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.ast;

import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.ast.PostgresConstant;

public interface PostgresExpression {
    default public PostgresSchema.PostgresDataType getExpressionType() {
        return null;
    }

    default public PostgresConstant getExpectedValue() {
        return null;
    }
}

