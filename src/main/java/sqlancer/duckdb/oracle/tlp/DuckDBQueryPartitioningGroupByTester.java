/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.duckdb.oracle.tlp;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.ComparatorHelper;
import sqlancer.Randomly;
import sqlancer.SQLGlobalState;
import sqlancer.common.ast.newast.ColumnReferenceNode;
import sqlancer.common.ast.newast.Node;
import sqlancer.duckdb.DuckDBErrors;
import sqlancer.duckdb.DuckDBProvider;
import sqlancer.duckdb.DuckDBSchema;
import sqlancer.duckdb.DuckDBToStringVisitor;
import sqlancer.duckdb.ast.DuckDBExpression;
import sqlancer.duckdb.oracle.tlp.DuckDBQueryPartitioningBase;

public class DuckDBQueryPartitioningGroupByTester
extends DuckDBQueryPartitioningBase {
    public DuckDBQueryPartitioningGroupByTester(DuckDBProvider.DuckDBGlobalState state) {
        super(state);
        DuckDBErrors.addGroupByErrors(this.errors);
    }

    @Override
    public void check() throws SQLException {
        super.check();
        this.select.setGroupByExpressions(this.select.getFetchColumns());
        this.select.setWhereClause(null);
        String originalQueryString = DuckDBToStringVisitor.asString(this.select);
        List<String> resultSet = ComparatorHelper.getResultSetFirstColumnAsString(originalQueryString, this.errors, (SQLGlobalState)this.state);
        this.select.setWhereClause((Node)this.predicate);
        String firstQueryString = DuckDBToStringVisitor.asString(this.select);
        this.select.setWhereClause((Node)this.negatedPredicate);
        String secondQueryString = DuckDBToStringVisitor.asString(this.select);
        this.select.setWhereClause((Node)this.isNullPredicate);
        String thirdQueryString = DuckDBToStringVisitor.asString(this.select);
        ArrayList<String> combinedString = new ArrayList<String>();
        List<String> secondResultSet = ComparatorHelper.getCombinedResultSetNoDuplicates(firstQueryString, secondQueryString, thirdQueryString, combinedString, true, (SQLGlobalState)this.state, this.errors);
        ComparatorHelper.assumeResultSetsAreEqual(resultSet, secondResultSet, originalQueryString, combinedString, (SQLGlobalState)this.state, ComparatorHelper::canonicalizeResultValue);
    }

    @Override
    List<Node<DuckDBExpression>> generateFetchColumns() {
        return Randomly.nonEmptySubset(this.targetTables.getColumns()).stream().map(c -> new ColumnReferenceNode<DuckDBExpression, DuckDBSchema.DuckDBColumn>(c)).collect(Collectors.toList());
    }
}

