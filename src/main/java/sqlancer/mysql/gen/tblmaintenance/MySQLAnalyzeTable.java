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

public class MySQLAnalyzeTable {
    private final List<MySQLSchema.MySQLTable> tables;
    private final StringBuilder sb = new StringBuilder();
    private final Randomly r;

    public MySQLAnalyzeTable(List<MySQLSchema.MySQLTable> tables, Randomly r) {
        this.tables = tables;
        this.r = r;
    }

    public static SQLQueryAdapter analyze(MySQLGlobalState globalState) {
        return new MySQLAnalyzeTable(((MySQLSchema)globalState.getSchema()).getDatabaseTablesRandomSubsetNotEmpty(), globalState.getRandomly()).generate();
    }

    private SQLQueryAdapter generate() {
        this.sb.append("ANALYZE ");
        if (Randomly.getBoolean()) {
            this.sb.append(Randomly.fromOptions("NO_WRITE_TO_BINLOG", "LOCAL"));
        }
        this.sb.append(" TABLE ");
        if (Randomly.getBoolean()) {
            this.analyzeWithoutHistogram();
        } else if (Randomly.getBoolean()) {
            this.dropHistogram();
        } else {
            this.updateHistogram();
        }
        return new SQLQueryAdapter(this.sb.toString());
    }

    private void analyzeWithoutHistogram() {
        this.sb.append(this.tables.stream().map(t -> t.getName()).collect(Collectors.joining(", ")));
    }

    private void updateHistogram() {
        MySQLSchema.MySQLTable table = Randomly.fromList(this.tables);
        this.sb.append(table.getName());
        this.sb.append(" UPDATE HISTOGRAM ON ");
        List<MySQLSchema.MySQLColumn> columns = table.getRandomNonEmptyColumnSubset();
        this.sb.append(columns.stream().map(c -> c.getName()).collect(Collectors.joining(", ")));
        if (Randomly.getBoolean()) {
            this.sb.append(" WITH ");
            this.sb.append(this.r.getInteger(1, 1024));
            this.sb.append(" BUCKETS");
        }
    }

    private void dropHistogram() {
        MySQLSchema.MySQLTable table = Randomly.fromList(this.tables);
        this.sb.append(table.getName());
        this.sb.append(" DROP HISTOGRAM ON ");
        List<MySQLSchema.MySQLColumn> columns = table.getRandomNonEmptyColumnSubset();
        this.sb.append(columns.stream().map(c -> c.getName()).collect(Collectors.joining(", ")));
    }
}

