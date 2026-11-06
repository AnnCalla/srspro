/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.gen;

import java.sql.SQLException;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.tidb.TiDBErrors;
import sqlancer.tidb.TiDBExpressionGenerator;
import sqlancer.tidb.TiDBProvider;
import sqlancer.tidb.TiDBSchema;
import sqlancer.tidb.ast.TiDBExpression;
import sqlancer.tidb.visitor.TiDBVisitor;

public class TiDBInsertGenerator {
    private final TiDBProvider.TiDBGlobalState globalState;
    private final ExpectedErrors errors = new ExpectedErrors();
    private TiDBExpressionGenerator gen;

    public TiDBInsertGenerator(TiDBProvider.TiDBGlobalState globalState) {
        this.globalState = globalState;
        TiDBErrors.addInsertErrors(this.errors);
    }

    public static SQLQueryAdapter getQuery(TiDBProvider.TiDBGlobalState globalState) throws SQLException {
        TiDBSchema.TiDBTable table = ((TiDBSchema)globalState.getSchema()).getRandomTable(t -> !t.isView());
        return new TiDBInsertGenerator(globalState).get(table);
    }

    public static SQLQueryAdapter getQuery(TiDBProvider.TiDBGlobalState globalState, TiDBSchema.TiDBTable table) {
        return new TiDBInsertGenerator(globalState).get(table);
    }

    private SQLQueryAdapter get(TiDBSchema.TiDBTable table) {
        this.gen = (TiDBExpressionGenerator)new TiDBExpressionGenerator(this.globalState).setColumns(table.getColumns());
        StringBuilder sb = new StringBuilder();
        boolean isInsert = Randomly.getBoolean();
        if (isInsert) {
            sb.append("INSERT");
        } else {
            sb.append("REPLACE");
        }
        if (Randomly.getBooleanWithRatherLowProbability()) {
            sb.append(" ");
            sb.append(Randomly.fromOptions("LOW_PRIORITY", "HIGH_PRIORITY", "DELAYED"));
        }
        if (isInsert && Randomly.getBoolean()) {
            sb.append(" IGNORE ");
        }
        sb.append(" INTO ");
        sb.append(table.getName());
        if (Randomly.getBoolean()) {
            sb.append(" VALUES ");
            List<TiDBSchema.TiDBColumn> columns = table.getColumns();
            this.insertColumns(sb, columns);
        } else {
            List<TiDBSchema.TiDBColumn> columnSubset = table.getRandomNonEmptyColumnSubset();
            sb.append("(");
            sb.append(columnSubset.stream().map(c -> c.getName()).collect(Collectors.joining(", ")));
            sb.append(") VALUES ");
            this.insertColumns(sb, columnSubset);
        }
        if (isInsert && Randomly.getBoolean()) {
            sb.append(" ON DUPLICATE KEY UPDATE ");
            sb.append(((TiDBSchema.TiDBColumn)table.getRandomColumn()).getName());
            sb.append("=");
            sb.append(TiDBVisitor.asString((TiDBExpression)this.gen.generateExpression()));
        }
        this.errors.add("Illegal mix of collations");
        return new SQLQueryAdapter(sb.toString(), this.errors);
    }

    private void insertColumns(StringBuilder sb, List<TiDBSchema.TiDBColumn> columns) {
        for (int nrRows = 0; nrRows < Randomly.smallNumber() + 1; ++nrRows) {
            if (nrRows != 0) {
                sb.append(", ");
            }
            sb.append("(");
            int i = 0;
            for (TiDBSchema.TiDBColumn c : columns) {
                if (i++ != 0) {
                    sb.append(", ");
                }
                sb.append(TiDBVisitor.asString(this.gen.generateConstant(((TiDBSchema.TiDBCompositeDataType)c.getType()).getPrimitiveDataType())));
            }
            sb.append(")");
        }
    }
}

