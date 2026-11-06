/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.ast;

import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.ast.PostgresExpression;

public class PostgresTableReference
implements PostgresExpression {
    private final PostgresSchema.PostgresTable table;

    public PostgresTableReference(PostgresSchema.PostgresTable table) {
        this.table = table;
    }

    public PostgresSchema.PostgresTable getTable() {
        return this.table;
    }
}

