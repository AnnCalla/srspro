/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.gen;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.tidb.TiDBErrors;
import sqlancer.tidb.TiDBExpressionGenerator;
import sqlancer.tidb.TiDBOptions;
import sqlancer.tidb.TiDBProvider;
import sqlancer.tidb.TiDBSchema;
import sqlancer.tidb.ast.TiDBExpression;
import sqlancer.tidb.visitor.TiDBVisitor;

public class TiDBTableGenerator {
    private boolean allowPrimaryKey;
    private final List<TiDBSchema.TiDBColumn> columns = new ArrayList<TiDBSchema.TiDBColumn>();
    private boolean primaryKeyAsTableConstraints;
    private boolean partitioned;
    private TiDBSchema.TiDBColumn partitionColumn;
    private final ExpectedErrors errors = new ExpectedErrors();

    public static SQLQueryAdapter createRandomTableStatement(TiDBProvider.TiDBGlobalState globalState) throws SQLException {
        if (((TiDBSchema)globalState.getSchema()).getDatabaseTables().size() > ((TiDBOptions)globalState.getDbmsSpecificOptions()).maxNumTables) {
            throw new IgnoreMeException();
        }
        return new TiDBTableGenerator().getQuery(globalState);
    }

    public SQLQueryAdapter getQuery(TiDBProvider.TiDBGlobalState globalState) throws SQLException {
        TiDBErrors.addCommonErrors(this.errors);
        this.errors.add("Information schema is changed during the execution of the statement");
        this.errors.add("A CLUSTERED INDEX must include all columns in the table's partitioning function");
        String tableName = ((TiDBSchema)globalState.getSchema()).getFreeTableName();
        int nrColumns = Randomly.smallNumber() + 1;
        this.allowPrimaryKey = Randomly.getBoolean();
        this.primaryKeyAsTableConstraints = this.allowPrimaryKey && Randomly.getBoolean();
        for (int i = 0; i < nrColumns; ++i) {
            TiDBSchema.TiDBColumn fakeColumn = new TiDBSchema.TiDBColumn("c" + i, null, false, false, false);
            this.columns.add(fakeColumn);
        }
        this.partitioned = Randomly.getBooleanWithRatherLowProbability();
        if (this.partitioned) {
            this.partitionColumn = Randomly.fromList(this.columns);
        }
        TiDBExpressionGenerator gen = (TiDBExpressionGenerator)new TiDBExpressionGenerator(globalState).setColumns(this.columns);
        StringBuilder sb = new StringBuilder("CREATE TABLE ");
        sb.append(tableName);
        if (Randomly.getBoolean() && ((TiDBSchema)globalState.getSchema()).getDatabaseTables().size() > 0) {
            sb.append(" LIKE ");
            TiDBSchema.TiDBTable otherTable = (TiDBSchema.TiDBTable)((TiDBSchema)globalState.getSchema()).getRandomTable();
            sb.append(otherTable.getName());
        } else {
            this.createNewTable(gen, sb);
        }
        return new SQLQueryAdapter(sb.toString(), this.errors, true);
    }

    private void createNewTable(TiDBExpressionGenerator gen, StringBuilder sb) {
        sb.append("(");
        for (int i = 0; i < this.columns.size(); ++i) {
            boolean isGeneratedColumn;
            if (i != 0) {
                sb.append(", ");
            }
            sb.append(this.columns.get(i).getName());
            sb.append(" ");
            TiDBSchema.TiDBCompositeDataType type = this.columns.get(i) == this.partitionColumn ? TiDBSchema.TiDBCompositeDataType.getInt(4) : TiDBSchema.TiDBCompositeDataType.getRandom();
            this.appendType(sb, type);
            sb.append(" ");
            boolean bl = isGeneratedColumn = this.columns.get(i) != this.partitionColumn && Randomly.getBooleanWithRatherLowProbability();
            if (isGeneratedColumn) {
                sb.append(" AS (");
                sb.append(TiDBVisitor.asString((TiDBExpression)gen.generateExpression()));
                sb.append(") ");
                sb.append(Randomly.fromOptions("STORED", "VIRTUAL"));
                sb.append(" ");
                this.errors.add("Generated column can refer only to generated columns defined prior to it");
                this.errors.add("'Defining a virtual generated column as primary key' is not supported for generated columns.");
                this.errors.add("contains a disallowed function.");
                this.errors.add("cannot refer to auto-increment column");
            }
            if (Randomly.getBooleanWithRatherLowProbability()) {
                sb.append("CHECK (");
                sb.append(TiDBVisitor.asString((TiDBExpression)gen.generateExpression()));
                sb.append(") ");
            }
            if (Randomly.getBooleanWithRatherLowProbability()) {
                sb.append("NOT NULL ");
            }
            if (Randomly.getBoolean() && type.getPrimitiveDataType().canHaveDefault() && !isGeneratedColumn) {
                sb.append("DEFAULT ");
                sb.append(TiDBVisitor.asString(gen.generateConstant(type.getPrimitiveDataType())));
                sb.append(" ");
                this.errors.add("Invalid default value");
                this.errors.add("All parts of a PRIMARY KEY must be NOT NULL; if you need NULL in a key, use UNIQUE instead");
            }
            if (type.getPrimitiveDataType() == TiDBSchema.TiDBDataType.INT && Randomly.getBooleanWithRatherLowProbability() && !isGeneratedColumn) {
                sb.append(" AUTO_INCREMENT ");
                this.errors.add("there can be only one auto column and it must be defined as a key");
            }
            if (Randomly.getBooleanWithRatherLowProbability() && this.canUseAsUnique(type) && (!this.partitioned || this.columns.get(i) == this.partitionColumn)) {
                sb.append("UNIQUE ");
            }
            if (!Randomly.getBooleanWithRatherLowProbability() || !this.allowPrimaryKey || this.primaryKeyAsTableConstraints || !this.canUseAsUnique(type) || isGeneratedColumn || this.partitioned && this.columns.get(i) != this.partitionColumn) continue;
            sb.append("PRIMARY KEY ");
            this.allowPrimaryKey = false;
        }
        if (this.primaryKeyAsTableConstraints) {
            ArrayList<TiDBSchema.TiDBColumn> primaryKeyColumns = new ArrayList<TiDBSchema.TiDBColumn>(Randomly.nonEmptySubset(this.columns));
            if (this.partitioned && !primaryKeyColumns.contains(this.partitionColumn)) {
                primaryKeyColumns.add(this.partitionColumn);
            }
            sb.append(", PRIMARY KEY(");
            sb.append(primaryKeyColumns.stream().map(c -> c.getName()).collect(Collectors.joining(", ")));
            sb.append(")");
            this.errors.add(" used in key specification without a key length");
        }
        sb.append(")");
        if (this.partitioned) {
            sb.append("PARTITION BY HASH(");
            sb.append(this.partitionColumn.getName());
            sb.append(") ");
            sb.append("PARTITIONS ");
            sb.append(Randomly.getNotCachedInteger(1, 100));
        }
    }

    private boolean canUseAsUnique(TiDBSchema.TiDBCompositeDataType type) {
        return type.getPrimitiveDataType() != TiDBSchema.TiDBDataType.TEXT && type.getPrimitiveDataType() != TiDBSchema.TiDBDataType.BLOB;
    }

    private void appendType(StringBuilder sb, TiDBSchema.TiDBCompositeDataType type) {
        sb.append(type.toString());
        TiDBTableGenerator.appendSpecifiers(sb, type.getPrimitiveDataType());
        this.appendSizeSpecifiers(sb, type.getPrimitiveDataType());
    }

    private void appendSizeSpecifiers(StringBuilder sb, TiDBSchema.TiDBDataType type) {
        if (type.isNumeric() && Randomly.getBoolean()) {
            sb.append(" UNSIGNED");
        }
        if (type.isNumeric() && Randomly.getBoolean()) {
            sb.append(" ZEROFILL");
        }
    }

    static void appendSpecifiers(StringBuilder sb, TiDBSchema.TiDBDataType type) {
        if (type == TiDBSchema.TiDBDataType.TEXT || type == TiDBSchema.TiDBDataType.BLOB) {
            sb.append("(");
            sb.append(Randomly.getNotCachedInteger(1, 500));
            sb.append(")");
        }
    }
}

