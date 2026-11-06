/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.oracle.tlp;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.postgresql.util.PSQLException;
import sqlancer.ComparatorHelper;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.cockroachdb.CockroachDBCommon;
import sqlancer.cockroachdb.CockroachDBErrors;
import sqlancer.cockroachdb.CockroachDBProvider;
import sqlancer.cockroachdb.CockroachDBSchema;
import sqlancer.cockroachdb.CockroachDBVisitor;
import sqlancer.cockroachdb.ast.CockroachDBAggregate;
import sqlancer.cockroachdb.ast.CockroachDBAlias;
import sqlancer.cockroachdb.ast.CockroachDBCast;
import sqlancer.cockroachdb.ast.CockroachDBExpression;
import sqlancer.cockroachdb.ast.CockroachDBNotOperation;
import sqlancer.cockroachdb.ast.CockroachDBSelect;
import sqlancer.cockroachdb.ast.CockroachDBTableReference;
import sqlancer.cockroachdb.ast.CockroachDBUnaryPostfixOperation;
import sqlancer.cockroachdb.gen.CockroachDBExpressionGenerator;
import sqlancer.cockroachdb.oracle.CockroachDBNoRECOracle;
import sqlancer.common.oracle.TestOracle;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.common.query.SQLancerResultSet;

public class CockroachDBTLPAggregateOracle
implements TestOracle<CockroachDBProvider.CockroachDBGlobalState> {
    private final CockroachDBProvider.CockroachDBGlobalState state;
    private final ExpectedErrors errors = new ExpectedErrors();
    private CockroachDBExpressionGenerator gen;
    private String firstResult;
    private String secondResult;
    private String originalQuery;
    private String metamorphicQuery;

    public CockroachDBTLPAggregateOracle(CockroachDBProvider.CockroachDBGlobalState state) {
        this.state = state;
        CockroachDBErrors.addExpressionErrors(this.errors);
        this.errors.add("interface conversion: coldata.column");
        this.errors.add("float out of range");
    }

    @Override
    public void check() throws SQLException {
        CockroachDBSchema s = (CockroachDBSchema)this.state.getSchema();
        CockroachDBSchema.CockroachDBTables targetTables = s.getRandomTableNonEmptyTables();
        this.gen = (CockroachDBExpressionGenerator)new CockroachDBExpressionGenerator(this.state).setColumns(targetTables.getColumns());
        CockroachDBSelect select = new CockroachDBSelect();
        CockroachDBAggregate.CockroachDBAggregateFunction windowFunction = Randomly.fromOptions(CockroachDBAggregate.CockroachDBAggregateFunction.getRandomMetamorphicOracle());
        CockroachDBAggregate aggregate = this.gen.generateArgsForAggregate(windowFunction.getRandomReturnType().get(), windowFunction);
        ArrayList<CockroachDBExpression> fetchColumns = new ArrayList<CockroachDBExpression>();
        fetchColumns.add(aggregate);
        while (Randomly.getBooleanWithRatherLowProbability()) {
            fetchColumns.add(this.gen.generateAggregate());
        }
        select.setFetchColumns(Arrays.asList(aggregate));
        List<CockroachDBTableReference> tableList = targetTables.getTables().stream().map(t -> new CockroachDBTableReference((CockroachDBSchema.CockroachDBTable)t)).collect(Collectors.toList());
        List<CockroachDBExpression> from = CockroachDBCommon.getTableReferences(tableList);
        if (Randomly.getBooleanWithRatherLowProbability()) {
            select.setJoinList(CockroachDBNoRECOracle.getJoins(from, this.state));
        }
        select.setFromList(from);
        if (Randomly.getBooleanWithRatherLowProbability()) {
            select.setOrderByClauses(this.gen.getOrderingTerms());
        }
        this.originalQuery = CockroachDBVisitor.asString(select);
        this.firstResult = this.getAggregateResult(this.originalQuery);
        this.metamorphicQuery = this.createMetamorphicUnionQuery(select, aggregate, from);
        this.secondResult = this.getAggregateResult(this.metamorphicQuery);
        this.state.getState().getLocalState().log("--" + this.originalQuery + ";\n--" + this.metamorphicQuery + "\n-- " + this.firstResult + "\n-- " + this.secondResult);
        if (this.firstResult == null && this.secondResult != null || this.firstResult != null && this.secondResult == null || this.firstResult != null && this.secondResult != null && !this.firstResult.contentEquals(this.secondResult) && !ComparatorHelper.isEqualDouble(this.firstResult, this.secondResult)) {
            if (this.secondResult.contains("Inf")) {
                throw new IgnoreMeException();
            }
            throw new AssertionError();
        }
    }

    private String createMetamorphicUnionQuery(CockroachDBSelect select, CockroachDBAggregate aggregate, List<CockroachDBExpression> from) {
        CockroachDBExpression whereClause = this.gen.generateExpression(CockroachDBSchema.CockroachDBDataType.BOOL.get());
        CockroachDBNotOperation negatedClause = new CockroachDBNotOperation(whereClause);
        CockroachDBUnaryPostfixOperation notNullClause = new CockroachDBUnaryPostfixOperation(whereClause, CockroachDBUnaryPostfixOperation.CockroachDBUnaryPostfixOperator.IS_NULL);
        List<CockroachDBExpression> mappedAggregate = this.mapped(aggregate);
        CockroachDBSelect leftSelect = this.getSelect(mappedAggregate, from, whereClause, select.getJoinList());
        CockroachDBSelect middleSelect = this.getSelect(mappedAggregate, from, negatedClause, select.getJoinList());
        CockroachDBSelect rightSelect = this.getSelect(mappedAggregate, from, notNullClause, select.getJoinList());
        String metamorphicQuery = "SELECT " + this.getOuterAggregateFunction(aggregate) + " FROM (";
        metamorphicQuery = metamorphicQuery + CockroachDBVisitor.asString(leftSelect) + " UNION ALL " + CockroachDBVisitor.asString(middleSelect) + " UNION ALL " + CockroachDBVisitor.asString(rightSelect);
        metamorphicQuery = metamorphicQuery + ")";
        return metamorphicQuery;
    }

    private String getAggregateResult(String queryString) throws SQLException {
        String resultString;
        SQLQueryAdapter q = new SQLQueryAdapter(queryString, this.errors);
        try (SQLancerResultSet result = q.executeAndGet(this.state, new String[0]);){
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

    private List<CockroachDBExpression> mapped(CockroachDBAggregate aggregate) {
        switch (aggregate.getFunc()) {
            case SUM: 
            case COUNT: 
            case COUNT_ROWS: 
            case BIT_AND: 
            case BIT_OR: 
            case XOR_AGG: 
            case SUM_INT: 
            case BOOL_AND: 
            case BOOL_OR: 
            case MAX: 
            case MIN: {
                return this.aliasArgs(Arrays.asList(aggregate));
            }
            case AVG: {
                CockroachDBAggregate sum = new CockroachDBAggregate(CockroachDBAggregate.CockroachDBAggregateFunction.SUM, aggregate.getExpr());
                CockroachDBCast count = new CockroachDBCast(new CockroachDBAggregate(CockroachDBAggregate.CockroachDBAggregateFunction.COUNT, aggregate.getExpr()), CockroachDBSchema.CockroachDBDataType.DECIMAL.get());
                return this.aliasArgs(Arrays.asList(sum, count));
            }
        }
        throw new AssertionError((Object)aggregate.getFunc());
    }

    private List<CockroachDBExpression> aliasArgs(List<CockroachDBExpression> originalAggregateArgs) {
        ArrayList<CockroachDBExpression> args = new ArrayList<CockroachDBExpression>();
        int i = 0;
        for (CockroachDBExpression expr : originalAggregateArgs) {
            args.add(new CockroachDBAlias(expr, "agg" + i++));
        }
        return args;
    }

    private String getOuterAggregateFunction(CockroachDBAggregate aggregate) {
        switch (aggregate.getFunc()) {
            case AVG: {
                return "SUM(agg0::DECIMAL)/SUM(agg1)::DECIMAL";
            }
            case COUNT: 
            case COUNT_ROWS: {
                return CockroachDBAggregate.CockroachDBAggregateFunction.SUM.toString() + "(agg0)";
            }
        }
        return aggregate.getFunc().toString() + "(agg0)";
    }

    private CockroachDBSelect getSelect(List<CockroachDBExpression> aggregates, List<CockroachDBExpression> from, CockroachDBExpression whereClause, List<CockroachDBExpression> joinList) {
        CockroachDBSelect leftSelect = new CockroachDBSelect();
        leftSelect.setFetchColumns(aggregates);
        leftSelect.setFromList(from);
        leftSelect.setWhereClause(whereClause);
        leftSelect.setJoinList(joinList);
        if (Randomly.getBooleanWithSmallProbability()) {
            leftSelect.setGroupByExpressions(this.gen.generateExpressions(Randomly.smallNumber() + 1));
        }
        return leftSelect;
    }

    @Override
    public String getLastQueryString() {
        return this.originalQuery;
    }
}

