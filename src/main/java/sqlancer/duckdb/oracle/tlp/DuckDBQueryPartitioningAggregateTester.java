/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.duckdb.oracle.tlp;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import sqlancer.ComparatorHelper;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.common.ast.newast.NewAliasNode;
import sqlancer.common.ast.newast.NewBinaryOperatorNode;
import sqlancer.common.ast.newast.NewFunctionNode;
import sqlancer.common.ast.newast.NewUnaryPostfixOperatorNode;
import sqlancer.common.ast.newast.NewUnaryPrefixOperatorNode;
import sqlancer.common.ast.newast.Node;
import sqlancer.common.oracle.TestOracle;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.common.query.SQLancerResultSet;
import sqlancer.duckdb.DuckDBErrors;
import sqlancer.duckdb.DuckDBProvider;
import sqlancer.duckdb.DuckDBSchema;
import sqlancer.duckdb.DuckDBToStringVisitor;
import sqlancer.duckdb.ast.DuckDBExpression;
import sqlancer.duckdb.ast.DuckDBSelect;
import sqlancer.duckdb.gen.DuckDBExpressionGenerator;
import sqlancer.duckdb.oracle.tlp.DuckDBQueryPartitioningBase;

public class DuckDBQueryPartitioningAggregateTester
extends DuckDBQueryPartitioningBase
implements TestOracle<DuckDBProvider.DuckDBGlobalState> {
    private String firstResult;
    private String secondResult;
    private String originalQuery;
    private String metamorphicQuery;

    public DuckDBQueryPartitioningAggregateTester(DuckDBProvider.DuckDBGlobalState state) {
        super(state);
        DuckDBErrors.addGroupByErrors(this.errors);
    }

    @Override
    public void check() throws SQLException {
        super.check();
        DuckDBExpressionGenerator.DuckDBAggregateFunction aggregateFunction = Randomly.fromOptions(DuckDBExpressionGenerator.DuckDBAggregateFunction.MAX, DuckDBExpressionGenerator.DuckDBAggregateFunction.MIN, DuckDBExpressionGenerator.DuckDBAggregateFunction.SUM, DuckDBExpressionGenerator.DuckDBAggregateFunction.COUNT, DuckDBExpressionGenerator.DuckDBAggregateFunction.AVG);
        NewFunctionNode<DuckDBExpression, DuckDBExpressionGenerator.DuckDBAggregateFunction> aggregate = this.gen.generateArgsForAggregate(aggregateFunction);
        ArrayList<Node<DuckDBExpression>> fetchColumns = new ArrayList<Node<DuckDBExpression>>();
        fetchColumns.add(aggregate);
        while (Randomly.getBooleanWithRatherLowProbability()) {
            fetchColumns.add(this.gen.generateAggregate());
        }
        this.select.setFetchColumns(Arrays.asList(aggregate));
        if (Randomly.getBooleanWithRatherLowProbability()) {
            this.select.setOrderByClauses(this.gen.generateOrderBys());
        }
        this.originalQuery = DuckDBToStringVisitor.asString(this.select);
        this.firstResult = this.getAggregateResult(this.originalQuery);
        this.metamorphicQuery = this.createMetamorphicUnionQuery(this.select, aggregate, this.select.getFromList());
        this.secondResult = this.getAggregateResult(this.metamorphicQuery);
        ((DuckDBProvider.DuckDBGlobalState)this.state).getState().getLocalState().log("--" + this.originalQuery + ";\n--" + this.metamorphicQuery + "\n-- " + this.firstResult + "\n-- " + this.secondResult);
        if (this.firstResult == null && this.secondResult != null || this.firstResult != null && !this.firstResult.contentEquals(this.secondResult) && !ComparatorHelper.isEqualDouble(this.firstResult, this.secondResult)) {
            if (this.secondResult.contains("Inf")) {
                throw new IgnoreMeException();
            }
            throw new AssertionError();
        }
    }

    private String createMetamorphicUnionQuery(DuckDBSelect select, NewFunctionNode<DuckDBExpression, DuckDBExpressionGenerator.DuckDBAggregateFunction> aggregate, List<Node<DuckDBExpression>> from) {
        Node whereClause = (Node)this.gen.generateExpression();
        NewUnaryPrefixOperatorNode<DuckDBExpression> negatedClause = new NewUnaryPrefixOperatorNode<DuckDBExpression>(whereClause, DuckDBExpressionGenerator.DuckDBUnaryPrefixOperator.NOT);
        NewUnaryPostfixOperatorNode<DuckDBExpression> notNullClause = new NewUnaryPostfixOperatorNode<DuckDBExpression>(whereClause, DuckDBExpressionGenerator.DuckDBUnaryPostfixOperator.IS_NULL);
        List<Node<DuckDBExpression>> mappedAggregate = this.mapped(aggregate);
        DuckDBSelect leftSelect = this.getSelect(mappedAggregate, from, whereClause, select.getJoinList());
        DuckDBSelect middleSelect = this.getSelect(mappedAggregate, from, negatedClause, select.getJoinList());
        DuckDBSelect rightSelect = this.getSelect(mappedAggregate, from, notNullClause, select.getJoinList());
        String metamorphicQuery = "SELECT " + this.getOuterAggregateFunction(aggregate) + " FROM (";
        metamorphicQuery = metamorphicQuery + DuckDBToStringVisitor.asString(leftSelect) + " UNION ALL " + DuckDBToStringVisitor.asString(middleSelect) + " UNION ALL " + DuckDBToStringVisitor.asString(rightSelect);
        metamorphicQuery = metamorphicQuery + ") as asdf";
        return metamorphicQuery;
    }

    private String getAggregateResult(String queryString) throws SQLException {
        SQLQueryAdapter q = new SQLQueryAdapter(queryString, this.errors);
        SQLancerResultSet result = q.executeAndGet((DuckDBProvider.DuckDBGlobalState)this.state, new String[0]);
        try {
            if (result == null) {
                throw new IgnoreMeException();
            }
            String resultString = !result.next() ? null : result.getString(1);
            String string = resultString;
            if (result != null) {
                result.close();
            }
            return string;
        }
        catch (Throwable throwable) {
            try {
                if (result != null) {
                    try {
                        result.close();
                    }
                    catch (Throwable throwable2) {
                        throwable.addSuppressed(throwable2);
                    }
                }
                throw throwable;
            }
            catch (SQLException e) {
                if (!e.getMessage().contains("Not implemented type")) {
                    throw new AssertionError(queryString, e);
                }
                throw new IgnoreMeException();
            }
        }
    }

    private List<Node<DuckDBExpression>> mapped(NewFunctionNode<DuckDBExpression, DuckDBExpressionGenerator.DuckDBAggregateFunction> aggregate) {
        switch (aggregate.getFunc()) {
            case COUNT: 
            case MAX: 
            case MIN: 
            case SUM: {
                return this.aliasArgs(Arrays.asList(aggregate));
            }
            case AVG: {
                NewFunctionNode sum = new NewFunctionNode(aggregate.getArgs(), DuckDBExpressionGenerator.DuckDBAggregateFunction.SUM);
                DuckDBExpressionGenerator.DuckDBCastOperation count = new DuckDBExpressionGenerator.DuckDBCastOperation(new NewFunctionNode(aggregate.getArgs(), DuckDBExpressionGenerator.DuckDBAggregateFunction.COUNT), new DuckDBSchema.DuckDBCompositeDataType(DuckDBSchema.DuckDBDataType.FLOAT, 8));
                return this.aliasArgs(Arrays.asList(sum, count));
            }
            case STDDEV_POP: {
                NewFunctionNode sumSquared = new NewFunctionNode(Arrays.asList(new NewBinaryOperatorNode<DuckDBExpression>(aggregate.getArgs().get(0), aggregate.getArgs().get(0), DuckDBExpressionGenerator.DuckDBBinaryArithmeticOperator.MULT)), DuckDBExpressionGenerator.DuckDBAggregateFunction.SUM);
                DuckDBExpressionGenerator.DuckDBCastOperation count = new DuckDBExpressionGenerator.DuckDBCastOperation(new NewFunctionNode(aggregate.getArgs(), DuckDBExpressionGenerator.DuckDBAggregateFunction.COUNT), new DuckDBSchema.DuckDBCompositeDataType(DuckDBSchema.DuckDBDataType.FLOAT, 8));
                NewFunctionNode avg = new NewFunctionNode(aggregate.getArgs(), DuckDBExpressionGenerator.DuckDBAggregateFunction.AVG);
                return this.aliasArgs(Arrays.asList(sumSquared, count, avg));
            }
        }
        throw new AssertionError((Object)aggregate.getFunc());
    }

    private List<Node<DuckDBExpression>> aliasArgs(List<Node<DuckDBExpression>> originalAggregateArgs) {
        ArrayList<Node<DuckDBExpression>> args = new ArrayList<Node<DuckDBExpression>>();
        int i = 0;
        for (Node<DuckDBExpression> expr : originalAggregateArgs) {
            args.add(new NewAliasNode<DuckDBExpression>(expr, "agg" + i++));
        }
        return args;
    }

    private String getOuterAggregateFunction(NewFunctionNode<DuckDBExpression, DuckDBExpressionGenerator.DuckDBAggregateFunction> aggregate) {
        switch (aggregate.getFunc()) {
            case STDDEV_POP: {
                return "sqrt(SUM(agg0)/SUM(agg1)-SUM(agg2)*SUM(agg2))";
            }
            case AVG: {
                return "SUM(agg0::FLOAT)/SUM(agg1)::FLOAT";
            }
            case COUNT: {
                return DuckDBExpressionGenerator.DuckDBAggregateFunction.SUM.toString() + "(agg0)";
            }
        }
        return aggregate.getFunc().toString() + "(agg0)";
    }

    private DuckDBSelect getSelect(List<Node<DuckDBExpression>> aggregates, List<Node<DuckDBExpression>> from, Node<DuckDBExpression> whereClause, List<Node<DuckDBExpression>> joinList) {
        DuckDBSelect leftSelect = new DuckDBSelect();
        leftSelect.setFetchColumns(aggregates);
        leftSelect.setFromList(from);
        leftSelect.setWhereClause(whereClause);
        leftSelect.setJoinList(joinList);
        if (Randomly.getBooleanWithSmallProbability()) {
            leftSelect.setGroupByExpressions(this.gen.generateExpressions(Randomly.smallNumber() + 1));
        }
        return leftSelect;
    }
}

