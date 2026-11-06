/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.ast;

import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.ast.PostgresExpression;

public class PostgresColumnReference
implements PostgresExpression {
    private final PostgresSchema.PostgresColumn c;

    public PostgresColumnReference(PostgresSchema.PostgresColumn c) {
        this.c = c;
    }

    public PostgresSchema.PostgresColumn getColumn() {
        return this.c;
    }
}

