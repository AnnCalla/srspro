/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.gen.dml;

import java.util.List;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.common.gen.AbstractUpdateGenerator;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.sqlite3.SQLite3Errors;
import sqlancer.sqlite3.SQLite3GlobalState;
import sqlancer.sqlite3.SQLite3Visitor;
import sqlancer.sqlite3.ast.SQLite3Constant;
import sqlancer.sqlite3.gen.SQLite3ExpressionGenerator;
import sqlancer.sqlite3.schema.SQLite3Schema;

public class SQLite3UpdateGenerator
extends AbstractUpdateGenerator<SQLite3Schema.SQLite3Column> {
    private final SQLite3GlobalState globalState;
    private final Randomly r;

    public SQLite3UpdateGenerator(SQLite3GlobalState globalState, Randomly r) {
        this.globalState = globalState;
        this.r = r;
    }

    public static SQLQueryAdapter updateRow(SQLite3GlobalState globalState) {
        SQLite3Schema.SQLite3Table randomTableNoViewOrBailout = ((SQLite3Schema)globalState.getSchema()).getRandomTableOrBailout(t -> !t.isView() && !t.isReadOnly());
        return SQLite3UpdateGenerator.updateRow(globalState, randomTableNoViewOrBailout);
    }

    public static SQLQueryAdapter updateRow(SQLite3GlobalState globalState, SQLite3Schema.SQLite3Table table) {
        SQLite3UpdateGenerator generator = new SQLite3UpdateGenerator(globalState, globalState.getRandomly());
        return generator.generate(table);
    }

    private SQLQueryAdapter generate(SQLite3Schema.SQLite3Table table) {
        List<SQLite3Schema.SQLite3Column> columnsToUpdate = Randomly.nonEmptySubsetPotentialDuplicates(table.getColumns());
        this.sb.append("UPDATE ");
        if (Randomly.getBoolean()) {
            this.sb.append("OR IGNORE ");
        } else {
            if (Randomly.getBoolean()) {
                String fromOptions = Randomly.fromOptions("OR ROLLBACK", "OR ABORT", "OR REPLACE", "OR FAIL");
                this.sb.append(fromOptions);
                this.sb.append(" ");
            }
            this.errors.add("[SQLITE_CONSTRAINT]");
        }
        this.sb.append(table.getName());
        this.sb.append(" SET ");
        if (Randomly.getBoolean()) {
            this.sb.append("(");
            this.sb.append(columnsToUpdate.stream().map(c -> c.getName()).collect(Collectors.joining(", ")));
            this.sb.append(")");
            this.sb.append("=");
            this.sb.append("(");
            for (int i = 0; i < columnsToUpdate.size(); ++i) {
                if (i != 0) {
                    this.sb.append(", ");
                }
                this.updateValue((SQLite3Schema.SQLite3Column)columnsToUpdate.get(i));
            }
            this.sb.append(")");
        } else {
            this.updateColumns(columnsToUpdate);
        }
        if (Randomly.getBoolean()) {
            this.sb.append(" WHERE ");
            String whereClause = SQLite3Visitor.asString(new SQLite3ExpressionGenerator(this.globalState).setColumns(table.getColumns()).generateExpression());
            this.sb.append(whereClause);
        }
        SQLite3Errors.addInsertUpdateErrors(this.errors);
        this.errors.add("[SQLITE_ERROR] SQL error or missing database (parser stack overflow)");
        this.errors.add("[SQLITE_ERROR] SQL error or missing database (second argument to likelihood() must be a constant between 0.0 and 1.0)");
        this.errors.add("ORDER BY term out of range");
        this.errors.add("unknown function: json_type");
        SQLite3Errors.addInsertNowErrors(this.errors);
        SQLite3Errors.addExpectedExpressionErrors(this.errors);
        SQLite3Errors.addDeleteErrors(this.errors);
        return new SQLQueryAdapter(this.sb.toString(), this.errors, true);
    }

    @Override
    protected void updateValue(SQLite3Schema.SQLite3Column column) {
        if (column.isIntegerPrimaryKey()) {
            this.sb.append(SQLite3Visitor.asString(SQLite3Constant.createIntConstant(this.r.getInteger())));
        } else {
            this.sb.append(SQLite3Visitor.asString(SQLite3ExpressionGenerator.getRandomLiteralValue(this.globalState)));
        }
    }
}

