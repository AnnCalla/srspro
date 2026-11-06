/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.duckdb.oracle.tlp;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import sqlancer.ComparatorHelper;
import sqlancer.Randomly;
import sqlancer.SQLGlobalState;
import sqlancer.common.ast.newast.Node;
import sqlancer.duckdb.DuckDBErrors;
import sqlancer.duckdb.DuckDBProvider;
import sqlancer.duckdb.DuckDBToStringVisitor;
import sqlancer.duckdb.oracle.tlp.DuckDBQueryPartitioningBase;

public class DuckDBQueryPartitioningWhereTester
extends DuckDBQueryPartitioningBase {
    public DuckDBQueryPartitioningWhereTester(DuckDBProvider.DuckDBGlobalState state) {
        super(state);
        DuckDBErrors.addGroupByErrors(this.errors);
    }

    @Override
    public void check() throws SQLException {
        super.check();
        this.select.setWhereClause(null);
        String originalQueryString = DuckDBToStringVisitor.asString(this.select);
        List<String> resultSet = ComparatorHelper.getResultSetFirstColumnAsString(originalQueryString, this.errors, (SQLGlobalState)this.state);
        boolean orderBy = Randomly.getBooleanWithRatherLowProbability();
        if (orderBy) {
            this.select.setOrderByClauses(this.gen.generateOrderBys());
        }
        this.select.setWhereClause((Node)this.predicate);
        String firstQueryString = DuckDBToStringVisitor.asString(this.select);
        this.select.setWhereClause((Node)this.negatedPredicate);
        String secondQueryString = DuckDBToStringVisitor.asString(this.select);
        this.select.setWhereClause((Node)this.isNullPredicate);
        String thirdQueryString = DuckDBToStringVisitor.asString(this.select);
        ArrayList<String> combinedString = new ArrayList<String>();
        List<String> secondResultSet = ComparatorHelper.getCombinedResultSet(firstQueryString, secondQueryString, thirdQueryString, combinedString, !orderBy, (SQLGlobalState)this.state, this.errors);
        ComparatorHelper.assumeResultSetsAreEqual(resultSet, secondResultSet, originalQueryString, combinedString, (SQLGlobalState)this.state, ComparatorHelper::canonicalizeResultValue);
    }
}

