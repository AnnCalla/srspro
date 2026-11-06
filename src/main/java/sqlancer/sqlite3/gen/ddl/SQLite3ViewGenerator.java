/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.gen.ddl;

import java.sql.SQLException;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.common.DBMSCommon;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.sqlite3.SQLite3Errors;
import sqlancer.sqlite3.SQLite3GlobalState;
import sqlancer.sqlite3.SQLite3Options;
import sqlancer.sqlite3.SQLite3OracleFactory;
import sqlancer.sqlite3.SQLite3Visitor;
import sqlancer.sqlite3.ast.SQLite3Expression;
import sqlancer.sqlite3.ast.SQLite3Select;
import sqlancer.sqlite3.gen.SQLite3Common;
import sqlancer.sqlite3.oracle.SQLite3RandomQuerySynthesizer;
import sqlancer.sqlite3.schema.SQLite3Schema;

public final class SQLite3ViewGenerator {
    private SQLite3ViewGenerator() {
    }

    public static SQLQueryAdapter dropView(SQLite3GlobalState globalState) {
        SQLite3Schema s = (SQLite3Schema)globalState.getSchema();
        StringBuilder sb = new StringBuilder("DROP VIEW ");
        sb.append(((SQLite3Schema.SQLite3Table)s.getRandomViewOrBailout()).getName());
        return new SQLQueryAdapter(sb.toString(), true);
    }

    public static SQLQueryAdapter generate(SQLite3GlobalState globalState) throws SQLException {
        SQLite3Expression randomQuery;
        if (((SQLite3Schema)globalState.getSchema()).getTables().getTables().size() >= ((SQLite3Options)globalState.getDbmsSpecificOptions()).maxNumTables) {
            throw new IgnoreMeException();
        }
        StringBuilder sb = new StringBuilder();
        sb.append("CREATE");
        if (((SQLite3Options)globalState.getDbmsSpecificOptions()).testTempTables && Randomly.getBoolean()) {
            sb.append(" ");
            sb.append(Randomly.fromOptions("TEMP", "TEMPORARY"));
        }
        sb.append(" VIEW ");
        if (Randomly.getBoolean()) {
            sb.append(" IF NOT EXISTS ");
        }
        sb.append(SQLite3Common.getFreeViewName((SQLite3Schema)globalState.getSchema()));
        ExpectedErrors errors = new ExpectedErrors();
        SQLite3Errors.addExpectedExpressionErrors(errors);
        errors.add("is circularly defined");
        errors.add("unsupported frame specification");
        errors.add("The database file is locked");
        int size = 1 + Randomly.smallNumber();
        SQLite3ViewGenerator.columnNamesAs(sb, size);
        do {
            randomQuery = SQLite3RandomQuerySynthesizer.generate(globalState, size);
        } while (((SQLite3Options)globalState.getDbmsSpecificOptions()).oracles == SQLite3OracleFactory.PQS && !SQLite3ViewGenerator.checkAffinity(randomQuery));
        sb.append(SQLite3Visitor.asString(randomQuery));
        return new SQLQueryAdapter(sb.toString(), errors, true);
    }

    private static boolean checkAffinity(SQLite3Expression randomQuery) {
        if (randomQuery instanceof SQLite3Select) {
            for (SQLite3Expression expr : ((SQLite3Select)randomQuery).getFetchColumns()) {
                if (expr.getExpectedValue() != null && expr.getAffinity() == null && expr.getImplicitCollateSequence() == null && expr.getExplicitCollateSequence() == null) continue;
                return false;
            }
            return true;
        }
        return false;
    }

    private static void columnNamesAs(StringBuilder sb, int size) {
        sb.append("(");
        for (int i = 0; i < size; ++i) {
            if (i != 0) {
                sb.append(", ");
            }
            sb.append(DBMSCommon.createColumnName(i));
        }
        sb.append(")");
        sb.append(" AS ");
    }
}

