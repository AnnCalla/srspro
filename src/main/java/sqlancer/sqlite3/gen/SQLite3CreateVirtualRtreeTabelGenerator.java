/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.gen;

import java.util.ArrayList;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.common.DBMSCommon;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.sqlite3.SQLite3GlobalState;
import sqlancer.sqlite3.SQLite3Options;
import sqlancer.sqlite3.gen.SQLite3ColumnBuilder;
import sqlancer.sqlite3.gen.SQLite3Common;
import sqlancer.sqlite3.schema.SQLite3Schema;

public final class SQLite3CreateVirtualRtreeTabelGenerator {
    private SQLite3CreateVirtualRtreeTabelGenerator() {
    }

    public static SQLQueryAdapter createRandomTableStatement(SQLite3GlobalState globalState) {
        if (((SQLite3Schema)globalState.getSchema()).getTables().getTables().size() > ((SQLite3Options)globalState.getDbmsSpecificOptions()).maxNumTables) {
            throw new IgnoreMeException();
        }
        return SQLite3CreateVirtualRtreeTabelGenerator.createTableStatement(((SQLite3Schema)globalState.getSchema()).getFreeRtreeTableName(), globalState);
    }

    public static SQLQueryAdapter createTableStatement(String rTreeTableName, SQLite3GlobalState globalState) {
        int i;
        ExpectedErrors errors = new ExpectedErrors();
        ArrayList<SQLite3Schema.SQLite3Column> columns = new ArrayList<SQLite3Schema.SQLite3Column>();
        StringBuilder sb = new StringBuilder("CREATE VIRTUAL TABLE ");
        sb.append(rTreeTableName);
        sb.append(" USING ");
        sb.append(Randomly.fromOptions("rtree_i32", "rtree"));
        sb.append("(");
        int size = 3 + Randomly.smallNumber();
        for (i = 0; i < size; ++i) {
            if (i != 0) {
                sb.append(", ");
            }
            SQLite3Schema.SQLite3Column c = SQLite3Common.createColumn(i);
            columns.add(c);
            sb.append(c.getName());
        }
        for (i = 0; i < Randomly.smallNumber(); ++i) {
            sb.append(", ");
            sb.append("+");
            String columnName = DBMSCommon.createColumnName(size + i);
            SQLite3ColumnBuilder columnBuilder = new SQLite3ColumnBuilder().allowPrimaryKey(false).allowNotNull(false).allowUnique(false).allowCheck(false);
            String c = columnBuilder.createColumn(columnName, globalState, columns);
            sb.append(c);
            sb.append(" ");
        }
        errors.add("virtual tables cannot use computed columns");
        sb.append(")");
        errors.add("Wrong number of columns for an rtree table");
        errors.add("Too many columns for an rtree table");
        return new SQLQueryAdapter(sb.toString(), errors, true);
    }
}

