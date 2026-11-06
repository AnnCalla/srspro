/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.duckdb.gen;

import java.util.List;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.common.ast.newast.Node;
import sqlancer.common.gen.AbstractInsertGenerator;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.duckdb.DuckDBErrors;
import sqlancer.duckdb.DuckDBProvider;
import sqlancer.duckdb.DuckDBSchema;
import sqlancer.duckdb.DuckDBToStringVisitor;
import sqlancer.duckdb.ast.DuckDBExpression;
import sqlancer.duckdb.gen.DuckDBExpressionGenerator;

public class DuckDBInsertGenerator
extends AbstractInsertGenerator<DuckDBSchema.DuckDBColumn> {
    private final DuckDBProvider.DuckDBGlobalState globalState;
    private final ExpectedErrors errors = new ExpectedErrors();

    public DuckDBInsertGenerator(DuckDBProvider.DuckDBGlobalState globalState) {
        this.globalState = globalState;
    }

    public static SQLQueryAdapter getQuery(DuckDBProvider.DuckDBGlobalState globalState) {
        return new DuckDBInsertGenerator(globalState).generate();
    }

    private SQLQueryAdapter generate() {
        this.sb.append("INSERT INTO ");
        DuckDBSchema.DuckDBTable table = ((DuckDBSchema)this.globalState.getSchema()).getRandomTable(t -> !t.isView());
        List<DuckDBSchema.DuckDBColumn> columns = table.getRandomNonEmptyColumnSubset();
        this.sb.append(table.getName());
        this.sb.append("(");
        this.sb.append(columns.stream().map(c -> c.getName()).collect(Collectors.joining(", ")));
        this.sb.append(")");
        this.sb.append(" VALUES ");
        this.insertColumns(columns);
        DuckDBErrors.addInsertErrors(this.errors);
        return new SQLQueryAdapter(this.sb.toString(), this.errors);
    }

    @Override
    protected void insertValue(DuckDBSchema.DuckDBColumn columnDuckDB) {
        if (Randomly.getBooleanWithRatherLowProbability()) {
            this.sb.append("DEFAULT");
        } else {
            this.sb.append(DuckDBToStringVisitor.asString((Node<DuckDBExpression>)new DuckDBExpressionGenerator(this.globalState).generateConstant()));
        }
    }

    public static SQLQueryAdapter insert(DuckDBProvider.DuckDBGlobalState globalState, DuckDBSchema.DuckDBTable table) {
        DuckDBExpressionGenerator gen = new DuckDBExpressionGenerator(globalState);
        ExpectedErrors errors = new ExpectedErrors();
        DuckDBErrors.addExpressionErrors(errors);
        StringBuilder sb = new StringBuilder();
        sb.append("INSERT INTO ");
        List<DuckDBSchema.DuckDBColumn> columns = table.getRandomNonEmptyColumnSubset();
        sb.append(table.getName());
        sb.append("(");
        sb.append(columns.stream().map(c -> c.getName()).collect(Collectors.joining(", ")));
        sb.append(")");
        sb.append(" VALUES ");
        for (int nrRows = 0; nrRows < Randomly.smallNumber() + 1; ++nrRows) {
            if (nrRows != 0) {
                sb.append(", ");
            }
            sb.append("(");
            for (int nrColumn = 0; nrColumn < columns.size(); ++nrColumn) {
                if (nrColumn != 0) {
                    sb.append(", ");
                }
                sb.append(DuckDBToStringVisitor.asString((Node<DuckDBExpression>)gen.generateConstant()));
            }
            sb.append(")");
        }
        DuckDBErrors.addInsertErrors(errors);
        return new SQLQueryAdapter(sb.toString(), errors);
    }
}

