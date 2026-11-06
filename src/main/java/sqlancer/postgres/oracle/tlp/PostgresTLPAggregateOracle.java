/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.oracle.tlp;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.postgresql.util.PSQLException;
import sqlancer.ComparatorHelper;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.common.oracle.TestOracle;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.common.query.SQLancerResultSet;
import sqlancer.postgres.PostgresGlobalState;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.PostgresVisitor;
import sqlancer.postgres.ast.PostgresAggregate;
import sqlancer.postgres.ast.PostgresAlias;
import sqlancer.postgres.ast.PostgresExpression;
import sqlancer.postgres.ast.PostgresJoin;
import sqlancer.postgres.ast.PostgresPostfixOperation;
import sqlancer.postgres.ast.PostgresPrefixOperation;
import sqlancer.postgres.ast.PostgresSelect;
import sqlancer.postgres.gen.PostgresCommon;
import sqlancer.postgres.oracle.tlp.PostgresTLPBase;

public class PostgresTLPAggregateOracle
extends PostgresTLPBase
implements TestOracle<PostgresGlobalState> {
    private String firstResult;
    private String secondResult;
    private String originalQuery;
    private String metamorphicQuery;

    public PostgresTLPAggregateOracle(PostgresGlobalState state) {
        super(state);
        PostgresCommon.addGroupingErrors(this.errors);
    }

    @Override
    public void check() throws SQLException {
        super.check();
        this.aggregateCheck();
    }

    protected void aggregateCheck() throws SQLException {
        PostgresAggregate.PostgresAggregateFunction aggregateFunction = Randomly.fromOptions(PostgresAggregate.PostgresAggregateFunction.MAX, PostgresAggregate.PostgresAggregateFunction.MIN, PostgresAggregate.PostgresAggregateFunction.SUM, PostgresAggregate.PostgresAggregateFunction.BIT_AND, PostgresAggregate.PostgresAggregateFunction.BIT_OR, PostgresAggregate.PostgresAggregateFunction.BOOL_AND, PostgresAggregate.PostgresAggregateFunction.BOOL_OR, PostgresAggregate.PostgresAggregateFunction.COUNT);
        PostgresAggregate aggregate = this.gen.generateArgsForAggregate(aggregateFunction.getRandomReturnType(), aggregateFunction);
        ArrayList<PostgresExpression> fetchColumns = new ArrayList<PostgresExpression>();
        fetchColumns.add(aggregate);
        while (Randomly.getBooleanWithRatherLowProbability()) {
            fetchColumns.add(this.gen.generateAggregate());
        }
        this.select.setFetchColumns(Arrays.asList(aggregate));
        if (Randomly.getBooleanWithRatherLowProbability()) {
            this.select.setOrderByClauses(this.gen.generateOrderBy());
        }
        this.originalQuery = PostgresVisitor.asString(this.select);
        this.firstResult = this.getAggregateResult(this.originalQuery);
        this.metamorphicQuery = this.createMetamorphicUnionQuery(this.select, aggregate, this.select.getFromList());
        this.secondResult = this.getAggregateResult(this.metamorphicQuery);
        String queryFormatString = "-- %s;\n-- result: %s";
        String firstQueryString = String.format(queryFormatString, this.originalQuery, this.firstResult);
        String secondQueryString = String.format(queryFormatString, this.metamorphicQuery, this.secondResult);
        ((PostgresGlobalState)this.state).getState().getLocalState().log(String.format("%s\n%s", firstQueryString, secondQueryString));
        if (this.firstResult == null && this.secondResult != null || this.firstResult != null && this.secondResult == null || this.firstResult != null && !this.firstResult.contentEquals(this.secondResult) && !ComparatorHelper.isEqualDouble(this.firstResult, this.secondResult)) {
            if (this.secondResult != null && this.secondResult.contains("Inf")) {
                throw new IgnoreMeException();
            }
            String assertionMessage = String.format("the results mismatch!\n%s\n%s", firstQueryString, secondQueryString);
            throw new AssertionError((Object)assertionMessage);
        }
    }

    private String createMetamorphicUnionQuery(PostgresSelect select, PostgresAggregate aggregate, List<PostgresExpression> from) {
        PostgresExpression whereClause = this.gen.generateExpression(PostgresSchema.PostgresDataType.BOOLEAN);
        PostgresPrefixOperation negatedClause = new PostgresPrefixOperation(whereClause, PostgresPrefixOperation.PrefixOperator.NOT);
        PostgresPostfixOperation notNullClause = new PostgresPostfixOperation(whereClause, PostgresPostfixOperation.PostfixOperator.IS_NULL);
        List<PostgresExpression> mappedAggregate = this.mapped(aggregate);
        PostgresSelect leftSelect = this.getSelect(mappedAggregate, from, whereClause, select.getJoinClauses());
        PostgresSelect middleSelect = this.getSelect(mappedAggregate, from, negatedClause, select.getJoinClauses());
        PostgresSelect rightSelect = this.getSelect(mappedAggregate, from, notNullClause, select.getJoinClauses());
        String metamorphicQuery = "SELECT " + this.getOuterAggregateFunction(aggregate) + " FROM (";
        metamorphicQuery = metamorphicQuery + PostgresVisitor.asString(leftSelect) + " UNION ALL " + PostgresVisitor.asString(middleSelect) + " UNION ALL " + PostgresVisitor.asString(rightSelect);
        metamorphicQuery = metamorphicQuery + ") as asdf";
        return metamorphicQuery;
    }

    private String getAggregateResult(String queryString) throws SQLException {
        String resultString;
        if (((PostgresGlobalState)this.state).getOptions().logEachSelect()) {
            ((PostgresGlobalState)this.state).getLogger().writeCurrent(queryString);
            try {
                ((PostgresGlobalState)this.state).getLogger().getCurrentFileWriter().flush();
            }
            catch (IOException e) {
                e.printStackTrace();
            }
        }
        SQLQueryAdapter q = new SQLQueryAdapter(queryString, this.errors);
        try (SQLancerResultSet result = q.executeAndGet((PostgresGlobalState)this.state, new String[0]);){
            if (result == null) {
                throw new IgnoreMeException();
            }
            resultString = !result.next() ? null : result.getString(1);
        }
        catch (PSQLException e) {
            throw new AssertionError(queryString, e);
        }
        return resultString;
    }

    private List<PostgresExpression> mapped(PostgresAggregate aggregate) {
        switch ((PostgresAggregate.PostgresAggregateFunction)((Object)aggregate.getFunction())) {
            case SUM: 
            case COUNT: 
            case BIT_AND: 
            case BIT_OR: 
            case BOOL_AND: 
            case BOOL_OR: 
            case MAX: 
            case MIN: {
                return this.aliasArgs(Arrays.asList(aggregate));
            }
        }
        throw new AssertionError(aggregate.getFunction());
    }

    private List<PostgresExpression> aliasArgs(List<PostgresExpression> originalAggregateArgs) {
        ArrayList<PostgresExpression> args = new ArrayList<PostgresExpression>();
        int i = 0;
        for (PostgresExpression expr : originalAggregateArgs) {
            args.add(new PostgresAlias(expr, "agg" + i++));
        }
        return args;
    }

    private String getOuterAggregateFunction(PostgresAggregate aggregate) {
        switch ((PostgresAggregate.PostgresAggregateFunction)((Object)aggregate.getFunction())) {
            case COUNT: {
                return PostgresAggregate.PostgresAggregateFunction.SUM.toString() + "(agg0)";
            }
        }
        return ((PostgresAggregate.PostgresAggregateFunction)((Object)aggregate.getFunction())).toString() + "(agg0)";
    }

    private PostgresSelect getSelect(List<PostgresExpression> aggregates, List<PostgresExpression> from, PostgresExpression whereClause, List<PostgresJoin> joinList) {
        PostgresSelect leftSelect = new PostgresSelect();
        leftSelect.setFetchColumns(aggregates);
        leftSelect.setFromList(from);
        leftSelect.setWhereClause(whereClause);
        leftSelect.setJoinClauses(joinList);
        if (Randomly.getBooleanWithSmallProbability()) {
            leftSelect.setGroupByExpressions(this.gen.generateExpressions(Randomly.smallNumber() + 1));
        }
        return leftSelect;
    }
}

