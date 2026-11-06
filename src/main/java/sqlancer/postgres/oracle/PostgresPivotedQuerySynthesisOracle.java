/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.oracle;

import java.sql.SQLException;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.SQLConnection;
import sqlancer.common.oracle.PivotedQuerySynthesisBase;
import sqlancer.common.query.Query;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.postgres.PostgresGlobalState;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.PostgresVisitor;
import sqlancer.postgres.ast.PostgresColumnValue;
import sqlancer.postgres.ast.PostgresConstant;
import sqlancer.postgres.ast.PostgresExpression;
import sqlancer.postgres.ast.PostgresPostfixOperation;
import sqlancer.postgres.ast.PostgresSelect;
import sqlancer.postgres.gen.PostgresCommon;
import sqlancer.postgres.gen.PostgresExpressionGenerator;

public class PostgresPivotedQuerySynthesisOracle
extends PivotedQuerySynthesisBase<PostgresGlobalState, PostgresSchema.PostgresRowValue, PostgresExpression, SQLConnection> {
    private List<PostgresSchema.PostgresColumn> fetchColumns;

    public PostgresPivotedQuerySynthesisOracle(PostgresGlobalState globalState) throws SQLException {
        super(globalState);
        PostgresCommon.addCommonExpressionErrors(this.errors);
        PostgresCommon.addCommonFetchErrors(this.errors);
    }

    public SQLQueryAdapter getRectifiedQuery() throws SQLException {
        PostgresSchema.PostgresTables randomFromTables = ((PostgresSchema)((PostgresGlobalState)this.globalState).getSchema()).getRandomTableNonEmptyTables();
        PostgresSelect selectStatement = new PostgresSelect();
        selectStatement.setSelectType(Randomly.fromOptions(PostgresSelect.SelectType.values()));
        List<PostgresSchema.PostgresColumn> columns = randomFromTables.getColumns();
        this.pivotRow = randomFromTables.getRandomRowValue((SQLConnection)((PostgresGlobalState)this.globalState).getConnection());
        this.fetchColumns = columns;
        selectStatement.setFromList(randomFromTables.getTables().stream().map(t -> new PostgresSelect.PostgresFromTable((PostgresSchema.PostgresTable)t, false)).collect(Collectors.toList()));
        selectStatement.setFetchColumns(this.fetchColumns.stream().map(c -> new PostgresColumnValue(this.getFetchValueAliasedColumn((PostgresSchema.PostgresColumn)c), (PostgresConstant)((PostgresSchema.PostgresRowValue)this.pivotRow).getValues().get(c))).collect(Collectors.toList()));
        PostgresExpression whereClause = this.generateRectifiedExpression(columns, (PostgresSchema.PostgresRowValue)this.pivotRow);
        selectStatement.setWhereClause(whereClause);
        List<PostgresExpression> groupByClause = this.generateGroupByClause(columns, (PostgresSchema.PostgresRowValue)this.pivotRow);
        selectStatement.setGroupByExpressions(groupByClause);
        PostgresConstant limitClause = this.generateLimit();
        selectStatement.setLimitClause(limitClause);
        if (limitClause != null) {
            PostgresExpression offsetClause = this.generateOffset();
            selectStatement.setOffsetClause(offsetClause);
        }
        List<PostgresExpression> orderBy = new PostgresExpressionGenerator((PostgresGlobalState)this.globalState).setColumns(columns).generateOrderBy();
        selectStatement.setOrderByClauses(orderBy);
        return new SQLQueryAdapter(PostgresVisitor.asString(selectStatement));
    }

    private PostgresSchema.PostgresColumn getFetchValueAliasedColumn(PostgresSchema.PostgresColumn c) {
        PostgresSchema.PostgresColumn aliasedColumn = new PostgresSchema.PostgresColumn(c.getName() + " AS " + ((PostgresSchema.PostgresTable)c.getTable()).getName() + c.getName(), (PostgresSchema.PostgresDataType)((Object)c.getType()));
        aliasedColumn.setTable((PostgresSchema.PostgresTable)c.getTable());
        return aliasedColumn;
    }

    private List<PostgresExpression> generateGroupByClause(List<PostgresSchema.PostgresColumn> columns, PostgresSchema.PostgresRowValue rw) {
        if (Randomly.getBoolean()) {
            return columns.stream().map(c -> PostgresColumnValue.create(c, (PostgresConstant)rw.getValues().get(c))).collect(Collectors.toList());
        }
        return Collections.emptyList();
    }

    private PostgresConstant generateLimit() {
        if (Randomly.getBoolean()) {
            return PostgresConstant.createIntConstant(Integer.MAX_VALUE);
        }
        return null;
    }

    private PostgresExpression generateOffset() {
        if (Randomly.getBoolean()) {
            return PostgresConstant.createIntConstant(0L);
        }
        return null;
    }

    private PostgresExpression generateRectifiedExpression(List<PostgresSchema.PostgresColumn> columns, PostgresSchema.PostgresRowValue rw) {
        PostgresExpression expr = new PostgresExpressionGenerator((PostgresGlobalState)this.globalState).setColumns(columns).setRowValue(rw).generateExpressionWithExpectedResult(PostgresSchema.PostgresDataType.BOOLEAN);
        PostgresExpression result = expr.getExpectedValue().isNull() ? PostgresPostfixOperation.create(expr, PostgresPostfixOperation.PostfixOperator.IS_NULL) : PostgresPostfixOperation.create(expr, expr.getExpectedValue().cast(PostgresSchema.PostgresDataType.BOOLEAN).asBoolean() ? PostgresPostfixOperation.PostfixOperator.IS_TRUE : PostgresPostfixOperation.PostfixOperator.IS_FALSE);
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
        for (PostgresSchema.PostgresColumn c : this.fetchColumns) {
            if (i++ != 0) {
                sb.append(" AND ");
            }
            sb.append("result.");
            sb.append(((PostgresSchema.PostgresTable)c.getTable()).getName());
            sb.append(c.getName());
            if (((PostgresConstant)((PostgresSchema.PostgresRowValue)this.pivotRow).getValues().get(c)).isNull()) {
                sb.append(" IS NULL");
                continue;
            }
            sb.append(" = ");
            sb.append(((PostgresConstant)((PostgresSchema.PostgresRowValue)this.pivotRow).getValues().get(c)).getTextRepresentation());
        }
        String resultingQueryString = sb.toString();
        return new SQLQueryAdapter(resultingQueryString, this.errors);
    }

    @Override
    protected String getExpectedValues(PostgresExpression expr) {
        return PostgresVisitor.asExpectedValues(expr);
    }
}

