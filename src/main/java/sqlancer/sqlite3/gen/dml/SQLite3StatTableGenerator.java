/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.gen.dml;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.SQLConnection;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.sqlite3.SQLite3GlobalState;
import sqlancer.sqlite3.gen.dml.SQLite3DeleteGenerator;
import sqlancer.sqlite3.schema.SQLite3Schema;

public final class SQLite3StatTableGenerator {
    private final SQLite3GlobalState globalState;

    private SQLite3StatTableGenerator(SQLite3GlobalState globalState) {
        this.globalState = globalState;
    }

    public static SQLQueryAdapter getQuery(SQLite3GlobalState globalState) {
        return new SQLite3StatTableGenerator(globalState).getQuery();
    }

    private SQLQueryAdapter getQuery() {
        String indexName;
        ArrayList<SQLite3Schema.SQLite3Column> columns = new ArrayList<SQLite3Schema.SQLite3Column>();
        SQLite3Schema.SQLite3Table t = new SQLite3Schema.SQLite3Table("sqlite_stat1", columns, SQLite3Schema.SQLite3Table.TableKind.MAIN, false, false, false, false);
        if (Randomly.getBoolean()) {
            return SQLite3DeleteGenerator.deleteContent(this.globalState, t);
        }
        StringBuilder sb = new StringBuilder();
        sb.append("INSERT OR IGNORE INTO sqlite_stat1");
        try (Statement stat = ((SQLConnection)this.globalState.getConnection()).createStatement();
             ResultSet rs = stat.executeQuery("SELECT name FROM sqlite_master WHERE type='index' ORDER BY RANDOM() LIMIT 1;");){
            if (rs.isClosed()) {
                throw new IgnoreMeException();
            }
            indexName = rs.getString("name");
        }
        catch (SQLException e) {
            throw new IgnoreMeException();
        }
        sb.append(" VALUES");
        sb.append("('");
        sb.append(((SQLite3Schema.SQLite3Table)((SQLite3Schema)this.globalState.getSchema()).getRandomTable()).getName());
        sb.append("', ");
        sb.append("'");
        if (Randomly.getBoolean()) {
            sb.append(indexName);
        } else {
            sb.append(((SQLite3Schema.SQLite3Table)((SQLite3Schema)this.globalState.getSchema()).getRandomTable()).getName());
        }
        sb.append("'");
        sb.append(", '");
        for (int i = 0; i < Randomly.smallNumber(); ++i) {
            if (i != 0) {
                sb.append(" ");
            }
            if (Randomly.getBoolean()) {
                sb.append(this.globalState.getRandomly().getInteger());
                continue;
            }
            sb.append(Randomly.smallNumber());
        }
        if (Randomly.getBoolean()) {
            sb.append(" sz=");
            sb.append(this.globalState.getRandomly().getInteger());
        }
        if (Randomly.getBoolean()) {
            sb.append(" unordered");
        }
        if (Randomly.getBoolean()) {
            sb.append(" noskipscan");
        }
        sb.append("')");
        return new SQLQueryAdapter(sb.toString(), ExpectedErrors.from("no such table", "The database file is locked"));
    }
}

