/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.gen;

import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.tidb.TiDBProvider;
import sqlancer.tidb.TiDBSchema;

public final class TiDBDropViewGenerator {
    private TiDBDropViewGenerator() {
    }

    public static SQLQueryAdapter dropView(TiDBProvider.TiDBGlobalState globalState) {
        if (((TiDBSchema)globalState.getSchema()).getTables(t -> t.isView()).size() == 0) {
            throw new IgnoreMeException();
        }
        StringBuilder sb = new StringBuilder("DROP VIEW ");
        if (Randomly.getBoolean()) {
            sb.append("IF EXISTS ");
        }
        sb.append(((TiDBSchema)globalState.getSchema()).getRandomTableOrBailout(t -> t.isView()).getName());
        return new SQLQueryAdapter(sb.toString(), null, true);
    }
}

