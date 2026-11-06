/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.gen;

import java.util.Arrays;
import java.util.List;
import sqlancer.Randomly;
import sqlancer.common.gen.AbstractUpdateGenerator;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.postgres.PostgresGlobalState;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.PostgresVisitor;
import sqlancer.postgres.ast.PostgresExpression;
import sqlancer.postgres.gen.PostgresCommon;
import sqlancer.postgres.gen.PostgresExpressionGenerator;

public final class PostgresUpdateGenerator
extends AbstractUpdateGenerator<PostgresSchema.PostgresColumn> {
    private final PostgresGlobalState globalState;
    private PostgresSchema.PostgresTable randomTable;

    private PostgresUpdateGenerator(PostgresGlobalState globalState) {
        this.globalState = globalState;
        this.errors.addAll(Arrays.asList("conflicting key value violates exclusion constraint", "reached maximum value of sequence", "violates foreign key constraint", "violates not-null constraint", "violates unique constraint", "out of range", "cannot cast", "must be type boolean", "is not unique", " bit string too long", "can only be updated to DEFAULT", "division by zero", "You might need to add explicit type casts.", "invalid regular expression", "View columns that are not columns of their base relation are not updatable"));
    }

    public static SQLQueryAdapter create(PostgresGlobalState globalState) {
        return new PostgresUpdateGenerator(globalState).generate();
    }

    private SQLQueryAdapter generate() {
        this.randomTable = ((PostgresSchema)this.globalState.getSchema()).getRandomTable(t -> t.isInsertable());
        List columns = this.randomTable.getRandomNonEmptyColumnSubset();
        this.sb.append("UPDATE ");
        this.sb.append(this.randomTable.getName());
        this.sb.append(" SET ");
        this.errors.add("multiple assignments to same column");
        this.errors.add("new row violates check option for view");
        PostgresCommon.addCommonInsertUpdateErrors(this.errors);
        this.updateColumns(columns);
        this.errors.add("invalid input syntax for ");
        this.errors.add("operator does not exist: text = boolean");
        this.errors.add("violates check constraint");
        this.errors.add("could not determine which collation to use for string comparison");
        this.errors.add("but expression is of type");
        PostgresCommon.addCommonExpressionErrors(this.errors);
        if (!Randomly.getBooleanWithSmallProbability()) {
            this.sb.append(" WHERE ");
            PostgresExpression where = PostgresExpressionGenerator.generateExpression(this.globalState, this.randomTable.getColumns(), PostgresSchema.PostgresDataType.BOOLEAN);
            this.sb.append(PostgresVisitor.asString(where));
        }
        return new SQLQueryAdapter(this.sb.toString(), this.errors, true);
    }

    @Override
    protected void updateValue(PostgresSchema.PostgresColumn column) {
        if (!Randomly.getBoolean()) {
            PostgresExpression constant = PostgresExpressionGenerator.generateConstant(this.globalState.getRandomly(), (PostgresSchema.PostgresDataType)((Object)column.getType()));
            this.sb.append(PostgresVisitor.asString(constant));
        } else if (Randomly.getBoolean()) {
            this.sb.append("DEFAULT");
        } else {
            this.sb.append("(");
            PostgresExpression expr = PostgresExpressionGenerator.generateExpression(this.globalState, this.randomTable.getColumns(), (PostgresSchema.PostgresDataType)((Object)column.getType()));
            this.sb.append(PostgresVisitor.asString(expr));
            this.sb.append(")");
        }
    }
}

