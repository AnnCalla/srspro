/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.oracle.tlp;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.ComparatorHelper;
import sqlancer.Randomly;
import sqlancer.SQLGlobalState;
import sqlancer.cockroachdb.CockroachDBProvider;
import sqlancer.cockroachdb.CockroachDBSchema;
import sqlancer.cockroachdb.CockroachDBVisitor;
import sqlancer.cockroachdb.ast.CockroachDBColumnReference;
import sqlancer.cockroachdb.ast.CockroachDBExpression;
import sqlancer.cockroachdb.oracle.tlp.CockroachDBTLPBase;

public class CockroachDBTLPGroupByOracle
extends CockroachDBTLPBase {
    private String generatedQueryString;

    public CockroachDBTLPGroupByOracle(CockroachDBProvider.CockroachDBGlobalState state) {
        super(state);
    }

    @Override
    public void check() throws SQLException {
        String originalQueryString;
        super.check();
        this.select.setGroupByExpressions(this.select.getFetchColumns());
        this.select.setWhereClause(null);
        this.generatedQueryString = originalQueryString = CockroachDBVisitor.asString(this.select);
        List<String> resultSet = ComparatorHelper.getResultSetFirstColumnAsString(originalQueryString, this.errors, (SQLGlobalState)this.state);
        this.select.setWhereClause((CockroachDBExpression)this.predicate);
        String firstQueryString = CockroachDBVisitor.asString(this.select);
        this.select.setWhereClause((CockroachDBExpression)this.negatedPredicate);
        String secondQueryString = CockroachDBVisitor.asString(this.select);
        this.select.setWhereClause((CockroachDBExpression)this.isNullPredicate);
        String thirdQueryString = CockroachDBVisitor.asString(this.select);
        ArrayList<String> combinedString = new ArrayList<String>();
        List<String> secondResultSet = ComparatorHelper.getCombinedResultSetNoDuplicates(firstQueryString, secondQueryString, thirdQueryString, combinedString, true, (SQLGlobalState)this.state, this.errors);
        ComparatorHelper.assumeResultSetsAreEqual(resultSet, secondResultSet, originalQueryString, combinedString, (SQLGlobalState)this.state);
    }

    @Override
    List<CockroachDBExpression> generateFetchColumns() {
        return Randomly.nonEmptySubset(this.targetTables.getColumns().stream().map(c -> new CockroachDBColumnReference((CockroachDBSchema.CockroachDBColumn)c)).collect(Collectors.toList()));
    }

    @Override
    public String getLastQueryString() {
        return this.generatedQueryString;
    }
}

