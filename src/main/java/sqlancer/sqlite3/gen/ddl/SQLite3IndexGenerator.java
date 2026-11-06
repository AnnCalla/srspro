/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.gen.ddl;

import java.sql.SQLException;
import java.util.List;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.sqlite3.SQLite3Errors;
import sqlancer.sqlite3.SQLite3GlobalState;
import sqlancer.sqlite3.SQLite3Options;
import sqlancer.sqlite3.SQLite3Provider;
import sqlancer.sqlite3.SQLite3ToStringVisitor;
import sqlancer.sqlite3.ast.SQLite3Expression;
import sqlancer.sqlite3.gen.SQLite3Common;
import sqlancer.sqlite3.gen.SQLite3ExpressionGenerator;
import sqlancer.sqlite3.schema.SQLite3Schema;

public class SQLite3IndexGenerator {
    private final ExpectedErrors errors = new ExpectedErrors();
    private final SQLite3GlobalState globalState;

    public static SQLQueryAdapter insertIndex(SQLite3GlobalState globalState) throws SQLException {
        if (((SQLite3Schema)globalState.getSchema()).getIndexNames().size() >= ((SQLite3Options)globalState.getDbmsSpecificOptions()).maxNumIndexes) {
            throw new IgnoreMeException();
        }
        return new SQLite3IndexGenerator(globalState).create();
    }

    public SQLite3IndexGenerator(SQLite3GlobalState globalState) throws SQLException {
        this.globalState = globalState;
    }

    private SQLQueryAdapter create() throws SQLException {
        SQLite3Schema.SQLite3Table t = ((SQLite3Schema)this.globalState.getSchema()).getRandomTableOrBailout(tab -> !tab.isView() && !tab.isVirtual() && !tab.isReadOnly());
        String q = this.createIndex(t, t.getColumns());
        this.errors.add("no such collation sequence: UINT");
        this.errors.add("[SQLITE_ERROR] SQL error or missing database (parser stack overflow)");
        this.errors.add("subqueries prohibited in index expressions");
        this.errors.add("subqueries prohibited in partial index WHERE clauses");
        this.errors.add("non-deterministic use of time() in an index");
        this.errors.add("non-deterministic use of strftime() in an index");
        this.errors.add("non-deterministic use of julianday() in an index");
        this.errors.add("non-deterministic use of date() in an index");
        this.errors.add("non-deterministic use of datetime() in an index");
        this.errors.add("The database file is locked");
        SQLite3Errors.addExpectedExpressionErrors(this.errors);
        if (!SQLite3Provider.mustKnowResult) {
            this.errors.add("non-deterministic functions prohibited");
        }
        this.errors.add("[SQLITE_ERROR] SQL error or missing database (no such column:");
        return new SQLQueryAdapter(q, this.errors, true);
    }

    private String createIndex(SQLite3Schema.SQLite3Table t, List<SQLite3Schema.SQLite3Column> columns) {
        StringBuilder sb = new StringBuilder();
        sb.append("CREATE");
        if (Randomly.getBoolean()) {
            this.errors.add("UNIQUE constraint failed ");
            sb.append(" UNIQUE");
        }
        sb.append(" INDEX");
        if (Randomly.getBoolean()) {
            sb.append(" IF NOT EXISTS");
        } else {
            this.errors.add("already exists");
        }
        sb.append(" ");
        sb.append(SQLite3Common.getFreeIndexName((SQLite3Schema)this.globalState.getSchema()));
        sb.append(" ON ");
        sb.append(t.getName());
        sb.append("(");
        for (int i = 0; i < columns.size(); ++i) {
            if (i != 0) {
                sb.append(",");
            }
            SQLite3Expression expr = new SQLite3ExpressionGenerator(this.globalState).setColumns(columns).deterministicOnly().generateExpression();
            SQLite3ToStringVisitor visitor = new SQLite3ToStringVisitor();
            visitor.fullyQualifiedNames = false;
            visitor.visit(expr);
            sb.append(visitor.get());
            if (Randomly.getBoolean()) {
                sb.append(SQLite3Common.getRandomCollate());
            }
            this.appendPotentialOrdering(sb);
        }
        sb.append(")");
        if (Randomly.getBoolean()) {
            sb.append(" WHERE ");
            SQLite3Expression expr = new SQLite3ExpressionGenerator(this.globalState).setColumns(columns).deterministicOnly().generateExpression();
            SQLite3ToStringVisitor visitor = new SQLite3ToStringVisitor();
            visitor.fullyQualifiedNames = false;
            visitor.visit(expr);
            sb.append(visitor.get());
        }
        return sb.toString();
    }

    private void appendPotentialOrdering(StringBuilder sb) {
        if (Randomly.getBoolean()) {
            if (Randomly.getBoolean()) {
                sb.append(" ASC");
            } else {
                sb.append(" DESC");
            }
        }
    }
}

