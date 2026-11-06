/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.ast;

import sqlancer.cockroachdb.CockroachDBSchema;
import sqlancer.cockroachdb.ast.CockroachDBExpression;

public class CockroachDBTableReference
implements CockroachDBExpression {
    private final CockroachDBSchema.CockroachDBTable table;

    public CockroachDBTableReference(CockroachDBSchema.CockroachDBTable table) {
        this.table = table;
    }

    public CockroachDBSchema.CockroachDBTable getTable() {
        return this.table;
    }
}

