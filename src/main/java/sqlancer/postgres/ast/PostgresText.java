/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.ast;

import sqlancer.postgres.ast.PostgresExpression;

public class PostgresText
implements PostgresExpression {
    private final String onCondition;

    public PostgresText(String condition) {
        this.onCondition = condition;
    }

    public String getString() {
        return this.onCondition;
    }
}

