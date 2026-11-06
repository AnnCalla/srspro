/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.duckdb.gen;

import sqlancer.Randomly;
import sqlancer.common.ast.newast.Node;
import sqlancer.common.gen.UntypedExpressionGenerator;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.duckdb.DuckDBErrors;
import sqlancer.duckdb.DuckDBProvider;
import sqlancer.duckdb.DuckDBSchema;
import sqlancer.duckdb.DuckDBToStringVisitor;
import sqlancer.duckdb.gen.DuckDBExpressionGenerator;

public final class DuckDBDeleteGenerator {
    private DuckDBDeleteGenerator() {
    }

    public static SQLQueryAdapter generate(DuckDBProvider.DuckDBGlobalState globalState) {
        StringBuilder sb = new StringBuilder("DELETE FROM ");
        ExpectedErrors errors = new ExpectedErrors();
        DuckDBSchema.DuckDBTable table = ((DuckDBSchema)globalState.getSchema()).getRandomTable(t -> !t.isView());
        sb.append(table.getName());
        if (Randomly.getBoolean()) {
            sb.append(" WHERE ");
            sb.append(DuckDBToStringVisitor.asString((Node)((UntypedExpressionGenerator)new DuckDBExpressionGenerator(globalState).setColumns(table.getColumns())).generateExpression()));
        }
        DuckDBErrors.addExpressionErrors(errors);
        return new SQLQueryAdapter(sb.toString(), errors);
    }
}

