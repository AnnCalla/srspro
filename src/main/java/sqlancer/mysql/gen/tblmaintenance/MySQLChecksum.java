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

public class MySQLChecksum {
    private final List<MySQLSchema.MySQLTable> tables;
    private final StringBuilder sb = new StringBuilder();

    public MySQLChecksum(List<MySQLSchema.MySQLTable> tables) {
        this.tables = tables;
    }

    public static SQLQueryAdapter checksum(MySQLGlobalState globalState) {
        return new MySQLChecksum(((MySQLSchema)globalState.getSchema()).getDatabaseTablesRandomSubsetNotEmpty()).checksum();
    }

    private SQLQueryAdapter checksum() {
        this.sb.append("CHECKSUM TABLE ");
        this.sb.append(this.tables.stream().map(t -> t.getName()).collect(Collectors.joining(", ")));
        if (Randomly.getBoolean()) {
            this.sb.append(" ");
            this.sb.append(Randomly.fromOptions("QUICK", "EXTENDED"));
        }
        return new SQLQueryAdapter(this.sb.toString());
    }
}

