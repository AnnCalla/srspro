/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.oracle.tlp;

import java.sql.SQLException;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.ComparatorHelper;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.common.oracle.TestOracle;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.sqlite3.SQLite3Errors;
import sqlancer.sqlite3.SQLite3GlobalState;
import sqlancer.sqlite3.SQLite3Visitor;
import sqlancer.sqlite3.ast.SQLite3Expression;
import sqlancer.sqlite3.ast.SQLite3Select;
import sqlancer.sqlite3.ast.SQLite3UnaryOperation;
import sqlancer.sqlite3.gen.SQLite3Common;
import sqlancer.sqlite3.gen.SQLite3ExpressionGenerator;
import sqlancer.sqlite3.schema.SQLite3Schema;

public class SQLite3TLPHavingOracle
implements TestOracle<SQLite3GlobalState> {
    private final SQLite3GlobalState state;
    private final ExpectedErrors errors = new ExpectedErrors();
    private String generatedQueryString;

    public SQLite3TLPHavingOracle(SQLite3GlobalState state) {
        this.state = state;
        SQLite3Errors.addExpectedExpressionErrors(this.errors);
        this.errors.add("no such column");
        this.errors.add("ON clause references tables to its right");
    }

    @Override
    public void check() throws SQLException {
        String originalQueryString;
        SQLite3Schema s = (SQLite3Schema)this.state.getSchema();
        SQLite3Schema.SQLite3Tables targetTables = s.getRandomTableNonEmptyTables();
        List<SQLite3Expression> groupByColumns = Randomly.nonEmptySubset(targetTables.getColumns()).stream().map(c -> new SQLite3Expression.SQLite3ColumnName((SQLite3Schema.SQLite3Column)c, null)).collect(Collectors.toList());
        List<SQLite3Schema.SQLite3Column> columns = targetTables.getColumns();
        SQLite3ExpressionGenerator gen = new SQLite3ExpressionGenerator(this.state).setColumns(columns);
        SQLite3Select select = new SQLite3Select();
        select.setFetchColumns(groupByColumns);
        List<SQLite3Schema.SQLite3Table> tables = targetTables.getTables();
        List<SQLite3Expression.Join> joinStatements = gen.getRandomJoinClauses(tables);
        List<SQLite3Expression> from = SQLite3Common.getTableRefs(tables, (SQLite3Schema)this.state.getSchema());
        select.setJoinClauses(joinStatements);
        select.setSelectType(SQLite3Select.SelectType.ALL);
        select.setFromList(from);
        select.setGroupByClause(groupByColumns);
        select.setHavingClause((SQLite3Expression)null);
        this.generatedQueryString = originalQueryString = SQLite3Visitor.asString(select);
        List<String> resultSet = ComparatorHelper.getResultSetFirstColumnAsString(originalQueryString, this.errors, this.state);
        SQLite3Expression predicate = gen.getHavingClause();
        select.setHavingClause(predicate);
        String firstQueryString = SQLite3Visitor.asString(select);
        select.setHavingClause(new SQLite3UnaryOperation(SQLite3UnaryOperation.UnaryOperator.NOT, predicate));
        String secondQueryString = SQLite3Visitor.asString(select);
        select.setHavingClause(new SQLite3Expression.SQLite3PostfixUnaryOperation(SQLite3Expression.SQLite3PostfixUnaryOperation.PostfixUnaryOperator.ISNULL, predicate));
        String thirdQueryString = SQLite3Visitor.asString(select);
        String combinedString = firstQueryString + " UNION ALL " + secondQueryString + " UNION ALL " + thirdQueryString;
        if (combinedString.contains("EXIST")) {
            throw new IgnoreMeException();
        }
        List<String> secondResultSet = ComparatorHelper.getResultSetFirstColumnAsString(combinedString, this.errors, this.state);
        if (this.state.getOptions().logEachSelect()) {
            this.state.getLogger().writeCurrent(originalQueryString);
            this.state.getLogger().writeCurrent(combinedString);
        }
        if (new HashSet<String>(resultSet).size() != new HashSet<String>(secondResultSet).size()) {
            throw new AssertionError((Object)(originalQueryString + ";\n" + combinedString + ";"));
        }
    }

    @Override
    public String getLastQueryString() {
        return this.generatedQueryString;
    }
}

