/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.oracle;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.SQLConnection;
import sqlancer.StateToReproduce;
import sqlancer.common.oracle.PivotedQuerySynthesisBase;
import sqlancer.common.query.Query;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.sqlite3.SQLite3Errors;
import sqlancer.sqlite3.SQLite3GlobalState;
import sqlancer.sqlite3.SQLite3Visitor;
import sqlancer.sqlite3.ast.SQLite3Aggregate;
import sqlancer.sqlite3.ast.SQLite3Cast;
import sqlancer.sqlite3.ast.SQLite3Constant;
import sqlancer.sqlite3.ast.SQLite3Expression;
import sqlancer.sqlite3.ast.SQLite3Select;
import sqlancer.sqlite3.ast.SQLite3UnaryOperation;
import sqlancer.sqlite3.ast.SQLite3WindowFunction;
import sqlancer.sqlite3.gen.SQLite3Common;
import sqlancer.sqlite3.gen.SQLite3ExpressionGenerator;
import sqlancer.sqlite3.schema.SQLite3DataType;
import sqlancer.sqlite3.schema.SQLite3Schema;

public class SQLite3PivotedQuerySynthesisOracle
extends PivotedQuerySynthesisBase<SQLite3GlobalState, SQLite3Schema.SQLite3RowValue, SQLite3Expression, SQLConnection> {
    private List<SQLite3Schema.SQLite3Column> fetchColumns;
    private StateToReproduce.OracleRunReproductionState localState;

    public SQLite3PivotedQuerySynthesisOracle(SQLite3GlobalState globalState) {
        super(globalState);
    }

    @Override
    public Query<SQLConnection> getRectifiedQuery() throws SQLException {
        SQLite3Select selectStatement = this.getQuery();
        SQLite3Errors.addExpectedExpressionErrors(this.errors);
        return new SQLQueryAdapter(SQLite3Visitor.asString(selectStatement), this.errors);
    }

    public SQLite3Select getQuery() throws SQLException {
        assert (!((SQLite3Schema)((SQLite3GlobalState)this.globalState).getSchema()).getDatabaseTables().isEmpty());
        this.localState = ((SQLite3GlobalState)this.globalState).getState().getLocalState();
        assert (this.localState != null);
        SQLite3Schema.SQLite3Tables randomFromTables = ((SQLite3Schema)((SQLite3GlobalState)this.globalState).getSchema()).getRandomTableNonEmptyTables();
        List<SQLite3Schema.SQLite3Table> tables = randomFromTables.getTables();
        this.pivotRow = randomFromTables.getRandomRowValue((SQLConnection)((SQLite3GlobalState)this.globalState).getConnection());
        SQLite3Select selectStatement = new SQLite3Select();
        selectStatement.setSelectType(Randomly.fromOptions(SQLite3Select.SelectType.values()));
        List<SQLite3Schema.SQLite3Column> columns = randomFromTables.getColumns();
        List<SQLite3Schema.SQLite3Column> columnsWithoutRowid = columns.stream().filter(c -> !SQLite3Schema.ROWID_STRINGS.contains(c.getName())).collect(Collectors.toList());
        List<SQLite3Expression.Join> joinStatements = this.getJoinStatements((SQLite3GlobalState)this.globalState, tables, columnsWithoutRowid);
        selectStatement.setJoinClauses(joinStatements);
        selectStatement.setFromList(SQLite3Common.getTableRefs(tables, (SQLite3Schema)((SQLite3GlobalState)this.globalState).getSchema()));
        this.fetchColumns = Randomly.nonEmptySubset(columnsWithoutRowid);
        ArrayList<SQLite3Schema.SQLite3Table> allTables = new ArrayList<SQLite3Schema.SQLite3Table>();
        allTables.addAll(tables);
        allTables.addAll(joinStatements.stream().map(join -> join.getTable()).collect(Collectors.toList()));
        boolean allTablesContainOneRow = allTables.stream().allMatch(t -> t.getNrRows((SQLite3GlobalState)this.globalState) == 1L);
        boolean testAggregateFunctions = allTablesContainOneRow && ((SQLite3GlobalState)this.globalState).getOptions().testAggregateFunctionsPQS();
        this.pivotRowExpression = this.getColExpressions(testAggregateFunctions, columnsWithoutRowid);
        selectStatement.setFetchColumns(this.pivotRowExpression);
        SQLite3Expression whereClause = this.generateRectifiedExpression(columnsWithoutRowid, (SQLite3Schema.SQLite3RowValue)this.pivotRow, false);
        selectStatement.setWhereClause(whereClause);
        List<SQLite3Expression> groupByClause = this.generateGroupByClause(columnsWithoutRowid, (SQLite3Schema.SQLite3RowValue)this.pivotRow, allTablesContainOneRow);
        selectStatement.setGroupByClause(groupByClause);
        SQLite3Expression limitClause = this.generateLimit((long)Math.pow(((SQLite3GlobalState)this.globalState).getOptions().getMaxNumberInserts(), joinStatements.size() + randomFromTables.getTables().size()));
        selectStatement.setLimitClause(limitClause);
        if (limitClause != null) {
            SQLite3Expression offsetClause = this.generateOffset();
            selectStatement.setOffsetClause(offsetClause);
        }
        List<SQLite3Expression> orderBy = new SQLite3ExpressionGenerator((SQLite3GlobalState)this.globalState).generateOrderBys();
        selectStatement.setOrderByClauses(orderBy);
        if (!groupByClause.isEmpty() && Randomly.getBoolean()) {
            selectStatement.setHavingClause(this.generateRectifiedExpression(columns, (SQLite3Schema.SQLite3RowValue)this.pivotRow, true));
        }
        return selectStatement;
    }

    private List<SQLite3Expression.Join> getJoinStatements(SQLite3GlobalState globalState, List<SQLite3Schema.SQLite3Table> tables, List<SQLite3Schema.SQLite3Column> columns) {
        List<SQLite3Expression.Join> joinStatements = new SQLite3ExpressionGenerator(globalState).getRandomJoinClauses(tables);
        for (SQLite3Expression.Join j : joinStatements) {
            if (j.getType() == SQLite3Expression.Join.JoinType.NATURAL) {
                j.setType(SQLite3Expression.Join.JoinType.INNER);
            }
            j.setOnClause(this.generateRectifiedExpression(columns, (SQLite3Schema.SQLite3RowValue)this.pivotRow, false));
        }
        this.errors.add("ON clause references tables to its right");
        return joinStatements;
    }

    private List<SQLite3Expression> getColExpressions(boolean testAggregateFunctions, List<SQLite3Schema.SQLite3Column> columns) {
        ArrayList<SQLite3Expression> colExpressions = new ArrayList<SQLite3Expression>();
        for (SQLite3Schema.SQLite3Column c : this.fetchColumns) {
            SQLite3Expression colName = new SQLite3Expression.SQLite3ColumnName(c, (SQLite3Constant)((SQLite3Schema.SQLite3RowValue)this.pivotRow).getValues().get(c));
            if (testAggregateFunctions && Randomly.getBoolean()) {
                boolean generateDistinct = Randomly.getBooleanWithRatherLowProbability();
                if (generateDistinct) {
                    colName = new SQLite3Expression.SQLite3Distinct(colName);
                }
                SQLite3Aggregate.SQLite3AggregateFunction aggFunc = SQLite3Aggregate.SQLite3AggregateFunction.getRandom((SQLite3DataType)((Object)c.getType()));
                colName = new SQLite3Aggregate(Arrays.asList(colName), aggFunc);
                if (Randomly.getBoolean() && !generateDistinct) {
                    colName = this.generateWindowFunction(columns, colName, true);
                }
                this.errors.add("second argument to nth_value must be a positive integer");
            }
            if (Randomly.getBoolean()) {
                SQLite3Expression randomExpression = new SQLite3ExpressionGenerator((SQLite3GlobalState)this.globalState).setColumns(columns).generateResultKnownExpression();
                colExpressions.add(randomExpression);
                continue;
            }
            colExpressions.add(colName);
        }
        if (testAggregateFunctions) {
            SQLite3WindowFunction windowFunction = SQLite3WindowFunction.getRandom(columns, (SQLite3GlobalState)this.globalState);
            SQLite3Expression windowExpr = this.generateWindowFunction(columns, windowFunction, false);
            colExpressions.add(windowExpr);
        }
        for (SQLite3Expression expr : colExpressions) {
            if (expr.getExpectedValue() != null) continue;
            throw new IgnoreMeException();
        }
        return colExpressions;
    }

    private SQLite3Expression generateOffset() {
        if (Randomly.getBoolean()) {
            return SQLite3Constant.createIntConstant(0L);
        }
        return null;
    }

    @Override
    protected Query<SQLConnection> getContainmentCheckQuery(Query<?> query) throws SQLException {
        StringBuilder sb = new StringBuilder();
        sb.append("SELECT ");
        String checkForContainmentValues = this.getGeneralizedPivotRowValues();
        sb.append(checkForContainmentValues);
        ((SQLite3GlobalState)this.globalState).getState().getLocalState().log("-- we expect the following expression to be contained in the result set: " + checkForContainmentValues);
        sb.append(" INTERSECT SELECT * FROM (");
        sb.append(query.getUnterminatedQueryString());
        sb.append(")");
        String resultingQueryString = sb.toString();
        return new SQLQueryAdapter(resultingQueryString, query.getExpectedErrors());
    }

    private String getGeneralizedPivotRowValues() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < this.pivotRowExpression.size(); ++i) {
            SQLite3Constant expectedValue;
            String value;
            if (i != 0) {
                sb.append(", ");
            }
            if ((value = SQLite3Visitor.asString(expectedValue = ((SQLite3Expression)this.pivotRowExpression.get(i)).getExpectedValue())).contains("�") || value.contains(" ")) {
                throw new IgnoreMeException();
            }
            sb.append(value);
        }
        return sb.toString();
    }

    private SQLite3Expression generateLimit(long l) {
        if (Randomly.getBoolean()) {
            return SQLite3Constant.createIntConstant(((SQLite3GlobalState)this.globalState).getRandomly().getLong(l, Long.MAX_VALUE));
        }
        return null;
    }

    private List<SQLite3Expression> generateGroupByClause(List<SQLite3Schema.SQLite3Column> columns, SQLite3Schema.SQLite3RowValue rw, boolean allTablesContainOneRow) {
        this.errors.add("GROUP BY term out of range");
        if (allTablesContainOneRow && Randomly.getBoolean()) {
            ArrayList<SQLite3Expression> collect = new ArrayList<SQLite3Expression>();
            for (int i = 0; i < Randomly.smallNumber(); ++i) {
                collect.add(new SQLite3ExpressionGenerator((SQLite3GlobalState)this.globalState).setColumns(columns).setRowValue(rw).generateExpression());
            }
            return collect;
        }
        if (Randomly.getBoolean()) {
            List<SQLite3Expression> collect = columns.stream().map(c -> new SQLite3Expression.SQLite3ColumnName((SQLite3Schema.SQLite3Column)c, (SQLite3Constant)rw.getValues().get(c))).collect(Collectors.toList());
            if (Randomly.getBoolean()) {
                for (int i = 0; i < Randomly.smallNumber(); ++i) {
                    collect.add(new SQLite3ExpressionGenerator((SQLite3GlobalState)this.globalState).setColumns(columns).setRowValue(rw).generateExpression());
                }
            }
            return collect;
        }
        return Collections.emptyList();
    }

    private SQLite3Expression generateRectifiedExpression(List<SQLite3Schema.SQLite3Column> columns, SQLite3Schema.SQLite3RowValue pivotRow, boolean allowAggregates) {
        SQLite3Expression expr;
        SQLite3ExpressionGenerator gen = new SQLite3ExpressionGenerator((SQLite3GlobalState)this.globalState).setRowValue(pivotRow).setColumns(columns);
        if (allowAggregates) {
            gen = gen.allowAggregateFunctions();
        }
        SQLite3Expression rectifiedPredicate = (expr = gen.generateResultKnownExpression()).getExpectedValue().isNull() ? new SQLite3Expression.SQLite3PostfixUnaryOperation(SQLite3Expression.SQLite3PostfixUnaryOperation.PostfixUnaryOperator.ISNULL, expr) : (SQLite3Cast.isTrue(expr.getExpectedValue()).get() != false ? expr : new SQLite3UnaryOperation(SQLite3UnaryOperation.UnaryOperator.NOT, expr));
        this.rectifiedPredicates.add(rectifiedPredicate);
        return rectifiedPredicate;
    }

    private SQLite3Expression generateWindowFunction(List<SQLite3Schema.SQLite3Column> columns, SQLite3Expression colName, boolean allowFilter) {
        StringBuilder sb = new StringBuilder();
        if (Randomly.getBoolean() && allowFilter) {
            this.appendFilter(columns, sb);
        }
        sb.append(" OVER ");
        sb.append("(");
        if (Randomly.getBoolean()) {
            this.appendPartitionBy(columns, sb);
        }
        if (Randomly.getBoolean()) {
            sb.append(SQLite3Common.getOrderByAsString(columns, (SQLite3GlobalState)this.globalState));
        }
        if (Randomly.getBoolean()) {
            sb.append(" ");
            sb.append(Randomly.fromOptions("RANGE", "ROWS", "GROUPS"));
            sb.append(" ");
            switch (Randomly.fromOptions(FrameSpec.values())) {
                case BETWEEN: {
                    sb.append("BETWEEN");
                    sb.append(" UNBOUNDED PRECEDING AND CURRENT ROW");
                    break;
                }
                case UNBOUNDED_PRECEDING: {
                    sb.append("UNBOUNDED PRECEDING");
                    break;
                }
                case CURRENT_ROW: {
                    sb.append("CURRENT ROW");
                    break;
                }
                default: {
                    throw new AssertionError();
                }
            }
            if (Randomly.getBoolean()) {
                sb.append(" EXCLUDE ");
                sb.append(Randomly.fromOptions("NO OTHERS", "TIES"));
            }
        }
        sb.append(")");
        SQLite3Expression.SQLite3PostfixText windowFunction = new SQLite3Expression.SQLite3PostfixText(colName, sb.toString(), colName.getExpectedValue());
        this.errors.add("misuse of aggregate");
        return windowFunction;
    }

    private void appendFilter(List<SQLite3Schema.SQLite3Column> columns, StringBuilder sb) {
        sb.append(" FILTER (WHERE ");
        sb.append(SQLite3Visitor.asString(this.generateRectifiedExpression(columns, (SQLite3Schema.SQLite3RowValue)this.pivotRow, false)));
        sb.append(")");
    }

    private void appendPartitionBy(List<SQLite3Schema.SQLite3Column> columns, StringBuilder sb) {
        sb.append(" PARTITION BY ");
        for (int i = 0; i < Randomly.smallNumber() + 1; ++i) {
            String orderingTerm;
            if (i != 0) {
                sb.append(", ");
            }
            while ((orderingTerm = SQLite3Common.getOrderingTerm(columns, (SQLite3GlobalState)this.globalState)).contains("ASC") || orderingTerm.contains("DESC")) {
            }
            sb.append(orderingTerm);
        }
    }

    @Override
    protected String getExpectedValues(SQLite3Expression expr) {
        return SQLite3Visitor.asExpectedValues(expr);
    }

    private static enum FrameSpec {
        BETWEEN,
        UNBOUNDED_PRECEDING,
        CURRENT_ROW;

    }
}

