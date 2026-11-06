/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.gen;

import java.util.List;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.sqlite3.SQLite3GlobalState;
import sqlancer.sqlite3.SQLite3Options;
import sqlancer.sqlite3.SQLite3OracleFactory;
import sqlancer.sqlite3.SQLite3Visitor;
import sqlancer.sqlite3.gen.SQLite3Common;
import sqlancer.sqlite3.gen.SQLite3ExpressionGenerator;
import sqlancer.sqlite3.schema.SQLite3Schema;

public class SQLite3ColumnBuilder {
    private boolean containsPrimaryKey;
    private boolean containsAutoIncrement;
    private final StringBuilder sb = new StringBuilder();
    private boolean conflictClauseInserted;
    private boolean allowPrimaryKey = true;
    private boolean allowUnique = true;
    private boolean allowDefaultValue = true;
    private boolean allowCheck = true;
    private boolean allowNotNull = true;

    public boolean isContainsAutoIncrement() {
        return this.containsAutoIncrement;
    }

    public boolean isConflictClauseInserted() {
        return this.conflictClauseInserted;
    }

    public boolean isContainsPrimaryKey() {
        return this.containsPrimaryKey;
    }

    public String createColumn(String columnName, SQLite3GlobalState globalState, List<SQLite3Schema.SQLite3Column> columns) {
        if (((SQLite3Options)globalState.getDbmsSpecificOptions()).oracles == SQLite3OracleFactory.PQS || !((SQLite3Options)globalState.getDbmsSpecificOptions()).testCheckConstraints) {
            this.allowCheck = false;
        }
        this.sb.append(columnName);
        this.sb.append(" ");
        String dataType = Randomly.fromOptions("INT", "TEXT", "BLOB", "REAL", "INTEGER");
        this.sb.append(dataType);
        if (Randomly.getBooleanWithRatherLowProbability()) {
            List<Constraints> constraints = Randomly.subset(Constraints.values());
            if (!Randomly.getBooleanWithSmallProbability() || !((SQLite3Options)globalState.getDbmsSpecificOptions()).testGeneratedColumns) {
                constraints.remove((Object)Constraints.GENERATED_AS);
            }
            if (constraints.contains((Object)Constraints.GENERATED_AS)) {
                this.allowDefaultValue = false;
                this.allowPrimaryKey = false;
            }
            block7: for (Constraints c : constraints) {
                switch (c) {
                    case GENERATED_AS: {
                        this.sb.append(" GENERATED ALWAYS AS (");
                        this.sb.append(SQLite3Visitor.asString(new SQLite3ExpressionGenerator(globalState).deterministicOnly().setColumns(columns.stream().filter(p -> !p.getName().contentEquals(columnName)).collect(Collectors.toList())).generateExpression()));
                        this.sb.append(")");
                        break;
                    }
                    case PRIMARY_KEY: {
                        if (!this.allowPrimaryKey) continue block7;
                        this.sb.append(" PRIMARY KEY");
                        this.containsPrimaryKey = true;
                        boolean hasOrdering = Randomly.getBoolean();
                        if (hasOrdering) {
                            if (Randomly.getBoolean()) {
                                this.sb.append(" ASC");
                            } else {
                                this.sb.append(" DESC");
                            }
                        }
                        if (Randomly.getBoolean()) {
                            this.insertOnConflictClause();
                        }
                        if (hasOrdering || !dataType.equals("INTEGER") || !Randomly.getBoolean()) continue block7;
                        this.containsAutoIncrement = true;
                        this.sb.append(" AUTOINCREMENT");
                        break;
                    }
                    case UNIQUE: {
                        if (!this.allowUnique) continue block7;
                        this.sb.append(" UNIQUE");
                        if (!Randomly.getBoolean()) continue block7;
                        this.insertOnConflictClause();
                        break;
                    }
                    case NOT_NULL: {
                        if (!this.allowNotNull) continue block7;
                        this.sb.append(" NOT NULL");
                        if (!Randomly.getBoolean()) continue block7;
                        this.insertOnConflictClause();
                        break;
                    }
                    case CHECK: {
                        if (!this.allowCheck) continue block7;
                        this.sb.append(SQLite3Common.getCheckConstraint(globalState, columns));
                        break;
                    }
                    default: {
                        throw new AssertionError();
                    }
                }
            }
        }
        if (this.allowDefaultValue && Randomly.getBooleanWithSmallProbability()) {
            this.sb.append(" DEFAULT ");
            this.sb.append(SQLite3Visitor.asString(SQLite3ExpressionGenerator.getRandomLiteralValue(globalState)));
        }
        if (Randomly.getBooleanWithSmallProbability()) {
            String randomCollate = SQLite3Common.getRandomCollate();
            this.sb.append(randomCollate);
        }
        return this.sb.toString();
    }

    private void insertOnConflictClause() {
        if (!this.conflictClauseInserted) {
            this.sb.append(" ON CONFLICT ");
            this.sb.append(Randomly.fromOptions("ROLLBACK", "ABORT", "FAIL", "IGNORE", "REPLACE"));
            this.conflictClauseInserted = true;
        }
    }

    public SQLite3ColumnBuilder allowPrimaryKey(boolean allowPrimaryKey) {
        this.allowPrimaryKey = allowPrimaryKey;
        return this;
    }

    public SQLite3ColumnBuilder allowUnique(boolean allowUnique) {
        this.allowUnique = allowUnique;
        return this;
    }

    public SQLite3ColumnBuilder allowDefaultValue(boolean allowDefaultValue) {
        this.allowDefaultValue = allowDefaultValue;
        return this;
    }

    public SQLite3ColumnBuilder allowCheck(boolean allowCheck) {
        this.allowCheck = allowCheck;
        return this;
    }

    public SQLite3ColumnBuilder allowNotNull(boolean allowNotNull) {
        this.allowNotNull = allowNotNull;
        return this;
    }

    private static enum Constraints {
        NOT_NULL,
        PRIMARY_KEY,
        UNIQUE,
        CHECK,
        GENERATED_AS;

    }
}

