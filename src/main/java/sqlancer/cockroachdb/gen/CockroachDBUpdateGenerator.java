/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.gen;

import java.util.List;
import sqlancer.Randomly;
import sqlancer.cockroachdb.CockroachDBErrors;
import sqlancer.cockroachdb.CockroachDBProvider;
import sqlancer.cockroachdb.CockroachDBSchema;
import sqlancer.cockroachdb.CockroachDBVisitor;
import sqlancer.cockroachdb.gen.CockroachDBExpressionGenerator;
import sqlancer.common.gen.AbstractUpdateGenerator;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.common.schema.TableIndex;

public final class CockroachDBUpdateGenerator
extends AbstractUpdateGenerator<CockroachDBSchema.CockroachDBColumn> {
    private final CockroachDBProvider.CockroachDBGlobalState globalState;
    private CockroachDBExpressionGenerator gen;

    private CockroachDBUpdateGenerator(CockroachDBProvider.CockroachDBGlobalState globalState) {
        this.globalState = globalState;
    }

    public static SQLQueryAdapter gen(CockroachDBProvider.CockroachDBGlobalState globalState) {
        return new CockroachDBUpdateGenerator(globalState).generate();
    }

    private SQLQueryAdapter generate() {
        CockroachDBSchema.CockroachDBTable table = ((CockroachDBSchema)this.globalState.getSchema()).getRandomTable(t -> !t.isView());
        List columns = table.getRandomNonEmptyColumnSubset();
        this.gen = (CockroachDBExpressionGenerator)new CockroachDBExpressionGenerator(this.globalState).setColumns(columns);
        this.sb.append("UPDATE ");
        this.sb.append(table.getName());
        if (Randomly.getBoolean()) {
            this.sb.append("@{FORCE_INDEX=");
            this.sb.append(((TableIndex)Randomly.fromList(table.getIndexes())).getIndexName());
            this.sb.append("}");
        }
        this.sb.append(" SET ");
        this.updateColumns(columns);
        if (Randomly.getBoolean()) {
            this.sb.append(" WHERE ");
            this.sb.append(CockroachDBVisitor.asString(this.gen.generateExpression(CockroachDBSchema.CockroachDBDataType.BOOL.get())));
        }
        this.errors.add("violates unique constraint");
        this.errors.add("violates not-null constraint");
        this.errors.add("violates foreign key constraint");
        this.errors.add("UPDATE without WHERE clause (sql_safe_updates = true)");
        this.errors.add("numeric constant out of int64 range");
        this.errors.add("failed to satisfy CHECK constraint");
        this.errors.add("cannot write directly to computed column");
        CockroachDBErrors.addExpressionErrors(this.errors);
        CockroachDBErrors.addTransactionErrors(this.errors);
        return new SQLQueryAdapter(this.sb.toString(), this.errors);
    }

    @Override
    protected void updateValue(CockroachDBSchema.CockroachDBColumn column) {
        this.sb.append(CockroachDBVisitor.asString(this.gen.generateExpression((CockroachDBSchema.CockroachDBCompositeDataType)column.getType())));
    }
}

