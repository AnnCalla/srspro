/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.gen;

import sqlancer.Randomly;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.sqlite3.SQLite3GlobalState;
import sqlancer.sqlite3.schema.SQLite3Schema;

public final class SQLite3AnalyzeGenerator {
    private SQLite3AnalyzeGenerator() {
    }

    public static SQLQueryAdapter generateAnalyze(SQLite3GlobalState globalState) {
        StringBuilder sb = new StringBuilder("ANALYZE");
        if (Randomly.getBoolean()) {
            sb.append(" ");
            switch (Randomly.fromOptions(AnalyzeTarget.values())) {
                case INDEX: {
                    sb.append(((SQLite3Schema)globalState.getSchema()).getRandomIndexOrBailout());
                    break;
                }
                case SCHEMA: {
                    sb.append(Randomly.fromOptions("main", "temp"));
                    break;
                }
                case SQL_MASTER: {
                    sb.append("sqlite_master");
                    break;
                }
                case TABLE: {
                    sb.append(((SQLite3Schema.SQLite3Table)((SQLite3Schema)globalState.getSchema()).getRandomTableOrBailout()).getName());
                    break;
                }
                default: {
                    throw new AssertionError();
                }
            }
        }
        return new SQLQueryAdapter(sb.toString(), ExpectedErrors.from("The database file is locked"));
    }

    private static enum AnalyzeTarget {
        SCHEMA,
        TABLE,
        INDEX,
        SQL_MASTER;

    }
}

