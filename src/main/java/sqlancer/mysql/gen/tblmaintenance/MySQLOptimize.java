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

public class MySQLOptimize {
    private final List<MySQLSchema.MySQLTable> tables;
    private final StringBuilder sb = new StringBuilder();

    public MySQLOptimize(List<MySQLSchema.MySQLTable> tables) {
        this.tables = tables;
    }

    public static SQLQueryAdapter optimize(MySQLGlobalState globalState) {
        return new MySQLOptimize(((MySQLSchema)globalState.getSchema()).getDatabaseTablesRandomSubsetNotEmpty()).optimize();
    }

    private SQLQueryAdapter optimize() {
        this.sb.append("OPTIMIZE");
        if (Randomly.getBoolean()) {
            this.sb.append(" ");
            this.sb.append(Randomly.fromOptions("NO_WRITE_TO_BINLOG", "LOCAL"));
        }
        this.sb.append(" TABLE ");
        this.sb.append(this.tables.stream().map(t -> t.getName()).collect(Collectors.joining(", ")));
        return new SQLQueryAdapter(this.sb.toString());
    }
}

