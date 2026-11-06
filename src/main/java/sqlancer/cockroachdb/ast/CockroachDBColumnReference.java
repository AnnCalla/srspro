/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.ast;

import sqlancer.cockroachdb.CockroachDBSchema;
import sqlancer.cockroachdb.ast.CockroachDBExpression;

public class CockroachDBColumnReference
implements CockroachDBExpression {
    private final CockroachDBSchema.CockroachDBColumn c;

    public CockroachDBColumnReference(CockroachDBSchema.CockroachDBColumn c) {
        this.c = c;
    }

    public CockroachDBSchema.CockroachDBColumn getColumn() {
        return this.c;
    }
}

