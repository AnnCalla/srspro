/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.gen.admin;

import java.util.List;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.mysql.MySQLGlobalState;
import sqlancer.mysql.MySQLSchema;

public class MySQLFlush {
    private final List<MySQLSchema.MySQLTable> tables;
    private final StringBuilder sb = new StringBuilder();

    public MySQLFlush(List<MySQLSchema.MySQLTable> tables) {
        this.tables = tables;
    }

    public static SQLQueryAdapter create(MySQLGlobalState globalState) {
        return new MySQLFlush(((MySQLSchema)globalState.getSchema()).getDatabaseTablesRandomSubsetNotEmpty()).generate();
    }

    private SQLQueryAdapter generate() {
        this.sb.append("FLUSH");
        if (Randomly.getBoolean()) {
            this.sb.append(" ");
            this.sb.append(Randomly.fromOptions("NO_WRITE_TO_BINLOG", "LOCAL"));
            this.sb.append(" ");
            List<String> options = Randomly.nonEmptySubset("BINARY LOGS", "ENGINE LOGS", "ERROR LOGS", "GENERAL LOGS", "HOSTS", "LOGS", "PRIVILEGES", "OPTIMIZER_COSTS", "RELAY LOGS", "SLOW LOGS", "STATUS", "USER_RESOURCES");
            this.sb.append(options.stream().collect(Collectors.joining(", ")));
        } else {
            this.sb.append(" ");
            this.sb.append("TABLES");
            if (Randomly.getBoolean()) {
                this.sb.append(" ");
                this.sb.append(this.tables.stream().map(t -> t.getName()).collect(Collectors.joining(", ")));
            }
        }
        return new SQLQueryAdapter(this.sb.toString());
    }
}

