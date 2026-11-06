/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.gen.ddl;

import sqlancer.Randomly;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.sqlite3.SQLite3GlobalState;
import sqlancer.sqlite3.schema.SQLite3Schema;

public final class SQLite3DropIndexGenerator {
    private SQLite3DropIndexGenerator() {
    }

    public static SQLQueryAdapter dropIndex(SQLite3GlobalState globalState) {
        String indexName = ((SQLite3Schema)globalState.getSchema()).getRandomIndexOrBailout();
        StringBuilder sb = new StringBuilder();
        sb.append("DROP INDEX ");
        if (Randomly.getBoolean()) {
            sb.append("IF EXISTS ");
        }
        sb.append('\"');
        sb.append(indexName);
        sb.append('\"');
        return new SQLQueryAdapter(sb.toString(), ExpectedErrors.from("[SQLITE_ERROR] SQL error or missing database (index associated with UNIQUE or PRIMARY KEY constraint cannot be dropped)"), true);
    }
}

