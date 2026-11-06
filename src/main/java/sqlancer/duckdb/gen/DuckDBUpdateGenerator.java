/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.duckdb.gen;

import java.util.List;
import sqlancer.Randomly;
import sqlancer.common.ast.newast.Node;
import sqlancer.common.gen.AbstractUpdateGenerator;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.duckdb.DuckDBErrors;
import sqlancer.duckdb.DuckDBProvider;
import sqlancer.duckdb.DuckDBSchema;
import sqlancer.duckdb.DuckDBToStringVisitor;
import sqlancer.duckdb.ast.DuckDBExpression;
import sqlancer.duckdb.gen.DuckDBExpressionGenerator;

public final class DuckDBUpdateGenerator
extends AbstractUpdateGenerator<DuckDBSchema.DuckDBColumn> {
    private final DuckDBProvider.DuckDBGlobalState globalState;
    private DuckDBExpressionGenerator gen;

    private DuckDBUpdateGenerator(DuckDBProvider.DuckDBGlobalState globalState) {
        this.globalState = globalState;
    }

    public static SQLQueryAdapter getQuery(DuckDBProvider.DuckDBGlobalState globalState) {
        return new DuckDBUpdateGenerator(globalState).generate();
    }

    private SQLQueryAdapter generate() {
        DuckDBSchema.DuckDBTable table = ((DuckDBSchema)this.globalState.getSchema()).getRandomTable(t -> !t.isView());
        List columns = table.getRandomNonEmptyColumnSubset();
        this.gen = (DuckDBExpressionGenerator)new DuckDBExpressionGenerator(this.globalState).setColumns(table.getColumns());
        this.sb.append("UPDATE ");
        this.sb.append(table.getName());
        this.sb.append(" SET ");
        this.updateColumns(columns);
        DuckDBErrors.addInsertErrors(this.errors);
        return new SQLQueryAdapter(this.sb.toString(), this.errors);
    }

    @Override
    protected void updateValue(DuckDBSchema.DuckDBColumn column) {
        Object expr;
        if (Randomly.getBooleanWithSmallProbability()) {
            expr = (Node)this.gen.generateExpression();
            DuckDBErrors.addExpressionErrors(this.errors);
        } else {
            expr = this.gen.generateConstant();
        }
        this.sb.append(DuckDBToStringVisitor.asString((Node<DuckDBExpression>)expr));
    }
}

