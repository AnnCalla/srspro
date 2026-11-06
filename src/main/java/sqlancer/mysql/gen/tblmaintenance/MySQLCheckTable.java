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

public class MySQLCheckTable {
    private final List<MySQLSchema.MySQLTable> tables;
    private final StringBuilder sb = new StringBuilder();

    public MySQLCheckTable(List<MySQLSchema.MySQLTable> tables) {
        this.tables = tables;
    }

    public static SQLQueryAdapter check(MySQLGlobalState globalState) {
        return new MySQLCheckTable(((MySQLSchema)globalState.getSchema()).getDatabaseTablesRandomSubsetNotEmpty()).generate();
    }

    private SQLQueryAdapter generate() {
        this.sb.append("CHECK TABLE ");
        this.sb.append(this.tables.stream().map(t -> t.getName()).collect(Collectors.joining(", ")));
        this.sb.append(" ");
        List<String> options = Randomly.subset("FOR UPGRADE", "QUICK", "FAST", "MEDIUM", "EXTENDED", "CHANGED");
        this.sb.append(options.stream().collect(Collectors.joining(" ")));
        return new SQLQueryAdapter(this.sb.toString());
    }
}

