/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.gen;

import sqlancer.Randomly;
import sqlancer.cockroachdb.CockroachDBProvider;
import sqlancer.cockroachdb.CockroachDBSchema;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;

public final class CockroachDBCreateStatisticsGenerator {
    private CockroachDBCreateStatisticsGenerator() {
    }

    public static SQLQueryAdapter create(CockroachDBProvider.CockroachDBGlobalState globalState) {
        CockroachDBSchema.CockroachDBTable randomTable = ((CockroachDBSchema)globalState.getSchema()).getRandomTable(t -> !t.isView());
        StringBuilder sb = new StringBuilder("CREATE STATISTICS s");
        sb.append(Randomly.smallNumber());
        if (Randomly.getBoolean()) {
            sb.append(" ON ");
            sb.append(((CockroachDBSchema.CockroachDBColumn)randomTable.getRandomColumn()).getName());
        }
        sb.append(" FROM ");
        sb.append(randomTable.getName());
        return new SQLQueryAdapter(sb.toString(), ExpectedErrors.from("overflow during Encode"));
    }
}

