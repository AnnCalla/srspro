/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.duckdb.gen;

import sqlancer.Randomly;
import sqlancer.common.ast.newast.Node;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.duckdb.DuckDBErrors;
import sqlancer.duckdb.DuckDBProvider;
import sqlancer.duckdb.DuckDBSchema;
import sqlancer.duckdb.DuckDBToStringVisitor;
import sqlancer.duckdb.gen.DuckDBExpressionGenerator;

public final class DuckDBAlterTableGenerator {
    private DuckDBAlterTableGenerator() {
    }

    public static SQLQueryAdapter getQuery(DuckDBProvider.DuckDBGlobalState globalState) {
        ExpectedErrors errors = new ExpectedErrors();
        errors.add(" does not have a column with name \"rowid\"");
        errors.add("Table does not contain column rowid referenced in alter statement");
        StringBuilder sb = new StringBuilder("ALTER TABLE ");
        DuckDBSchema.DuckDBTable table = ((DuckDBSchema)globalState.getSchema()).getRandomTable(t -> !t.isView());
        DuckDBExpressionGenerator gen = (DuckDBExpressionGenerator)new DuckDBExpressionGenerator(globalState).setColumns(table.getColumns());
        sb.append(table.getName());
        sb.append(" ");
        Action action = Randomly.fromOptions(Action.values());
        switch (action) {
            case ADD_COLUMN: {
                sb.append("ADD COLUMN ");
                String columnName = table.getFreeColumnName();
                sb.append(columnName);
                sb.append(" ");
                sb.append(DuckDBSchema.DuckDBCompositeDataType.getRandomWithoutNull().toString());
                break;
            }
            case ALTER_COLUMN: {
                sb.append("ALTER COLUMN ");
                sb.append(((DuckDBSchema.DuckDBColumn)table.getRandomColumn()).getName());
                sb.append(" SET DATA TYPE ");
                sb.append(DuckDBSchema.DuckDBCompositeDataType.getRandomWithoutNull().toString());
                if (Randomly.getBoolean()) {
                    sb.append(" USING ");
                    DuckDBErrors.addExpressionErrors(errors);
                    sb.append(DuckDBToStringVisitor.asString((Node)gen.generateExpression()));
                }
                errors.add("Cannot change the type of this column: an index depends on it!");
                errors.add("Cannot change the type of a column that has a UNIQUE or PRIMARY KEY constraint specified");
                errors.add("Unimplemented type for cast");
                errors.add("Conversion:");
                errors.add("Cannot change the type of a column that has a CHECK constraint specified");
                break;
            }
            case DROP_COLUMN: {
                sb.append("DROP COLUMN ");
                sb.append(((DuckDBSchema.DuckDBColumn)table.getRandomColumn()).getName());
                errors.add("named in key does not exist");
                errors.add("Cannot drop this column:");
                errors.add("Cannot drop column: table only has one column remaining!");
                errors.add("because there is a CHECK constraint that depends on it");
                errors.add("because there is a UNIQUE constraint that depends on it");
                break;
            }
            default: {
                throw new AssertionError((Object)action);
            }
        }
        return new SQLQueryAdapter(sb.toString(), errors, true);
    }

    static enum Action {
        ADD_COLUMN,
        ALTER_COLUMN,
        DROP_COLUMN;

    }
}

