/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.gen;

import java.sql.SQLException;
import java.util.List;
import sqlancer.Randomly;
import sqlancer.common.gen.AbstractUpdateGenerator;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.tidb.TiDBErrors;
import sqlancer.tidb.TiDBExpressionGenerator;
import sqlancer.tidb.TiDBProvider;
import sqlancer.tidb.TiDBSchema;
import sqlancer.tidb.ast.TiDBExpression;
import sqlancer.tidb.visitor.TiDBVisitor;

public final class TiDBUpdateGenerator
extends AbstractUpdateGenerator<TiDBSchema.TiDBColumn> {
    private final TiDBProvider.TiDBGlobalState globalState;
    private TiDBExpressionGenerator gen;

    private TiDBUpdateGenerator(TiDBProvider.TiDBGlobalState globalState) {
        this.globalState = globalState;
    }

    public static SQLQueryAdapter getQuery(TiDBProvider.TiDBGlobalState globalState) throws SQLException {
        return new TiDBUpdateGenerator(globalState).generate();
    }

    private SQLQueryAdapter generate() throws SQLException {
        TiDBSchema.TiDBTable table = ((TiDBSchema)this.globalState.getSchema()).getRandomTable(t -> !t.isView());
        List columns = table.getRandomNonEmptyColumnSubset();
        this.gen = (TiDBExpressionGenerator)new TiDBExpressionGenerator(this.globalState).setColumns(table.getColumns());
        this.sb.append("UPDATE ");
        this.sb.append(table.getName());
        this.sb.append(" SET ");
        this.updateColumns(columns);
        if (Randomly.getBoolean()) {
            this.sb.append(" WHERE ");
            TiDBErrors.addExpressionErrors(this.errors);
            this.sb.append(TiDBVisitor.asString((TiDBExpression)this.gen.generateExpression()));
        }
        TiDBErrors.addInsertErrors(this.errors);
        return new SQLQueryAdapter(this.sb.toString(), this.errors);
    }

    @Override
    protected void updateValue(TiDBSchema.TiDBColumn column) {
        if (Randomly.getBoolean()) {
            this.sb.append(this.gen.generateConstant());
        } else {
            this.sb.append(TiDBVisitor.asString((TiDBExpression)this.gen.generateExpression()));
            TiDBErrors.addExpressionErrors(this.errors);
        }
    }
}

