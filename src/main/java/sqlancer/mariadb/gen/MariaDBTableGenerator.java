/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mariadb.gen;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.common.DBMSCommon;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.mariadb.MariaDBBugs;
import sqlancer.mariadb.MariaDBSchema;
import sqlancer.mariadb.ast.MariaDBVisitor;
import sqlancer.mariadb.gen.MariaDBExpressionGenerator;

public class MariaDBTableGenerator {
    private final StringBuilder sb = new StringBuilder();
    private final String tableName;
    private final MariaDBSchema s;
    private PrimaryKeyState primaryKeyState = Randomly.fromOptions(PrimaryKeyState.values());
    private final List<String> columnNames = new ArrayList<String>();
    private final Randomly r;
    private final ExpectedErrors errors = new ExpectedErrors();

    public MariaDBTableGenerator(String tableName, Randomly r, MariaDBSchema newSchema) {
        this.tableName = tableName;
        this.s = newSchema;
        this.r = r;
    }

    public static SQLQueryAdapter generate(String tableName, Randomly r, MariaDBSchema newSchema) {
        return new MariaDBTableGenerator(tableName, r, newSchema).gen();
    }

    private SQLQueryAdapter gen() {
        if (Randomly.getBoolean() || this.s.getDatabaseTables().isEmpty()) {
            this.newTable();
        } else {
            this.likeOtherTable();
        }
        return new SQLQueryAdapter(this.sb.toString(), this.errors, true);
    }

    private void newTable() {
        this.createOrReplaceTable();
        this.sb.append("(");
        for (int i = 0; i < Randomly.smallNumber() + 1; ++i) {
            boolean isGeneratedColumn;
            if (i != 0) {
                this.sb.append(", ");
            }
            String columnName = DBMSCommon.createColumnName(i);
            this.columnNames.add(columnName);
            this.sb.append(columnName);
            this.sb.append(" ");
            MariaDBSchema.MariaDBDataType dataType = Randomly.fromOptions(MariaDBSchema.MariaDBDataType.values());
            switch (dataType) {
                case INT: {
                    this.sb.append(Randomly.fromOptions("SMALLINT", "MEDIUMINT", "INT", "BIGINT"));
                    this.addSignedness();
                    break;
                }
                case VARCHAR: {
                    this.sb.append(Randomly.fromOptions("VARCHAR(100)", "CHAR(100)"));
                    break;
                }
                case REAL: {
                    this.sb.append("REAL");
                    this.addSignedness();
                    break;
                }
                case BOOLEAN: {
                    this.sb.append("BOOLEAN");
                    break;
                }
                default: {
                    throw new AssertionError((Object)dataType);
                }
            }
            if (Randomly.getBoolean() && !MariaDBBugs.bug21058) {
                this.sb.append(" GENERATED ALWAYS AS(");
                this.sb.append(MariaDBVisitor.asString(new MariaDBExpressionGenerator(this.r).getRandomExpression()));
                this.sb.append(")");
                isGeneratedColumn = true;
            } else {
                isGeneratedColumn = false;
            }
            this.sb.append(" ");
            if (Randomly.getBoolean() && !isGeneratedColumn) {
                this.sb.append(" UNIQUE");
            }
            if (Randomly.getBoolean() && this.primaryKeyState == PrimaryKeyState.COLUMN_CONSTRAINT && !isGeneratedColumn) {
                this.sb.append(" PRIMARY KEY");
                this.primaryKeyState = PrimaryKeyState.NO_PRIMARY_KEY;
            }
            if (!Randomly.getBoolean() || isGeneratedColumn) continue;
            this.sb.append(" NOT NULL");
        }
        if (this.primaryKeyState == PrimaryKeyState.TABLE_CONSTRAINT) {
            this.sb.append(", PRIMARY KEY(");
            this.sb.append(Randomly.nonEmptySubset(this.columnNames).stream().collect(Collectors.joining(", ")));
            this.sb.append(")");
            this.errors.add("Primary key cannot be defined upon a generated column");
        }
        this.sb.append(")");
        if (Randomly.getBoolean()) {
            this.sb.append(" engine=");
            this.sb.append(MariaDBSchema.MariaDBTable.MariaDBEngine.getRandomEngine().getTextRepresentation());
        }
    }

    private void addSignedness() {
        if (Randomly.getBoolean()) {
            this.sb.append(" ");
            this.sb.append(Randomly.fromOptions("SIGNED", "UNSIGNED", "ZEROFILL"));
        }
    }

    private void likeOtherTable() {
        this.createOrReplaceTable();
        this.sb.append(" LIKE ");
        this.sb.append(((MariaDBSchema.MariaDBTable)this.s.getRandomTable()).getName());
    }

    private void createOrReplaceTable() {
        this.sb.append("CREATE ");
        boolean replace = false;
        if (Randomly.getBoolean()) {
            this.sb.append("OR REPLACE ");
            replace = true;
        }
        this.sb.append("TABLE ");
        if (Randomly.getBoolean() && !replace) {
            this.sb.append("IF NOT EXISTS ");
        }
        this.sb.append(this.tableName);
    }

    private static enum PrimaryKeyState {
        NO_PRIMARY_KEY,
        COLUMN_CONSTRAINT,
        TABLE_CONSTRAINT;

    }
}

