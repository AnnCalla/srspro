/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.gen;

import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.tidb.TiDBProvider;
import sqlancer.tidb.TiDBSchema;

public final class TiDBDropTableGenerator {
    private TiDBDropTableGenerator() {
    }

    public static SQLQueryAdapter dropTable(TiDBProvider.TiDBGlobalState globalState) {
        if (((TiDBSchema)globalState.getSchema()).getTables(t -> !t.isView()).size() <= 1) {
            throw new IgnoreMeException();
        }
        StringBuilder sb = new StringBuilder("DROP TABLE ");
        if (Randomly.getBoolean()) {
            sb.append("IF EXISTS ");
        }
        sb.append(((TiDBSchema)globalState.getSchema()).getRandomTableOrBailout(t -> !t.isView()).getName());
        return new SQLQueryAdapter(sb.toString(), null, true);
    }
}

