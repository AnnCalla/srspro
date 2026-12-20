/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.oracle;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.ComparatorHelper;
import sqlancer.MergeHelper;
import sqlancer.Randomly;
import sqlancer.cockroachdb.CockroachDBCommon;
import sqlancer.cockroachdb.CockroachDBErrors;
import sqlancer.cockroachdb.CockroachDBProvider;
import sqlancer.cockroachdb.CockroachDBSchema;
import sqlancer.cockroachdb.CockroachDBVisitor;
import sqlancer.cockroachdb.ast.CockroachDBColumnReference;
import sqlancer.cockroachdb.ast.CockroachDBExpression;
import sqlancer.cockroachdb.ast.CockroachDBJoin;
import sqlancer.cockroachdb.ast.CockroachDBSelect;
import sqlancer.cockroachdb.ast.CockroachDBTableReference;
import sqlancer.cockroachdb.gen.CockroachDBExpressionGenerator;
import sqlancer.common.oracle.TestOracle;
import sqlancer.common.query.ExpectedErrors;

public class CockroachDBSRSProOracle
implements TestOracle<CockroachDBProvider.CockroachDBGlobalState> {
    private final CockroachDBProvider.CockroachDBGlobalState state;
    private CockroachDBExpressionGenerator gen;
    private CockroachDBSelect select;
    private final ExpectedErrors errors = new ExpectedErrors();

    public CockroachDBSRSProOracle(CockroachDBProvider.CockroachDBGlobalState globalState) {
        this.state = globalState;
        CockroachDBErrors.addExpressionErrors(this.errors);
    }

    @Override
    public void check() throws SQLException {
        List<List<String>> mergedResults;
        List<List<String>> rightJoinResultSet;
        String rightJoinQueryString;
        List<List<String>> leftJoinResultSet;
        String leftJoinQueryString;
        List<List<String>> fullJoinResultSet;
        String fullJoinQueryString;
        CockroachDBSchema.CockroachDBTables tables = ((CockroachDBSchema)this.state.getSchema()).getRandomTableNonEmptyTables(2);
        List<CockroachDBExpression> tableList = CockroachDBCommon.getTableReferences(tables.getTables().stream().map(t -> new CockroachDBTableReference((CockroachDBSchema.CockroachDBTable)t)).collect(Collectors.toList()));
        this.gen = (CockroachDBExpressionGenerator)new CockroachDBExpressionGenerator(this.state).setColumns(tables.getColumns());
        ArrayList fetchColumns = new ArrayList();
        fetchColumns.addAll(Randomly.nonEmptySubset(tables.getColumns()).stream().map(c -> new CockroachDBColumnReference((CockroachDBSchema.CockroachDBColumn)c)).collect(Collectors.toList()));
        this.select = new CockroachDBSelect();
        this.select.setFetchColumns(fetchColumns);
        if (Randomly.getBoolean()) {
            // empty if block
        }
        int strategy = this.state.getRandomly().getintMintoMax(1, 3);
        switch (strategy) {
            case 1: {
                List<CockroachDBExpression> joinExpressions = CockroachDBJoin.getJoin(tableList, this.state, CockroachDBJoin.JoinType.FULL);
                this.select.setJoinList(joinExpressions);
                CockroachDBSRSProOracle.replaceColumnsWithAsterisk(this.select, tables);
                fullJoinQueryString = CockroachDBVisitor.asString(this.select);
                fullJoinResultSet = ComparatorHelper.getResultSetAllColumnAsString(fullJoinQueryString, this.errors, this.state);
                leftJoinQueryString = fullJoinQueryString.replace("FULL", "LEFT");
                leftJoinResultSet = ComparatorHelper.getResultSetAllColumnAsString(leftJoinQueryString, this.errors, this.state);
                rightJoinQueryString = leftJoinQueryString.replace("LEFT", "RIGHT");
                rightJoinResultSet = ComparatorHelper.getResultSetAllColumnAsString(rightJoinQueryString, this.errors, this.state);
                if (this.select.getGroupByExpressions().isEmpty()) {
                    mergedResults = MergeHelper.mergeLeftRightJoin(leftJoinResultSet, rightJoinResultSet, false);
                    break;
                }
                mergedResults = MergeHelper.mergeLeftRightJoin(leftJoinResultSet, rightJoinResultSet, true);
                break;
            }
            case 2: {
                List<CockroachDBExpression> joinExpressions = CockroachDBJoin.getJoin(tableList, this.state, CockroachDBJoin.JoinType.LEFT);
                this.select.setJoinList(joinExpressions);
                CockroachDBSRSProOracle.replaceColumnsWithAsterisk(this.select, (CockroachDBTableReference)tableList.get(0));
                fullJoinQueryString = CockroachDBVisitor.asString(this.select);
                fullJoinResultSet = ComparatorHelper.getResultSetAllColumnAsString(fullJoinQueryString, this.errors, this.state);
                rightJoinQueryString = fullJoinQueryString.replace("LEFT OUTER", "INNER");
                rightJoinResultSet = ComparatorHelper.getResultSetAllColumnAsString(rightJoinQueryString, this.errors, this.state);
                ((CockroachDBJoin)joinExpressions.get(0)).setJoinType(CockroachDBJoin.JoinType.ANTI);
                this.select.setJoinList(joinExpressions);
                leftJoinQueryString = CockroachDBVisitor.asString(this.select);
                leftJoinResultSet = ComparatorHelper.getResultSetAllColumnAsString(leftJoinQueryString, this.errors, this.state);
                if (this.select.getGroupByExpressions().isEmpty()) {
                    mergedResults = MergeHelper.mergeTwoSet(leftJoinResultSet, rightJoinResultSet);
                    break;
                }
                mergedResults = MergeHelper.mergeTwoSet(leftJoinResultSet, rightJoinResultSet);
                break;
            }
            case 4: {
                this.select.setDistinct(true);
                List<CockroachDBExpression> joinExpressions = CockroachDBJoin.getJoin(tableList, this.state, CockroachDBJoin.JoinType.INNER);
                this.select.setJoinList(joinExpressions);
                CockroachDBSRSProOracle.replaceColumnsWithAsterisk(this.select, (CockroachDBTableReference)tableList.get(0));
                fullJoinQueryString = CockroachDBVisitor.asString(this.select);
                fullJoinResultSet = ComparatorHelper.getResultSetAllColumnAsString(fullJoinQueryString, this.errors, this.state);
                this.select.setDistinct(false);
                ((CockroachDBJoin)joinExpressions.get(0)).setJoinType(CockroachDBJoin.JoinType.SEMI);
                this.select.setJoinList(joinExpressions);
                leftJoinQueryString = CockroachDBVisitor.asString(this.select);
                leftJoinResultSet = ComparatorHelper.getResultSetAllColumnAsString(leftJoinQueryString, this.errors, this.state);
                rightJoinQueryString = "";
                rightJoinResultSet = new ArrayList<List<String>>();
                mergedResults = MergeHelper.mergeTwoSet(leftJoinResultSet, rightJoinResultSet);
                break;
            }
            case 3: {
                this.select.setFromList(tableList.stream().limit(1L).collect(Collectors.toList()));
                CockroachDBSRSProOracle.replaceColumnsWithAsterisk(this.select, (CockroachDBTableReference)tableList.get(0));
                fullJoinQueryString = CockroachDBVisitor.asString(this.select);
                fullJoinResultSet = ComparatorHelper.getResultSetAllColumnAsString(fullJoinQueryString, this.errors, this.state);
                this.select.setFromList(new ArrayList());
                List<CockroachDBExpression> joinExpressions = CockroachDBJoin.getJoin(tableList, this.state, CockroachDBJoin.JoinType.ANTI);
                this.select.setJoinList(joinExpressions);
                leftJoinQueryString = CockroachDBVisitor.asString(this.select);
                leftJoinResultSet = ComparatorHelper.getResultSetAllColumnAsString(leftJoinQueryString, this.errors, this.state);
                ((CockroachDBJoin)joinExpressions.get(0)).setJoinType(CockroachDBJoin.JoinType.SEMI);
                this.select.setJoinList(joinExpressions);
                rightJoinQueryString = CockroachDBVisitor.asString(this.select);
                rightJoinResultSet = ComparatorHelper.getResultSetAllColumnAsString(rightJoinQueryString, this.errors, this.state);
                if (this.select.getGroupByExpressions().isEmpty()) {
                    mergedResults = MergeHelper.mergeTwoSet(leftJoinResultSet, rightJoinResultSet);
                    break;
                }
                mergedResults = MergeHelper.mergeTwoSet(leftJoinResultSet, rightJoinResultSet);
                break;
            }
            default: {
                throw new AssertionError();
            }
        }
        ArrayList<String> combinedString = new ArrayList<String>();
        combinedString.add(rightJoinQueryString);
        combinedString.add(fullJoinQueryString);
        ComparatorHelper.assumeTwoResultSetsAreEqual(mergedResults, leftJoinResultSet, rightJoinResultSet, fullJoinResultSet, leftJoinQueryString, rightJoinQueryString, fullJoinQueryString, this.state);
    }

    private static void replaceColumnsWithAsterisk(CockroachDBSelect select, CockroachDBSchema.CockroachDBTables tables) {
        List newColumn = tables.getColumns().stream().map(c -> new CockroachDBColumnReference((CockroachDBSchema.CockroachDBColumn)c)).collect(Collectors.toList());
        select.setFetchColumns(newColumn);
    }

    private static void replaceColumnsWithAsterisk(CockroachDBSelect select, CockroachDBTableReference table) {
        List newColumns = table.getTable().getColumns().stream().map(c -> new CockroachDBColumnReference((CockroachDBSchema.CockroachDBColumn)c)).collect(Collectors.toList());
        select.setFetchColumns(newColumns);
        select.setGroupByExpressions(newColumns);
    }
}

