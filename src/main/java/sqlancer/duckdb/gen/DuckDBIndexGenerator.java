/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.duckdb.gen;

import java.util.List;
import sqlancer.Randomly;
import sqlancer.common.ast.newast.Node;
import sqlancer.common.gen.UntypedExpressionGenerator;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.duckdb.DuckDBOptions;
import sqlancer.duckdb.DuckDBProvider;
import sqlancer.duckdb.DuckDBSchema;
import sqlancer.duckdb.DuckDBToStringVisitor;
import sqlancer.duckdb.gen.DuckDBExpressionGenerator;

public final class DuckDBIndexGenerator {
    private DuckDBIndexGenerator() {
    }

    public static SQLQueryAdapter getQuery(DuckDBProvider.DuckDBGlobalState globalState) {
        ExpectedErrors errors = new ExpectedErrors();
        StringBuilder sb = new StringBuilder();
        sb.append("CREATE ");
        if (Randomly.getBoolean()) {
            errors.add("Cant create unique index, table contains duplicate data on indexed column(s)");
            errors.add("Data contains duplicates on indexed column(s)");
            sb.append("UNIQUE ");
        }
        sb.append("INDEX ");
        sb.append(Randomly.fromOptions("i0", "i1", "i2", "i3", "i4"));
        sb.append(" ON ");
        DuckDBSchema.DuckDBTable table = ((DuckDBSchema)globalState.getSchema()).getRandomTable(t -> !t.isView());
        sb.append(table.getName());
        sb.append("(");
        List columns = table.getRandomNonEmptyColumnSubset();
        for (int i = 0; i < columns.size(); ++i) {
            if (i != 0) {
                sb.append(", ");
            }
            sb.append(((DuckDBSchema.DuckDBColumn)columns.get(i)).getName());
            sb.append(" ");
            if (!Randomly.getBooleanWithRatherLowProbability()) continue;
            sb.append(Randomly.fromOptions("ASC", "DESC"));
        }
        sb.append(")");
        if (!globalState.getState().databaseVersion.equals("v1.0.0") && Randomly.getBoolean()) {
            sb.append(" WHERE ");
            Node expr = (Node)((UntypedExpressionGenerator)new DuckDBExpressionGenerator(globalState).setColumns(table.getColumns())).generateExpression();
            sb.append(DuckDBToStringVisitor.asString(expr));
        }
        errors.add("already exists!");
        if (((DuckDBOptions)globalState.getDbmsSpecificOptions()).testRowid) {
            errors.add("Cannot create an index on the rowid!");
        }
        return new SQLQueryAdapter(sb.toString(), errors, true);
    }
}

