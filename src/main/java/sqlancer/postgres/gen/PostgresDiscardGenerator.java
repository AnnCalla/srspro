/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.gen;

import sqlancer.Randomly;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.postgres.PostgresGlobalState;
import sqlancer.postgres.PostgresSchema;

public final class PostgresDiscardGenerator {
    private PostgresDiscardGenerator() {
    }

    public static SQLQueryAdapter create(PostgresGlobalState globalState) {
        StringBuilder sb = new StringBuilder();
        sb.append("DISCARD ");
        boolean hasNonTempTables = ((PostgresSchema)globalState.getSchema()).getDatabaseTables().stream().anyMatch(t -> t.getTableType() == PostgresSchema.PostgresTable.TableType.STANDARD);
        final String what = hasNonTempTables ? Randomly.fromOptions("ALL", "PLANS", "SEQUENCES", "TEMPORARY", "TEMP") : Randomly.fromOptions("PLANS", "SEQUENCES");
        sb.append(what);
        return new SQLQueryAdapter(sb.toString(), ExpectedErrors.from("cannot run inside a transaction block")){

            @Override
            public boolean couldAffectSchema() {
                return PostgresDiscardGenerator.canDiscardTemporaryTables(what);
            }
        };
    }

    private static boolean canDiscardTemporaryTables(String what) {
        return what.contentEquals("TEMPORARY") || what.contentEquals("TEMP") || what.contentEquals("ALL");
    }
}

