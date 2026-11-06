/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.oracle;

import java.sql.SQLException;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.SQLConnection;
import sqlancer.common.gen.UntypedExpressionGenerator;
import sqlancer.common.oracle.PivotedQuerySynthesisBase;
import sqlancer.common.query.Query;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.mysql.MySQLErrors;
import sqlancer.mysql.MySQLGlobalState;
import sqlancer.mysql.MySQLSchema;
import sqlancer.mysql.MySQLVisitor;
import sqlancer.mysql.ast.MySQLColumnReference;
import sqlancer.mysql.ast.MySQLConstant;
import sqlancer.mysql.ast.MySQLExpression;
import sqlancer.mysql.ast.MySQLSelect;
import sqlancer.mysql.ast.MySQLTableReference;
import sqlancer.mysql.ast.MySQLUnaryPostfixOperation;
import sqlancer.mysql.ast.MySQLUnaryPrefixOperation;
import sqlancer.mysql.gen.MySQLExpressionGenerator;

public class MySQLPivotedQuerySynthesisOracle
extends PivotedQuerySynthesisBase<MySQLGlobalState, MySQLSchema.MySQLRowValue, MySQLExpression, SQLConnection> {
    private List<MySQLExpression> fetchColumns;
    private List<MySQLSchema.MySQLColumn> columns;

    public MySQLPivotedQuerySynthesisOracle(MySQLGlobalState globalState) throws SQLException {
        super(globalState);
        MySQLErrors.addExpressionErrors(this.errors);
        this.errors.add("in 'order clause'");
    }

    @Override
    public Query<SQLConnection> getRectifiedQuery() throws SQLException {
        MySQLSchema.MySQLTables randomFromTables = ((MySQLSchema)((MySQLGlobalState)this.globalState).getSchema()).getRandomTableNonEmptyTables();
        List<MySQLSchema.MySQLTable> tables = randomFromTables.getTables();
        MySQLSelect selectStatement = new MySQLSelect();
        selectStatement.setSelectType(Randomly.fromOptions(MySQLSelect.SelectType.values()));
        this.columns = randomFromTables.getColumns();
        this.pivotRow = randomFromTables.getRandomRowValue((SQLConnection)((MySQLGlobalState)this.globalState).getConnection());
        selectStatement.setFromList(tables.stream().map(t -> new MySQLTableReference((MySQLSchema.MySQLTable)t)).collect(Collectors.toList()));
        this.fetchColumns = this.columns.stream().map(c -> new MySQLColumnReference((MySQLSchema.MySQLColumn)c, null)).collect(Collectors.toList());
        selectStatement.setFetchColumns(this.fetchColumns);
        MySQLExpression whereClause = this.generateRectifiedExpression(this.columns, (MySQLSchema.MySQLRowValue)this.pivotRow);
        selectStatement.setWhereClause(whereClause);
        List<MySQLExpression> groupByClause = this.generateGroupByClause(this.columns, (MySQLSchema.MySQLRowValue)this.pivotRow);
        selectStatement.setGroupByExpressions(groupByClause);
        MySQLConstant limitClause = this.generateLimit();
        selectStatement.setLimitClause(limitClause);
        if (limitClause != null) {
            MySQLExpression offsetClause = this.generateOffset();
            selectStatement.setOffsetClause(offsetClause);
        }
        List<String> modifiers = Randomly.subset("STRAIGHT_JOIN", "SQL_SMALL_RESULT", "SQL_BIG_RESULT", "SQL_NO_CACHE");
        selectStatement.setModifiers(modifiers);
        List orderBy = ((UntypedExpressionGenerator)new MySQLExpressionGenerator((MySQLGlobalState)this.globalState).setColumns(this.columns)).generateOrderBys();
        selectStatement.setOrderByClauses(orderBy);
        return new SQLQueryAdapter(MySQLVisitor.asString(selectStatement), this.errors);
    }

    private List<MySQLExpression> generateGroupByClause(List<MySQLSchema.MySQLColumn> columns, MySQLSchema.MySQLRowValue rw) {
        if (Randomly.getBoolean()) {
            return columns.stream().map(c -> MySQLColumnReference.create(c, (MySQLConstant)rw.getValues().get(c))).collect(Collectors.toList());
        }
        return Collections.emptyList();
    }

    private MySQLConstant generateLimit() {
        if (Randomly.getBoolean()) {
            return MySQLConstant.createIntConstant(Integer.MAX_VALUE);
        }
        return null;
    }

    private MySQLExpression generateOffset() {
        if (Randomly.getBoolean()) {
            return MySQLConstant.createIntConstantNotAsBoolean(0L);
        }
        return null;
    }

    private MySQLExpression generateRectifiedExpression(List<MySQLSchema.MySQLColumn> columns, MySQLSchema.MySQLRowValue rw) {
        MySQLExpression expression = (MySQLExpression)((UntypedExpressionGenerator)new MySQLExpressionGenerator((MySQLGlobalState)this.globalState).setRowVal(rw).setColumns(columns)).generateExpression();
        MySQLConstant expectedValue = expression.getExpectedValue();
        MySQLExpression result = expectedValue.isNull() ? new MySQLUnaryPostfixOperation(expression, MySQLUnaryPostfixOperation.UnaryPostfixOperator.IS_NULL, false) : (expectedValue.asBooleanNotNull() ? expression : new MySQLUnaryPrefixOperation(expression, MySQLUnaryPrefixOperation.MySQLUnaryPrefixOperator.NOT));
        this.rectifiedPredicates.add(result);
        return result;
    }

    @Override
    protected Query<SQLConnection> getContainmentCheckQuery(Query<?> query) throws SQLException {
        StringBuilder sb = new StringBuilder();
        sb.append("SELECT * FROM (");
        sb.append(query.getUnterminatedQueryString());
        sb.append(") as result WHERE ");
        int i = 0;
        for (MySQLSchema.MySQLColumn c : this.columns) {
            if (i++ != 0) {
                sb.append(" AND ");
            }
            sb.append("result.");
            sb.append("ref");
            sb.append(i - 1);
            if (((MySQLConstant)((MySQLSchema.MySQLRowValue)this.pivotRow).getValues().get(c)).isNull()) {
                sb.append(" IS NULL");
                continue;
            }
            sb.append(" = ");
            sb.append(((MySQLConstant)((MySQLSchema.MySQLRowValue)this.pivotRow).getValues().get(c)).getTextRepresentation());
        }
        String resultingQueryString = sb.toString();
        return new SQLQueryAdapter(resultingQueryString, query.getExpectedErrors());
    }

    @Override
    protected String getExpectedValues(MySQLExpression expr) {
        return MySQLVisitor.asExpectedValues(expr);
    }
}

