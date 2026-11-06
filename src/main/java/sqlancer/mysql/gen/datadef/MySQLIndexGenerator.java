/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.gen.datadef;

import java.util.List;
import sqlancer.Randomly;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.mysql.MySQLErrors;
import sqlancer.mysql.MySQLGlobalState;
import sqlancer.mysql.MySQLSchema;
import sqlancer.mysql.MySQLVisitor;
import sqlancer.mysql.ast.MySQLExpression;
import sqlancer.mysql.gen.MySQLExpressionGenerator;

public class MySQLIndexGenerator {
    private final Randomly r;
    private StringBuilder sb = new StringBuilder();
    private boolean columnIsPrimaryKey;
    private boolean containsInPlace;
    private MySQLSchema schema;
    private final MySQLGlobalState globalState;

    public MySQLIndexGenerator(MySQLSchema schema, Randomly r, MySQLGlobalState globalState) {
        this.schema = schema;
        this.r = r;
        this.globalState = globalState;
    }

    public static SQLQueryAdapter create(MySQLGlobalState globalState) {
        return new MySQLIndexGenerator((MySQLSchema)globalState.getSchema(), globalState.getRandomly(), globalState).create();
    }

    public SQLQueryAdapter create() {
        ExpectedErrors errors = new ExpectedErrors();
        MySQLErrors.addExpressionErrors(errors);
        this.sb.append("CREATE ");
        if (Randomly.getBoolean()) {
            this.sb.append("UNIQUE ");
            errors.add("Duplicate entry");
        }
        this.sb.append("INDEX ");
        this.sb.append(((MySQLSchema)this.globalState.getSchema()).getFreeIndexName());
        this.indexType();
        this.sb.append(" ON ");
        MySQLSchema.MySQLTable table = (MySQLSchema.MySQLTable)this.schema.getRandomTable();
        MySQLExpressionGenerator gen = (MySQLExpressionGenerator)new MySQLExpressionGenerator(this.globalState).setColumns(table.getColumns());
        this.sb.append(table.getName());
        this.sb.append("(");
        if (table.getEngine() == MySQLSchema.MySQLTable.MySQLEngine.INNO_DB && Randomly.getBoolean()) {
            for (int i = 0; i < Randomly.smallNumber() + 1; ++i) {
                if (i != 0) {
                    this.sb.append(", ");
                }
                this.sb.append("(");
                MySQLExpression randExpr = (MySQLExpression)gen.generateExpression();
                this.sb.append(MySQLVisitor.asString(randExpr));
                this.sb.append(")");
            }
        } else {
            List<MySQLSchema.MySQLColumn> randomColumn = table.getRandomNonEmptyColumnSubset();
            int i = 0;
            for (MySQLSchema.MySQLColumn c : randomColumn) {
                if (i++ != 0) {
                    this.sb.append(", ");
                }
                if (c.isPrimaryKey()) {
                    this.columnIsPrimaryKey = true;
                }
                this.sb.append(c.getName());
                if (Randomly.getBoolean() && c.getType() == MySQLSchema.MySQLDataType.VARCHAR) {
                    this.sb.append("(");
                    this.sb.append(this.r.getInteger(1, 5));
                    this.sb.append(")");
                }
                if (!Randomly.getBoolean()) continue;
                this.sb.append(" ");
                this.sb.append(Randomly.fromOptions("ASC", "DESC"));
            }
        }
        this.sb.append(")");
        this.indexOption();
        this.algorithmOption();
        String string = this.sb.toString();
        this.sb = new StringBuilder();
        if (this.containsInPlace) {
            errors.add("ALGORITHM=INPLACE is not supported");
        }
        if (table.getEngine() == MySQLSchema.MySQLTable.MySQLEngine.ARCHIVE) {
            errors.add("Table handler doesn't support NULL in given index.");
        }
        errors.add("A primary key index cannot be invisible");
        errors.add("Functional index on a column is not supported. Consider using a regular index instead.");
        errors.add("Incorrect usage of spatial/fulltext/hash index and explicit index order");
        errors.add("The storage engine for the table doesn't support descending indexes");
        errors.add("must include all columns");
        errors.add("cannot index the expression");
        errors.add("Data truncation: Truncated incorrect");
        errors.add("a disallowed function.");
        errors.add("Data truncation");
        errors.add("Cannot create a functional index on an expression that returns a BLOB or TEXT.");
        errors.add("used in key specification without a key length");
        errors.add("can't be used in key specification with the used table type");
        errors.add("Specified key was too long");
        errors.add("out of range");
        errors.add("Data truncated for functional index");
        errors.add("prefix key part");
        errors.add("used in key specification without a key length");
        errors.add("Row size too large");
        return new SQLQueryAdapter(string, errors, true);
    }

    private void algorithmOption() {
        if (Randomly.getBoolean()) {
            this.sb.append(" ALGORITHM");
            if (Randomly.getBoolean()) {
                this.sb.append("=");
            }
            this.sb.append(" ");
            String fromOptions = Randomly.fromOptions("DEFAULT", "INPLACE", "COPY");
            if (fromOptions.contentEquals("INPLACE")) {
                this.containsInPlace = true;
            }
            this.sb.append(fromOptions);
        }
    }

    private void indexOption() {
        if (Randomly.getBoolean()) {
            this.sb.append(" ");
            if (this.columnIsPrimaryKey) {
                this.sb.append("VISIBLE");
            } else {
                this.sb.append(Randomly.fromOptions("VISIBLE", "INVISIBLE"));
            }
        }
    }

    private void indexType() {
        if (Randomly.getBoolean()) {
            this.sb.append(" USING ");
            this.sb.append(Randomly.fromOptions("BTREE", "HASH"));
        }
    }

    public void setNewSchema(MySQLSchema schema) {
        this.schema = schema;
    }
}

