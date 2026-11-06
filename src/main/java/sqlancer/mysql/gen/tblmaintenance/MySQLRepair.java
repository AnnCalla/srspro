/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.gen.tblmaintenance;

import java.util.List;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.mysql.MySQLGlobalState;
import sqlancer.mysql.MySQLSchema;

public class MySQLRepair {
    private final List<MySQLSchema.MySQLTable> tables;
    private final StringBuilder sb = new StringBuilder();

    public MySQLRepair(List<MySQLSchema.MySQLTable> tables) {
        this.tables = tables;
    }

    public static SQLQueryAdapter repair(MySQLGlobalState globalState) {
        List<MySQLSchema.MySQLTable> tables = ((MySQLSchema)globalState.getSchema()).getDatabaseTablesRandomSubsetNotEmpty();
        for (MySQLSchema.MySQLTable table : tables) {
            if (table.getEngine() != MySQLSchema.MySQLTable.MySQLEngine.MY_ISAM) continue;
            return new SQLQueryAdapter("SELECT 1");
        }
        return new MySQLRepair(tables).repair();
    }

    private SQLQueryAdapter repair() {
        this.sb.append("REPAIR");
        if (Randomly.getBoolean()) {
            this.sb.append(" ");
            this.sb.append(Randomly.fromOptions("NO_WRITE_TO_BINLOG", "LOCAL"));
        }
        this.sb.append(" TABLE ");
        this.sb.append(this.tables.stream().map(t -> t.getName()).collect(Collectors.joining(", ")));
        if (Randomly.getBoolean()) {
            this.sb.append(" QUICK");
        }
        if (Randomly.getBoolean()) {
            this.sb.append(" EXTENDED");
        }
        if (Randomly.getBoolean()) {
            this.sb.append(" USE_FRM");
        }
        return new SQLQueryAdapter(this.sb.toString());
    }
}

