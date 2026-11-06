/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.ast;

import sqlancer.tidb.TiDBSchema;
import sqlancer.tidb.ast.TiDBExpression;

public class TiDBTableReference
implements TiDBExpression {
    private final TiDBSchema.TiDBTable table;

    public TiDBTableReference(TiDBSchema.TiDBTable table) {
        this.table = table;
    }

    public TiDBSchema.TiDBTable getTable() {
        return this.table;
    }
}

