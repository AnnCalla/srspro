/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.ast;

import sqlancer.tidb.TiDBSchema;
import sqlancer.tidb.ast.TiDBExpression;

public class TiDBColumnReference
implements TiDBExpression {
    private final TiDBSchema.TiDBColumn c;

    public TiDBColumnReference(TiDBSchema.TiDBColumn c) {
        this.c = c;
    }

    public TiDBSchema.TiDBColumn getColumn() {
        return this.c;
    }
}

