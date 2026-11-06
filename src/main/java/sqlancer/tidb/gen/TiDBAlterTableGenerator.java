/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.gen;

import java.util.List;
import java.util.stream.Collectors;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.tidb.TiDBErrors;
import sqlancer.tidb.TiDBProvider;
import sqlancer.tidb.TiDBSchema;
import sqlancer.tidb.gen.TiDBTableGenerator;

public final class TiDBAlterTableGenerator {
    private TiDBAlterTableGenerator() {
    }

    public static SQLQueryAdapter getQuery(TiDBProvider.TiDBGlobalState globalState) {
        ExpectedErrors errors = new ExpectedErrors();
        TiDBErrors.addCommonErrors(errors);
        errors.add("Information schema is changed during the execution of the statement(for example, table definition may be updated by other DDL ran in parallel)");
        errors.add("Data truncat");
        errors.add("without a key length");
        errors.add("supported");
        errors.add("SQL syntax");
        errors.add("can't drop");
        errors.add("key was too long");
        errors.add("Duplicate entry");
        errors.add("has a partitioning function dependency and cannot be dropped or renamed");
        StringBuilder sb = new StringBuilder("ALTER TABLE ");
        TiDBSchema.TiDBTable table = ((TiDBSchema)globalState.getSchema()).getRandomTable(t -> !t.isView());
        TiDBSchema.TiDBColumn column = (TiDBSchema.TiDBColumn)table.getRandomColumn();
        sb.append(table.getName());
        Action a = Randomly.fromOptions(Action.values());
        sb.append(" ");
        switch (a) {
            case MODIFY_COLUMN: {
                sb.append("MODIFY ");
                sb.append(column.getName());
                sb.append(" ");
                sb.append(TiDBSchema.TiDBCompositeDataType.getRandom().toString());
                break;
            }
            case DROP_COLUMN: {
                sb.append(" DROP ");
                if (table.getColumns().size() <= 1) {
                    throw new IgnoreMeException();
                }
                sb.append(column.getName());
                errors.add("with composite index covered or Primary Key covered now");
                errors.add("Unsupported drop integer primary key");
                errors.add("has a generated column dependency");
                errors.add("references invalid table(s) or column(s) or function(s) or definer/invoker of view lack rights to use them");
                break;
            }
            case ENABLE_DISABLE_KEYS: {
                sb.append(Randomly.fromOptions("ENABLE", "DISABLE"));
                sb.append(" KEYS");
                break;
            }
            case DROP_PRIMARY_KEY: {
                if (!column.isPrimaryKey()) {
                    throw new IgnoreMeException();
                }
                errors.add("Unsupported drop integer primary key");
                errors.add("Unsupported drop primary key when alter-primary-key is false");
                errors.add("Unsupported drop primary key when the table's pkIsHandle is true");
                errors.add("Incorrect table definition; there can be only one auto column and it must be defined as a key");
                sb.append(" DROP PRIMARY KEY");
                break;
            }
            case ADD_PRIMARY_KEY: {
                List<TiDBSchema.TiDBColumn> primaryKeyColumns = table.isPartitioned() ? table.getColumns() : table.getRandomNonEmptyColumnSubset();
                sb.append("ADD PRIMARY KEY(");
                sb.append(primaryKeyColumns.stream().map(c -> {
                    StringBuilder colName = new StringBuilder(c.getName());
                    if (((TiDBSchema.TiDBCompositeDataType)c.getType()).getPrimitiveDataType() == TiDBSchema.TiDBDataType.TEXT || ((TiDBSchema.TiDBCompositeDataType)c.getType()).getPrimitiveDataType() == TiDBSchema.TiDBDataType.BLOB) {
                        TiDBTableGenerator.appendSpecifiers(colName, ((TiDBSchema.TiDBCompositeDataType)c.getType()).getPrimitiveDataType());
                    }
                    return colName;
                }).collect(Collectors.joining(", ")));
                sb.append(")");
                errors.add("Unsupported add primary key, alter-primary-key is false");
                errors.add("Information schema is changed during the execution of the statement");
                errors.add("Multiple primary key defined");
                errors.add("Invalid use of NULL value");
                errors.add("Duplicate entry");
                errors.add("'Defining a virtual generated column as primary key' is not supported for generated columns");
                break;
            }
            case CHANGE: {
                sb.append(" CHANGE ");
                sb.append(column.getName());
                sb.append(" ");
                sb.append(column.getName());
                sb.append(" ");
                sb.append(((TiDBSchema.TiDBCompositeDataType)column.getType()).toString());
                sb.append(" NOT NULL ");
                errors.add("Invalid use of NULL value");
                errors.add("Unsupported modify column:");
                errors.add("Invalid integer format for value");
                break;
            }
            case ORDER_BY: {
                sb.append(" ORDER BY ");
                sb.append(table.getRandomNonEmptyColumnSubset().stream().map(c -> c.getName() + Randomly.fromOptions("", " ASC", " DESC")).collect(Collectors.joining(", ")));
                break;
            }
            default: {
                throw new AssertionError((Object)a);
            }
        }
        return new SQLQueryAdapter(sb.toString(), errors, true);
    }

    private static enum Action {
        MODIFY_COLUMN,
        ENABLE_DISABLE_KEYS,
        DROP_PRIMARY_KEY,
        ADD_PRIMARY_KEY,
        CHANGE,
        DROP_COLUMN,
        ORDER_BY;

    }
}

