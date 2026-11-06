/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.duckdb.oracle.tlp;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import sqlancer.ComparatorHelper;
import sqlancer.Randomly;
import sqlancer.SQLGlobalState;
import sqlancer.common.ast.newast.Node;
import sqlancer.common.oracle.TestOracle;
import sqlancer.duckdb.DuckDBErrors;
import sqlancer.duckdb.DuckDBProvider;
import sqlancer.duckdb.DuckDBToStringVisitor;
import sqlancer.duckdb.ast.DuckDBExpression;
import sqlancer.duckdb.oracle.tlp.DuckDBQueryPartitioningBase;

public class DuckDBQueryPartitioningHavingTester
extends DuckDBQueryPartitioningBase
implements TestOracle<DuckDBProvider.DuckDBGlobalState> {
    public DuckDBQueryPartitioningHavingTester(DuckDBProvider.DuckDBGlobalState state) {
        super(state);
        DuckDBErrors.addGroupByErrors(this.errors);
    }

    @Override
    public void check() throws SQLException {
        boolean orderBy;
        super.check();
        if (Randomly.getBoolean()) {
            this.select.setWhereClause((Node)this.gen.generateExpression());
        }
        if (orderBy = Randomly.getBoolean()) {
            this.select.setOrderByClauses(this.gen.generateOrderBys());
        }
        this.select.setGroupByExpressions(this.gen.generateExpressions(Randomly.smallNumber() + 1));
        this.select.setHavingClause(null);
        String originalQueryString = DuckDBToStringVisitor.asString(this.select);
        List<String> resultSet = ComparatorHelper.getResultSetFirstColumnAsString(originalQueryString, this.errors, (SQLGlobalState)this.state);
        this.select.setHavingClause((Node)this.predicate);
        String firstQueryString = DuckDBToStringVisitor.asString(this.select);
        this.select.setHavingClause((Node)this.negatedPredicate);
        String secondQueryString = DuckDBToStringVisitor.asString(this.select);
        this.select.setHavingClause((Node)this.isNullPredicate);
        String thirdQueryString = DuckDBToStringVisitor.asString(this.select);
        ArrayList<String> combinedString = new ArrayList<String>();
        List<String> secondResultSet = ComparatorHelper.getCombinedResultSet(firstQueryString, secondQueryString, thirdQueryString, combinedString, !orderBy, (SQLGlobalState)this.state, this.errors);
        ComparatorHelper.assumeResultSetsAreEqual(resultSet, secondResultSet, originalQueryString, combinedString, (SQLGlobalState)this.state, ComparatorHelper::canonicalizeResultValue);
    }

    @Override
    protected Node<DuckDBExpression> generatePredicate() {
        return (Node)this.gen.generateHavingClause();
    }

    @Override
    List<Node<DuckDBExpression>> generateFetchColumns() {
        return Arrays.asList((Node)this.gen.generateHavingClause());
    }
}

