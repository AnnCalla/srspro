/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.oracle.tlp;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import sqlancer.ComparatorHelper;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.common.oracle.TestOracle;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.common.query.SQLancerResultSet;
import sqlancer.sqlite3.SQLite3Errors;
import sqlancer.sqlite3.SQLite3GlobalState;
import sqlancer.sqlite3.SQLite3Visitor;
import sqlancer.sqlite3.ast.SQLite3Aggregate;
import sqlancer.sqlite3.ast.SQLite3Expression;
import sqlancer.sqlite3.ast.SQLite3Select;
import sqlancer.sqlite3.ast.SQLite3UnaryOperation;
import sqlancer.sqlite3.gen.SQLite3Common;
import sqlancer.sqlite3.gen.SQLite3ExpressionGenerator;
import sqlancer.sqlite3.schema.SQLite3Schema;

public class SQLite3TLPAggregateOracle
implements TestOracle<SQLite3GlobalState> {
    private final SQLite3GlobalState state;
    private final ExpectedErrors errors = new ExpectedErrors();
    private SQLite3ExpressionGenerator gen;
    private String generatedQueryString;

    public SQLite3TLPAggregateOracle(SQLite3GlobalState state) {
        this.state = state;
        SQLite3Errors.addExpectedExpressionErrors(this.errors);
    }

    @Override
    public void check() throws SQLException {
        String secondResult;
        String firstResult;
        String originalQuery;
        SQLite3Schema s = (SQLite3Schema)this.state.getSchema();
        SQLite3Schema.SQLite3Tables targetTables = s.getRandomTableNonEmptyTables();
        this.gen = new SQLite3ExpressionGenerator(this.state).setColumns(targetTables.getColumns());
        SQLite3Select select = new SQLite3Select();
        SQLite3Aggregate.SQLite3AggregateFunction windowFunction = Randomly.fromOptions(SQLite3Aggregate.SQLite3AggregateFunction.MIN, SQLite3Aggregate.SQLite3AggregateFunction.MAX, SQLite3Aggregate.SQLite3AggregateFunction.SUM, SQLite3Aggregate.SQLite3AggregateFunction.TOTAL);
        SQLite3Aggregate aggregate = new SQLite3Aggregate(this.gen.getRandomExpressions(1), windowFunction);
        select.setFetchColumns(Arrays.asList(aggregate));
        List<SQLite3Expression> from = SQLite3Common.getTableRefs(targetTables.getTables(), s);
        select.setFromList(from);
        if (Randomly.getBoolean()) {
            select.setOrderByClauses(this.gen.generateOrderBys());
        }
        this.generatedQueryString = originalQuery = SQLite3Visitor.asString(select);
        SQLite3Expression whereClause = this.gen.generateExpression();
        SQLite3UnaryOperation negatedClause = new SQLite3UnaryOperation(SQLite3UnaryOperation.UnaryOperator.NOT, whereClause);
        SQLite3Expression.SQLite3PostfixUnaryOperation notNullClause = new SQLite3Expression.SQLite3PostfixUnaryOperation(SQLite3Expression.SQLite3PostfixUnaryOperation.PostfixUnaryOperator.ISNULL, whereClause);
        SQLite3Select leftSelect = this.getSelect(aggregate, from, whereClause);
        SQLite3Select middleSelect = this.getSelect(aggregate, from, negatedClause);
        SQLite3Select rightSelect = this.getSelect(aggregate, from, notNullClause);
        String aggreateMethod = aggregate.getFunc() == SQLite3Aggregate.SQLite3AggregateFunction.COUNT_ALL ? SQLite3Aggregate.SQLite3AggregateFunction.COUNT.toString() : aggregate.getFunc().toString();
        String metamorphicText = "SELECT " + aggreateMethod + "(aggr) FROM (";
        metamorphicText = metamorphicText + SQLite3Visitor.asString(leftSelect) + " UNION ALL " + SQLite3Visitor.asString(middleSelect) + " UNION ALL " + SQLite3Visitor.asString(rightSelect);
        metamorphicText = metamorphicText + ")";
        SQLQueryAdapter q = new SQLQueryAdapter(originalQuery, this.errors);
        try (SQLancerResultSet result = q.executeAndGet(this.state, new String[0]);){
            if (result == null) {
                throw new IgnoreMeException();
            }
            firstResult = result.getString(1);
        }
        catch (Exception e) {
            throw new IgnoreMeException();
        }
        SQLQueryAdapter q2 = new SQLQueryAdapter(metamorphicText, this.errors);
        try (SQLancerResultSet result = q2.executeAndGet(this.state, new String[0]);){
            if (result == null) {
                throw new IgnoreMeException();
            }
            secondResult = result.getString(1);
        }
        catch (Exception e) {
            throw new IgnoreMeException();
        }
        this.state.getState().getLocalState().log("--" + originalQuery + "\n--" + metamorphicText + "\n-- " + firstResult + "\n-- " + secondResult);
        if ((firstResult == null && secondResult != null || firstResult != null && !firstResult.contentEquals(secondResult)) && !ComparatorHelper.isEqualDouble(firstResult, secondResult)) {
            throw new AssertionError();
        }
    }

    private SQLite3Select getSelect(SQLite3Aggregate aggregate, List<SQLite3Expression> from, SQLite3Expression whereClause) {
        SQLite3Select leftSelect = new SQLite3Select();
        leftSelect.setFetchColumns(Arrays.asList(new SQLite3Expression.SQLite3PostfixText(aggregate, " as aggr", null)));
        leftSelect.setFromList(from);
        leftSelect.setWhereClause(whereClause);
        if (Randomly.getBooleanWithRatherLowProbability()) {
            leftSelect.setGroupByClause(this.gen.getRandomExpressions(Randomly.smallNumber() + 1));
        }
        if (Randomly.getBoolean()) {
            leftSelect.setOrderByClauses(this.gen.generateOrderBys());
        }
        return leftSelect;
    }

    @Override
    public String getLastQueryString() {
        return this.generatedQueryString;
    }
}

