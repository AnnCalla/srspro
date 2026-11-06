/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.gen;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.cockroachdb.CockroachDBCommon;
import sqlancer.cockroachdb.CockroachDBErrors;
import sqlancer.cockroachdb.CockroachDBOptions;
import sqlancer.cockroachdb.CockroachDBProvider;
import sqlancer.cockroachdb.CockroachDBSchema;
import sqlancer.cockroachdb.CockroachDBVisitor;
import sqlancer.cockroachdb.gen.CockroachDBExpressionGenerator;
import sqlancer.cockroachdb.gen.CockroachDBGenerator;
import sqlancer.common.query.SQLQueryAdapter;

public class CockroachDBTableGenerator
extends CockroachDBGenerator {
    private final boolean primaryKey = Randomly.getBoolean();
    private final List<CockroachDBSchema.CockroachDBColumn> columns = new ArrayList<CockroachDBSchema.CockroachDBColumn>();
    private boolean singleColumnPrimaryKey = this.primaryKey && Randomly.getBoolean();
    private final boolean compoundPrimaryKey = this.primaryKey && !this.singleColumnPrimaryKey;

    public CockroachDBTableGenerator(CockroachDBProvider.CockroachDBGlobalState globalState) {
        super(globalState);
        this.canAffectSchema = true;
    }

    public static SQLQueryAdapter generate(CockroachDBProvider.CockroachDBGlobalState globalState) {
        if (((CockroachDBSchema)globalState.getSchema()).getDatabaseTables().size() > ((CockroachDBOptions)globalState.getDbmsSpecificOptions()).maxNumTables) {
            throw new IgnoreMeException();
        }
        return new CockroachDBTableGenerator(globalState).getQuery();
    }

    @Override
    public void buildStatement() {
        this.errors.add("and thus is not indexable");
        this.errors.add("context-dependent operators are not allowed in STORED COMPUTED COLUMN");
        if (((CockroachDBOptions)this.globalState.getDbmsSpecificOptions()).testTempTables) {
            this.errors.add("constraints on temporary tables may reference only temporary tables");
            this.errors.add("constraints on permanent tables may reference only permanent tables");
        }
        String tableName = ((CockroachDBSchema)this.globalState.getSchema()).getFreeTableName();
        this.sb.append("CREATE ");
        if (Randomly.getBoolean() && ((CockroachDBOptions)this.globalState.getDbmsSpecificOptions()).testTempTables) {
            this.sb.append("TEMP ");
        }
        this.sb.append("TABLE ");
        this.sb.append(tableName);
        for (int i = 0; i < Randomly.smallNumber() + 1; ++i) {
            String columnName = "c" + i;
            CockroachDBSchema.CockroachDBCompositeDataType columnType = CockroachDBSchema.CockroachDBCompositeDataType.getRandom();
            while (columnType.getPrimitiveDataType() == CockroachDBSchema.CockroachDBDataType.JSONB) {
                columnType = CockroachDBSchema.CockroachDBCompositeDataType.getRandom();
            }
            this.columns.add(new CockroachDBSchema.CockroachDBColumn(columnName, columnType, false, false));
        }
        CockroachDBExpressionGenerator gen = (CockroachDBExpressionGenerator)new CockroachDBExpressionGenerator(this.globalState).setColumns(this.columns);
        this.sb.append(" (");
        for (int i = 0; i < this.columns.size(); ++i) {
            boolean generatedColumn;
            if (i != 0) {
                this.sb.append(", ");
            }
            CockroachDBSchema.CockroachDBColumn cockroachDBColumn = this.columns.get(i);
            this.sb.append(cockroachDBColumn.getName());
            this.sb.append(" ");
            this.sb.append(cockroachDBColumn.getType());
            if (((CockroachDBSchema.CockroachDBCompositeDataType)cockroachDBColumn.getType()).isString() && Randomly.getBoolean()) {
                this.sb.append(" COLLATE " + CockroachDBCommon.getRandomCollate());
            }
            boolean bl = generatedColumn = Randomly.getBooleanWithRatherLowProbability() && ((CockroachDBSchema.CockroachDBCompositeDataType)cockroachDBColumn.getType()).getPrimitiveDataType() != CockroachDBSchema.CockroachDBDataType.SERIAL;
            if (generatedColumn) {
                this.sb.append(" AS (");
                ArrayList<CockroachDBSchema.CockroachDBColumn> generatedColumns = new ArrayList<CockroachDBSchema.CockroachDBColumn>(this.columns);
                generatedColumns.remove(i);
                CockroachDBExpressionGenerator genGeneratedColumn = (CockroachDBExpressionGenerator)new CockroachDBExpressionGenerator(this.globalState).setColumns(generatedColumns);
                this.sb.append(CockroachDBVisitor.asString(genGeneratedColumn.generateExpression((CockroachDBSchema.CockroachDBCompositeDataType)cockroachDBColumn.getType())));
                this.sb.append(") STORED");
                this.errors.add("computed columns cannot reference other computed columns");
                this.errors.add("STORED COMPUTED COLUMN expression cannot reference computed columns");
                this.errors.add("context-dependent operators are not allowed in computed column");
                this.errors.add("has type unknown");
            }
            if (Randomly.getBooleanWithRatherLowProbability()) {
                this.sb.append(" UNIQUE ");
            }
            if (Randomly.getBooleanWithRatherLowProbability()) {
                this.sb.append(" NOT NULL ");
            }
            if (this.singleColumnPrimaryKey && Randomly.getBooleanWithRatherLowProbability()) {
                this.sb.append(" PRIMARY KEY");
                this.singleColumnPrimaryKey = false;
            }
            if (!generatedColumn && ((CockroachDBSchema.CockroachDBCompositeDataType)cockroachDBColumn.getType()).getPrimitiveDataType() != CockroachDBSchema.CockroachDBDataType.SERIAL && Randomly.getBoolean()) {
                this.sb.append(" DEFAULT (");
                this.sb.append(CockroachDBVisitor.asString(new CockroachDBExpressionGenerator(this.globalState).generateExpression((CockroachDBSchema.CockroachDBCompositeDataType)cockroachDBColumn.getType())));
                this.sb.append(")");
                this.errors.add("has type unknown");
            }
            if (Randomly.getBooleanWithRatherLowProbability() && !((CockroachDBSchema)this.globalState.getSchema()).getDatabaseTables().isEmpty()) {
                this.sb.append(" REFERENCES ");
                CockroachDBSchema.CockroachDBTable otherTable = (CockroachDBSchema.CockroachDBTable)((CockroachDBSchema)this.globalState.getSchema()).getRandomTable();
                List applicableColumns = otherTable.getColumns().stream().filter(c -> c.getType() == cockroachDBColumn.getType()).collect(Collectors.toList());
                if (applicableColumns.isEmpty()) {
                    throw new IgnoreMeException();
                }
                this.sb.append(otherTable.getName());
                this.sb.append("(");
                this.sb.append(((CockroachDBSchema.CockroachDBColumn)Randomly.fromList(applicableColumns)).getName());
                this.sb.append(")");
                if (Randomly.getBoolean()) {
                    this.sb.append(" MATCH ");
                    this.sb.append(Randomly.fromOptions("SIMPLE", "FULL"));
                }
                if (Randomly.getBoolean()) {
                    this.errors.add("cannot add a SET DEFAULT cascading action on column");
                    this.errors.add("cannot add a SET NULL cascading action on column ");
                    List<String> options = Randomly.nonEmptySubset("UPDATE", "DELETE");
                    for (String s : options) {
                        this.sb.append(" ON ");
                        this.sb.append(s);
                        this.sb.append(" ");
                        this.sb.append(Randomly.fromOptions("CASCADE", "SET NULL", "SET DEFAULT"));
                    }
                }
                this.errors.add("there is no unique constraint matching given keys for referenced table");
            }
            if (!Randomly.getBooleanWithRatherLowProbability()) continue;
            this.errors.add("has type unknown");
            this.sb.append(" CHECK (");
            this.sb.append(CockroachDBVisitor.asString(gen.generateExpression(CockroachDBSchema.CockroachDBDataType.BOOL.get())));
            this.sb.append(")");
        }
        if (this.compoundPrimaryKey) {
            this.sb.append(", CONSTRAINT \"primary\" PRIMARY KEY");
            List<CockroachDBSchema.CockroachDBColumn> primaryKeyColumns = Randomly.nonEmptySubset(this.columns);
            CockroachDBTableGenerator.addColumns(this.sb, primaryKeyColumns, true);
        }
        if (Randomly.getBoolean()) {
            this.sb.append(", FAMILY \"primary\" (");
            this.sb.append(this.columns.stream().map(c -> c.getName()).collect(Collectors.joining(", ")));
            this.sb.append(")");
        }
        this.sb.append(")");
        this.errors.add("collatedstring");
        CockroachDBErrors.addExpressionErrors(this.errors);
    }
}

