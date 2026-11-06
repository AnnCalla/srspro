/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.oracle;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import sqlancer.ComparatorHelper;
import sqlancer.Randomly;
import sqlancer.Reproducer;
import sqlancer.SQLGlobalState;
import sqlancer.tidb.TiDBErrors;
import sqlancer.tidb.TiDBProvider;
import sqlancer.tidb.ast.TiDBExpression;
import sqlancer.tidb.oracle.TiDBTLPBase;
import sqlancer.tidb.visitor.TiDBVisitor;

public class TiDBTLPWhereOracle
extends TiDBTLPBase {
    private String generatedQueryString;
    private Reproducer<TiDBProvider.TiDBGlobalState> reproducer;

    public TiDBTLPWhereOracle(TiDBProvider.TiDBGlobalState state) {
        super(state);
        TiDBErrors.addExpressionErrors(this.errors);
    }

    @Override
    public void check() throws SQLException {
        String originalQueryString;
        this.reproducer = null;
        super.check();
        this.select.setWhereClause(null);
        this.generatedQueryString = originalQueryString = TiDBVisitor.asString(this.select);
        List<String> resultSet = ComparatorHelper.getResultSetFirstColumnAsString(originalQueryString, this.errors, (SQLGlobalState)this.state);
        boolean orderBy = Randomly.getBooleanWithRatherLowProbability();
        if (orderBy) {
            this.select.setOrderByClauses(this.gen.generateOrderBys());
        }
        this.select.setWhereClause((TiDBExpression)this.predicate);
        String firstQueryString = TiDBVisitor.asString(this.select);
        this.select.setWhereClause((TiDBExpression)this.negatedPredicate);
        String secondQueryString = TiDBVisitor.asString(this.select);
        this.select.setWhereClause((TiDBExpression)this.isNullPredicate);
        String thirdQueryString = TiDBVisitor.asString(this.select);
        ArrayList<String> combinedString = new ArrayList<String>();
        List<String> secondResultSet = ComparatorHelper.getCombinedResultSet(firstQueryString, secondQueryString, thirdQueryString, combinedString, !orderBy, (SQLGlobalState)this.state, this.errors);
        ComparatorHelper.assumeResultSetsAreEqual(resultSet, secondResultSet, originalQueryString, combinedString, (SQLGlobalState)this.state);
        this.reproducer = new TiDBTLPWhereReproducer(firstQueryString, secondQueryString, thirdQueryString, originalQueryString, resultSet, orderBy);
    }

    @Override
    public String getLastQueryString() {
        return this.generatedQueryString;
    }

    @Override
    public Reproducer<TiDBProvider.TiDBGlobalState> getLastReproducer() {
        return this.reproducer;
    }

    private class TiDBTLPWhereReproducer
    implements Reproducer<TiDBProvider.TiDBGlobalState> {
        final String firstQueryString;
        final String secondQueryString;
        final String thirdQueryString;
        final String originalQueryString;
        final List<String> resultSet;
        final boolean orderBy;

        TiDBTLPWhereReproducer(String firstQueryString, String secondQueryString, String thirdQueryString, String originalQueryString, List<String> resultSet, boolean orderBy) {
            this.firstQueryString = firstQueryString;
            this.secondQueryString = secondQueryString;
            this.thirdQueryString = thirdQueryString;
            this.originalQueryString = originalQueryString;
            this.resultSet = resultSet;
            this.orderBy = orderBy;
        }

        @Override
        public boolean bugStillTriggers(TiDBProvider.TiDBGlobalState globalState) {
            try {
                ArrayList<String> combinedString1 = new ArrayList<String>();
                List<String> secondResultSet1 = ComparatorHelper.getCombinedResultSet(this.firstQueryString, this.secondQueryString, this.thirdQueryString, combinedString1, !this.orderBy, globalState, TiDBTLPWhereOracle.this.errors);
                ComparatorHelper.assumeResultSetsAreEqual(this.resultSet, secondResultSet1, this.originalQueryString, combinedString1, globalState);
            }
            catch (AssertionError triggeredError) {
                return true;
            }
            catch (SQLException sQLException) {
                // empty catch block
            }
            return false;
        }
    }
}

