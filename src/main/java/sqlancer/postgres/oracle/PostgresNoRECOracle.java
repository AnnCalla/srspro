/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.oracle;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.common.oracle.NoRECBase;
import sqlancer.common.oracle.TestOracle;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.common.query.SQLancerResultSet;
import sqlancer.postgres.PostgresCompoundDataType;
import sqlancer.postgres.PostgresGlobalState;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.PostgresVisitor;
import sqlancer.postgres.ast.PostgresCastOperation;
import sqlancer.postgres.ast.PostgresColumnValue;
import sqlancer.postgres.ast.PostgresExpression;
import sqlancer.postgres.ast.PostgresJoin;
import sqlancer.postgres.ast.PostgresPostfixText;
import sqlancer.postgres.ast.PostgresSelect;
import sqlancer.postgres.gen.PostgresCommon;
import sqlancer.postgres.gen.PostgresExpressionGenerator;
import sqlancer.postgres.oracle.tlp.PostgresTLPBase;

public class PostgresNoRECOracle
extends NoRECBase<PostgresGlobalState>
implements TestOracle<PostgresGlobalState> {
    private final PostgresSchema s;

    public PostgresNoRECOracle(PostgresGlobalState globalState) {
        super(globalState);
        this.s = (PostgresSchema)globalState.getSchema();
        PostgresCommon.addCommonExpressionErrors(this.errors);
        PostgresCommon.addCommonFetchErrors(this.errors);
    }

    @Override
    public void check() throws SQLException {
        PostgresSchema.PostgresTables randomTables = this.s.getRandomTableNonEmptyTables();
        List<PostgresSchema.PostgresColumn> columns = randomTables.getColumns();
        PostgresExpression randomWhereCondition = this.getRandomWhereCondition(columns);
        List<PostgresSchema.PostgresTable> tables = randomTables.getTables();
        List<PostgresJoin> joinStatements = PostgresNoRECOracle.getJoinStatements((PostgresGlobalState)this.state, columns, tables);
        List<PostgresExpression> fromTables = tables.stream().map(t -> new PostgresSelect.PostgresFromTable((PostgresSchema.PostgresTable)t, Randomly.getBoolean())).collect(Collectors.toList());
        int secondCount = this.getUnoptimizedQueryCount(fromTables, randomWhereCondition, joinStatements);
        int firstCount = this.getOptimizedQueryCount(fromTables, columns, randomWhereCondition, joinStatements);
        if (firstCount == -1 || secondCount == -1) {
            throw new IgnoreMeException();
        }
        if (firstCount != secondCount) {
            String queryFormatString = "-- %s;\n-- count: %d";
            String firstQueryStringWithCount = String.format(queryFormatString, this.optimizedQueryString, firstCount);
            String secondQueryStringWithCount = String.format(queryFormatString, this.unoptimizedQueryString, secondCount);
            ((PostgresGlobalState)this.state).getState().getLocalState().log(String.format("%s\n%s", firstQueryStringWithCount, secondQueryStringWithCount));
            String assertionMessage = String.format("the counts mismatch (%d and %d)!\n%s\n%s", firstCount, secondCount, firstQueryStringWithCount, secondQueryStringWithCount);
            throw new AssertionError((Object)assertionMessage);
        }
    }

    public static List<PostgresJoin> getJoinStatements(PostgresGlobalState globalState, List<PostgresSchema.PostgresColumn> columns, List<PostgresSchema.PostgresTable> tables) {
        int i;
        ArrayList<PostgresJoin> joinStatements = new ArrayList<PostgresJoin>();
        PostgresExpressionGenerator gen = new PostgresExpressionGenerator(globalState).setColumns(columns);
        for (i = 1; i < tables.size(); ++i) {
            PostgresExpression joinClause = gen.generateExpression(PostgresSchema.PostgresDataType.BOOLEAN);
            PostgresSchema.PostgresTable table = Randomly.fromList(tables);
            tables.remove(table);
            PostgresJoin.PostgresJoinType options = PostgresJoin.PostgresJoinType.getRandom();
            PostgresJoin j = new PostgresJoin(new PostgresSelect.PostgresFromTable(table, Randomly.getBoolean()), joinClause, options);
            joinStatements.add(j);
        }
        for (i = 0; i < Randomly.smallNumber(); ++i) {
            PostgresSchema.PostgresTables subqueryTables = ((PostgresSchema)globalState.getSchema()).getRandomTableNonEmptyTables();
            PostgresSelect.PostgresSubquery subquery = PostgresTLPBase.createSubquery(globalState, String.format("sub%d", i), subqueryTables);
            PostgresExpression joinClause = gen.generateExpression(PostgresSchema.PostgresDataType.BOOLEAN);
            PostgresJoin.PostgresJoinType options = PostgresJoin.PostgresJoinType.getRandom();
            PostgresJoin j = new PostgresJoin(subquery, joinClause, options);
            joinStatements.add(j);
        }
        return joinStatements;
    }

    private PostgresExpression getRandomWhereCondition(List<PostgresSchema.PostgresColumn> columns) {
        return new PostgresExpressionGenerator((PostgresGlobalState)this.state).setColumns(columns).generateExpression(PostgresSchema.PostgresDataType.BOOLEAN);
    }

    private int getUnoptimizedQueryCount(List<PostgresExpression> fromTables, PostgresExpression randomWhereCondition, List<PostgresJoin> joinStatements) throws SQLException {
        SQLancerResultSet rs;
        PostgresSelect select = new PostgresSelect();
        PostgresCastOperation isTrue = new PostgresCastOperation(randomWhereCondition, PostgresCompoundDataType.create(PostgresSchema.PostgresDataType.INT));
        PostgresPostfixText asText = new PostgresPostfixText(isTrue, " as count", null, PostgresSchema.PostgresDataType.INT);
        select.setFetchColumns(Arrays.asList(asText));
        select.setFromList(fromTables);
        select.setSelectType(PostgresSelect.SelectType.ALL);
        select.setJoinClauses(joinStatements);
        int secondCount = 0;
        this.unoptimizedQueryString = "SELECT SUM(count) FROM (" + PostgresVisitor.asString(select) + ") as res";
        if (this.options.logEachSelect()) {
            this.logger.writeCurrent(this.unoptimizedQueryString);
        }
        this.errors.add("canceling statement due to statement timeout");
        SQLQueryAdapter q = new SQLQueryAdapter(this.unoptimizedQueryString, this.errors);
        try {
            rs = q.executeAndGet((PostgresGlobalState)this.state, new String[0]);
        }
        catch (Exception e) {
            throw new AssertionError(this.unoptimizedQueryString, e);
        }
        if (rs == null) {
            return -1;
        }
        if (rs.next()) {
            secondCount = (int)((long)secondCount + rs.getLong(1));
        }
        rs.close();
        return secondCount;
    }

    private int getOptimizedQueryCount(List<PostgresExpression> randomTables, List<PostgresSchema.PostgresColumn> columns, PostgresExpression randomWhereCondition, List<PostgresJoin> joinStatements) throws SQLException {
        PostgresSelect select = new PostgresSelect();
        PostgresColumnValue allColumns = new PostgresColumnValue(Randomly.fromList(columns), null);
        select.setFetchColumns(Arrays.asList(allColumns));
        select.setFromList(randomTables);
        select.setWhereClause(randomWhereCondition);
        if (Randomly.getBooleanWithSmallProbability()) {
            select.setOrderByClauses(new PostgresExpressionGenerator((PostgresGlobalState)this.state).setColumns(columns).generateOrderBy());
        }
        select.setSelectType(PostgresSelect.SelectType.ALL);
        select.setJoinClauses(joinStatements);
        int firstCount = 0;
        try (Statement stat = this.con.createStatement();){
            this.optimizedQueryString = PostgresVisitor.asString(select);
            if (this.options.logEachSelect()) {
                this.logger.writeCurrent(this.optimizedQueryString);
            }
            try (ResultSet rs = stat.executeQuery(this.optimizedQueryString);){
                while (rs.next()) {
                    ++firstCount;
                }
            }
        }
        catch (SQLException e) {
            throw new IgnoreMeException();
        }
        return firstCount;
    }
}

