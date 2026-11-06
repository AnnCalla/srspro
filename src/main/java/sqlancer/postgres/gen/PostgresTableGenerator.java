/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.gen;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.common.DBMSCommon;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.postgres.PostgresGlobalState;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.PostgresVisitor;
import sqlancer.postgres.ast.PostgresExpression;
import sqlancer.postgres.gen.PostgresCommon;
import sqlancer.postgres.gen.PostgresExpressionGenerator;

public class PostgresTableGenerator {
    private final String tableName;
    private boolean columnCanHavePrimaryKey;
    private boolean columnHasPrimaryKey;
    private final StringBuilder sb = new StringBuilder();
    private boolean isTemporaryTable;
    private boolean isPartitionedTable;
    private final PostgresSchema newSchema;
    private final List<PostgresSchema.PostgresColumn> columnsToBeAdded = new ArrayList<PostgresSchema.PostgresColumn>();
    protected final ExpectedErrors errors = new ExpectedErrors();
    private final PostgresSchema.PostgresTable table;
    private final boolean generateOnlyKnown;
    private final PostgresGlobalState globalState;

    public PostgresTableGenerator(String tableName, PostgresSchema newSchema, boolean generateOnlyKnown, PostgresGlobalState globalState) {
        this.tableName = tableName;
        this.newSchema = newSchema;
        this.generateOnlyKnown = generateOnlyKnown;
        this.globalState = globalState;
        this.table = new PostgresSchema.PostgresTable(tableName, this.columnsToBeAdded, null, null, null, false, false);
        this.errors.add("invalid input syntax for");
        this.errors.add("is not unique");
        this.errors.add("integer out of range");
        this.errors.add("division by zero");
        this.errors.add("cannot create partitioned table as inheritance child");
        this.errors.add("cannot cast");
        this.errors.add("ERROR: functions in index expression must be marked IMMUTABLE");
        this.errors.add("functions in partition key expression must be marked IMMUTABLE");
        this.errors.add("functions in index predicate must be marked IMMUTABLE");
        this.errors.add("has no default operator class for access method");
        this.errors.add("does not exist for access method");
        this.errors.add("does not accept data type");
        this.errors.add("but default expression is of type text");
        this.errors.add("has pseudo-type unknown");
        this.errors.add("no collation was derived for partition key column");
        this.errors.add("inherits from generated column but specifies identity");
        this.errors.add("inherits from generated column but specifies default");
        PostgresCommon.addCommonExpressionErrors(this.errors);
        PostgresCommon.addCommonTableErrors(this.errors);
    }

    public static SQLQueryAdapter generate(String tableName, PostgresSchema newSchema, boolean generateOnlyKnown, PostgresGlobalState globalState) {
        return new PostgresTableGenerator(tableName, newSchema, generateOnlyKnown, globalState).generate();
    }

    protected SQLQueryAdapter generate() {
        this.columnCanHavePrimaryKey = true;
        this.sb.append("CREATE");
        if (!Randomly.getBoolean()) {
            if (Randomly.getBoolean() && Randomly.getBoolean() && Randomly.getBoolean()) {
                this.sb.append(" ");
                this.isTemporaryTable = true;
                this.sb.append(Randomly.fromOptions("TEMPORARY", "TEMP"));
            } else {
                this.sb.append(" UNLOGGED");
            }
        }
        this.sb.append(" TABLE");
        if (Randomly.getBoolean()) {
            this.sb.append(" IF NOT EXISTS");
        }
        this.sb.append(" ");
        this.sb.append(this.tableName);
        if (Randomly.getBoolean() && !this.newSchema.getDatabaseTables().isEmpty()) {
            this.createLike();
        } else {
            this.createStandard();
        }
        return new SQLQueryAdapter(this.sb.toString(), this.errors, true);
    }

    private void createStandard() throws AssertionError {
        this.sb.append("(");
        for (int i = 0; i < Randomly.smallNumber() + 1; ++i) {
            if (i != 0) {
                this.sb.append(", ");
            }
            String name = DBMSCommon.createColumnName(i);
            this.createColumn(name);
        }
        if (Randomly.getBoolean()) {
            this.errors.add("constraints on temporary tables may reference only temporary tables");
            this.errors.add("constraints on unlogged tables may reference only permanent or unlogged tables");
            this.errors.add("constraints on permanent tables may reference only permanent tables");
            this.errors.add("cannot be implemented");
            this.errors.add("there is no unique constraint matching given keys for referenced table");
            this.errors.add("cannot reference partitioned table");
            this.errors.add("unsupported ON COMMIT and foreign key combination");
            this.errors.add("ERROR: invalid ON DELETE action for foreign key constraint containing generated column");
            this.errors.add("exclusion constraints are not supported on partitioned tables");
            PostgresCommon.addTableConstraints(this.columnHasPrimaryKey, this.sb, this.table, this.globalState, this.errors);
        }
        this.sb.append(")");
        this.generateInherits();
        this.generateUsing();
        PostgresCommon.generateWith(this.sb, this.globalState, this.errors);
        if (Randomly.getBoolean() && this.isTemporaryTable) {
            this.sb.append(" ON COMMIT ");
            this.sb.append(Randomly.fromOptions("PRESERVE ROWS", "DELETE ROWS", "DROP"));
            this.sb.append(" ");
        }
    }

    private void createLike() {
        this.sb.append("(");
        this.sb.append("LIKE ");
        this.sb.append(((PostgresSchema.PostgresTable)this.newSchema.getRandomTable()).getName());
        if (Randomly.getBoolean()) {
            for (int i = 0; i < Randomly.smallNumber(); ++i) {
                String option = Randomly.fromOptions("DEFAULTS", "CONSTRAINTS", "INDEXES", "STORAGE", "COMMENTS", "GENERATED", "IDENTITY", "STATISTICS", "STORAGE", "ALL");
                this.sb.append(" ");
                this.sb.append(Randomly.fromOptions("INCLUDING", "EXCLUDING"));
                this.sb.append(" ");
                this.sb.append(option);
            }
        }
        this.sb.append(")");
    }

    private void createColumn(String name) throws AssertionError {
        this.sb.append(name);
        this.sb.append(" ");
        PostgresSchema.PostgresDataType type = PostgresSchema.PostgresDataType.getRandomType();
        boolean serial = PostgresCommon.appendDataType(type, this.sb, true, this.generateOnlyKnown, this.globalState.getCollates());
        PostgresSchema.PostgresColumn c = new PostgresSchema.PostgresColumn(name, type);
        c.setTable(this.table);
        this.columnsToBeAdded.add(c);
        this.sb.append(" ");
        if (Randomly.getBoolean()) {
            this.createColumnConstraint(type, serial);
        }
    }

    private void generatePartitionBy() {
        if (Randomly.getBoolean()) {
            this.isPartitionedTable = false;
            return;
        }
        this.isPartitionedTable = true;
        this.sb.append(" PARTITION BY ");
        String partitionOption = Randomly.fromOptions("RANGE", "LIST", "HASH");
        this.sb.append(partitionOption);
        this.sb.append("(");
        this.errors.add("unrecognized parameter");
        this.errors.add("cannot use constant expression");
        this.errors.add("cannot add NO INHERIT constraint to partitioned table");
        this.errors.add("unrecognized parameter");
        this.errors.add("unsupported PRIMARY KEY constraint with partition key definition");
        this.errors.add("which is part of the partition key.");
        this.errors.add("unsupported UNIQUE constraint with partition key definition");
        this.errors.add("does not accept data type");
        int n = partitionOption.contentEquals("LIST") ? 1 : Randomly.smallNumber() + 1;
        PostgresCommon.addCommonExpressionErrors(this.errors);
        for (int i = 0; i < n; ++i) {
            if (i != 0) {
                this.sb.append(", ");
            }
            this.sb.append("(");
            PostgresExpression expr = PostgresExpressionGenerator.generateExpression(this.globalState, this.columnsToBeAdded);
            this.sb.append(PostgresVisitor.asString(expr));
            this.sb.append(")");
            if (!Randomly.getBoolean()) continue;
            this.sb.append(this.globalState.getRandomOpclass());
            this.errors.add("does not exist for access method");
        }
        this.sb.append(")");
    }

    private void generateUsing() {
        if (this.isPartitionedTable) {
            return;
        }
        if (Randomly.getBoolean()) {
            return;
        }
        this.sb.append(" USING ");
        this.sb.append(this.globalState.getRandomTableAccessMethod());
    }

    private void generateInherits() {
        if (Randomly.getBoolean() && !this.newSchema.getDatabaseTables().isEmpty()) {
            this.sb.append(" INHERITS(");
            this.sb.append(this.newSchema.getDatabaseTablesRandomSubsetNotEmpty().stream().map(t -> t.getName()).collect(Collectors.joining(", ")));
            this.sb.append(")");
            this.errors.add("has a type conflict");
            this.errors.add("has a generation conflict");
            this.errors.add("cannot create partitioned table as inheritance child");
            this.errors.add("cannot inherit from temporary relation");
            this.errors.add("cannot inherit from partitioned table");
            this.errors.add("has a collation conflict");
            this.errors.add("inherits conflicting default values");
            this.errors.add("specifies generation expression");
        }
    }

    private void createColumnConstraint(PostgresSchema.PostgresDataType type, boolean serial) {
        List<ColumnConstraint> constraintSubset = Randomly.nonEmptySubset(ColumnConstraint.values());
        if (Randomly.getBoolean()) {
            constraintSubset.remove((Object)ColumnConstraint.CHECK);
        }
        if (!this.columnCanHavePrimaryKey || this.columnHasPrimaryKey) {
            constraintSubset.remove((Object)ColumnConstraint.PRIMARY_KEY);
        }
        if (constraintSubset.contains((Object)ColumnConstraint.GENERATED) && constraintSubset.contains((Object)ColumnConstraint.DEFAULT)) {
            constraintSubset.remove((Object)Randomly.fromOptions(ColumnConstraint.GENERATED, ColumnConstraint.DEFAULT));
        }
        if (constraintSubset.contains((Object)ColumnConstraint.GENERATED) && type != PostgresSchema.PostgresDataType.INT) {
            constraintSubset.remove((Object)ColumnConstraint.GENERATED);
        }
        if (serial) {
            constraintSubset.remove((Object)ColumnConstraint.GENERATED);
            constraintSubset.remove((Object)ColumnConstraint.DEFAULT);
            constraintSubset.remove((Object)ColumnConstraint.NULL_OR_NOT_NULL);
        }
        block8: for (ColumnConstraint c : constraintSubset) {
            this.sb.append(" ");
            switch (c) {
                case NULL_OR_NOT_NULL: {
                    this.sb.append(Randomly.fromOptions("NOT NULL", "NULL"));
                    this.errors.add("conflicting NULL/NOT NULL declarations");
                    continue block8;
                }
                case UNIQUE: {
                    this.sb.append("UNIQUE");
                    continue block8;
                }
                case PRIMARY_KEY: {
                    this.sb.append("PRIMARY KEY");
                    this.columnHasPrimaryKey = true;
                    continue block8;
                }
                case DEFAULT: {
                    this.sb.append("DEFAULT");
                    this.sb.append(" (");
                    this.sb.append(PostgresVisitor.asString(PostgresExpressionGenerator.generateExpression(this.globalState, type)));
                    this.sb.append(")");
                    this.errors.add("out of range");
                    this.errors.add("is a generated column");
                    continue block8;
                }
                case CHECK: {
                    this.sb.append("CHECK (");
                    this.sb.append(PostgresVisitor.asString(PostgresExpressionGenerator.generateExpression(this.globalState, this.columnsToBeAdded, PostgresSchema.PostgresDataType.BOOLEAN)));
                    this.sb.append(")");
                    if (Randomly.getBoolean()) {
                        this.sb.append(" NO INHERIT");
                    }
                    this.errors.add("out of range");
                    continue block8;
                }
                case GENERATED: {
                    this.sb.append("GENERATED ");
                    if (Randomly.getBoolean()) {
                        this.sb.append(" ALWAYS AS (");
                        this.sb.append(PostgresVisitor.asString(PostgresExpressionGenerator.generateExpression(this.globalState, this.columnsToBeAdded, type)));
                        this.sb.append(") STORED");
                        this.errors.add("A generated column cannot reference another generated column.");
                        this.errors.add("cannot use generated column in partition key");
                        this.errors.add("generation expression is not immutable");
                        this.errors.add("cannot use column reference in DEFAULT expression");
                        continue block8;
                    }
                    this.sb.append(Randomly.fromOptions("ALWAYS", "BY DEFAULT"));
                    this.sb.append(" AS IDENTITY");
                    continue block8;
                }
            }
            throw new AssertionError(this.sb);
        }
    }

    private static enum ColumnConstraint {
        NULL_OR_NOT_NULL,
        UNIQUE,
        PRIMARY_KEY,
        DEFAULT,
        CHECK,
        GENERATED;

    }
}

