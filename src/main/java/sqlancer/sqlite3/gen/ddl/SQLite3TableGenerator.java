/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.gen.ddl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.common.DBMSCommon;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.sqlite3.SQLite3Errors;
import sqlancer.sqlite3.SQLite3GlobalState;
import sqlancer.sqlite3.SQLite3Options;
import sqlancer.sqlite3.SQLite3OracleFactory;
import sqlancer.sqlite3.gen.SQLite3ColumnBuilder;
import sqlancer.sqlite3.gen.SQLite3Common;
import sqlancer.sqlite3.schema.SQLite3Schema;

public class SQLite3TableGenerator {
    private final StringBuilder sb = new StringBuilder();
    private final String tableName;
    private int columnId;
    private boolean containsPrimaryKey;
    private boolean containsAutoIncrement;
    private final List<String> columnNames = new ArrayList<String>();
    private final List<SQLite3Schema.SQLite3Column> columns = new ArrayList<SQLite3Schema.SQLite3Column>();
    private final SQLite3Schema existingSchema;
    private final SQLite3GlobalState globalState;
    private boolean tempTable;

    public SQLite3TableGenerator(String tableName, SQLite3GlobalState globalState) {
        this.tableName = tableName;
        this.globalState = globalState;
        this.existingSchema = (SQLite3Schema)globalState.getSchema();
    }

    public static SQLQueryAdapter createRandomTableStatement(SQLite3GlobalState globalState) {
        if (((SQLite3Schema)globalState.getSchema()).getTables().getTables().size() > ((SQLite3Options)globalState.getDbmsSpecificOptions()).maxNumTables) {
            throw new IgnoreMeException();
        }
        return SQLite3TableGenerator.createTableStatement(((SQLite3Schema)globalState.getSchema()).getFreeTableName(), globalState);
    }

    public static SQLQueryAdapter createTableStatement(String tableName, SQLite3GlobalState globalState) {
        SQLite3TableGenerator sqLite3TableGenerator = new SQLite3TableGenerator(tableName, globalState);
        sqLite3TableGenerator.start();
        ExpectedErrors errors = new ExpectedErrors();
        SQLite3Errors.addTableManipulationErrors(errors);
        errors.add("second argument to likelihood() must be a constant between 0.0 and 1.0");
        errors.add("non-deterministic functions prohibited in generated columns");
        errors.add("subqueries prohibited in generated columns");
        errors.add("parser stack overflow");
        errors.add("malformed JSON");
        errors.add("JSON cannot hold BLOB values");
        return new SQLQueryAdapter(sqLite3TableGenerator.sb.toString(), errors, true);
    }

    public void start() {
        int i;
        this.sb.append("CREATE ");
        if (((SQLite3Options)this.globalState.getDbmsSpecificOptions()).testTempTables && Randomly.getBoolean()) {
            this.tempTable = true;
            if (Randomly.getBoolean()) {
                this.sb.append("TEMP ");
            } else {
                this.sb.append("TEMPORARY ");
            }
        }
        this.sb.append("TABLE ");
        if (Randomly.getBoolean()) {
            this.sb.append("IF NOT EXISTS ");
        }
        this.sb.append(this.tableName);
        this.sb.append(" (");
        boolean allowPrimaryKeyInColumn = Randomly.getBoolean();
        int nrColumns = 1 + Randomly.smallNumber();
        for (i = 0; i < nrColumns; ++i) {
            this.columns.add(SQLite3Schema.SQLite3Column.createDummy(DBMSCommon.createColumnName(i)));
        }
        for (i = 0; i < nrColumns; ++i) {
            if (i != 0) {
                this.sb.append(", ");
            }
            String columnName = DBMSCommon.createColumnName(this.columnId);
            SQLite3ColumnBuilder columnBuilder = new SQLite3ColumnBuilder().allowPrimaryKey(allowPrimaryKeyInColumn && !this.containsPrimaryKey);
            this.sb.append(columnBuilder.createColumn(columnName, this.globalState, this.columns));
            this.sb.append(" ");
            if (columnBuilder.isContainsAutoIncrement()) {
                this.containsAutoIncrement = true;
            }
            if (columnBuilder.isContainsPrimaryKey()) {
                this.containsPrimaryKey = true;
            }
            this.columnNames.add(columnName);
            ++this.columnId;
        }
        if (!this.containsPrimaryKey && Randomly.getBooleanWithSmallProbability()) {
            this.addColumnConstraints("PRIMARY KEY");
            this.containsPrimaryKey = true;
        }
        if (Randomly.getBooleanWithSmallProbability()) {
            for (i = 0; i < Randomly.smallNumber(); ++i) {
                this.addColumnConstraints("UNIQUE");
            }
        }
        if (((SQLite3Options)this.globalState.getDbmsSpecificOptions()).testForeignKeys && Randomly.getBooleanWithSmallProbability()) {
            this.addForeignKey();
        }
        if (((SQLite3Options)this.globalState.getDbmsSpecificOptions()).testCheckConstraints && ((SQLite3Options)this.globalState.getDbmsSpecificOptions()).oracles != SQLite3OracleFactory.PQS && Randomly.getBooleanWithRatherLowProbability()) {
            this.sb.append(SQLite3Common.getCheckConstraint(this.globalState, this.columns));
        }
        this.sb.append(")");
        if (((SQLite3Options)this.globalState.getDbmsSpecificOptions()).testWithoutRowids && this.containsPrimaryKey && !this.containsAutoIncrement && Randomly.getBoolean()) {
            this.sb.append(" WITHOUT ROWID");
        }
    }

    private void addColumnConstraints(String s) {
        this.sb.append(", " + s + " (");
        for (int i = 0; i < Randomly.smallNumber() + 1; ++i) {
            if (i != 0) {
                this.sb.append(", ");
            }
            this.sb.append(Randomly.fromList(this.columnNames));
            if (!Randomly.getBoolean()) continue;
            this.sb.append(Randomly.fromOptions(" ASC", " DESC"));
        }
        this.sb.append(")");
    }

    private void addForeignKey() {
        String referencedTableName;
        List<String> foreignKeyColumns;
        assert (((SQLite3Options)this.globalState.getDbmsSpecificOptions()).testForeignKeys);
        if (Randomly.getBoolean()) {
            foreignKeyColumns = Arrays.asList(Randomly.fromList(this.columnNames));
        } else {
            foreignKeyColumns = new ArrayList<String>();
            do {
                foreignKeyColumns.add(Randomly.fromList(this.columnNames));
            } while (Randomly.getBoolean());
        }
        this.sb.append(", FOREIGN KEY(");
        this.sb.append(foreignKeyColumns.stream().collect(Collectors.joining(", ")));
        this.sb.append(")");
        this.sb.append(" REFERENCES ");
        ArrayList<String> columns = new ArrayList<String>();
        if (this.existingSchema.getDatabaseTables().isEmpty() || Randomly.getBooleanWithSmallProbability()) {
            referencedTableName = this.tableName;
            for (int i = 0; i < foreignKeyColumns.size(); ++i) {
                columns.add(Randomly.fromList(this.columnNames));
            }
        } else {
            SQLite3Schema.SQLite3Table.TableKind type = this.tempTable ? SQLite3Schema.SQLite3Table.TableKind.TEMP : SQLite3Schema.SQLite3Table.TableKind.MAIN;
            List applicableTables = this.existingSchema.getTables().getTables().stream().filter(t -> t.getTableType() == type).collect(Collectors.toList());
            if (applicableTables.isEmpty()) {
                referencedTableName = this.tableName;
                for (int i = 0; i < foreignKeyColumns.size(); ++i) {
                    columns.add(Randomly.fromList(this.columnNames));
                }
            } else {
                SQLite3Schema.SQLite3Table randomTable = (SQLite3Schema.SQLite3Table)Randomly.fromList(applicableTables);
                referencedTableName = randomTable.getName();
                for (int i = 0; i < foreignKeyColumns.size(); ++i) {
                    columns.add(((SQLite3Schema.SQLite3Column)randomTable.getRandomColumn()).getName());
                }
            }
        }
        this.sb.append(referencedTableName);
        this.sb.append("(");
        this.sb.append(columns.stream().collect(Collectors.joining(", ")));
        this.sb.append(")");
        this.addActionClause(" ON DELETE ");
        this.addActionClause(" ON UPDATE ");
        if (Randomly.getBoolean()) {
            this.sb.append(" ");
            String deferrable = Randomly.fromOptions("DEFERRABLE INITIALLY DEFERRED", "NOT DEFERRABLE INITIALLY DEFERRED", "NOT DEFERRABLE INITIALLY IMMEDIATE", "NOT DEFERRABLE", "DEFERRABLE INITIALLY IMMEDIATE", "DEFERRABLE");
            this.sb.append(deferrable);
        }
    }

    private void addActionClause(String string) {
        if (Randomly.getBoolean()) {
            this.sb.append(string);
            this.sb.append(Randomly.fromOptions("NO ACTION", "RESTRICT", "SET NULL", "SET DEFAULT", "CASCADE"));
        }
    }
}

