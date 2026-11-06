/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.oracle;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import sqlancer.ComparatorHelper;
import sqlancer.Randomly;
import sqlancer.SQLGlobalState;
import sqlancer.common.oracle.TestOracle;
import sqlancer.tidb.TiDBErrors;
import sqlancer.tidb.TiDBProvider;
import sqlancer.tidb.ast.TiDBExpression;
import sqlancer.tidb.oracle.TiDBTLPBase;
import sqlancer.tidb.visitor.TiDBVisitor;

public class TiDBTLPHavingOracle
extends TiDBTLPBase
implements TestOracle<TiDBProvider.TiDBGlobalState> {
    private String generatedQueryString;

    public TiDBTLPHavingOracle(TiDBProvider.TiDBGlobalState state) {
        super(state);
        TiDBErrors.addExpressionHavingErrors(this.errors);
    }

    @Override
    public void check() throws SQLException {
        String originalQueryString;
        boolean orderBy;
        super.check();
        if (Randomly.getBoolean()) {
            this.select.setWhereClause((TiDBExpression)this.gen.generateExpression());
        }
        if (orderBy = Randomly.getBoolean()) {
            this.select.setOrderByClauses(this.gen.generateOrderBys());
        }
        this.select.setGroupByExpressions(this.gen.generateExpressions(Randomly.smallNumber() + 1));
        this.select.setHavingClause(null);
        this.generatedQueryString = originalQueryString = TiDBVisitor.asString(this.select);
        List<String> resultSet = ComparatorHelper.getResultSetFirstColumnAsString(originalQueryString, this.errors, (SQLGlobalState)this.state);
        this.select.setHavingClause((TiDBExpression)this.predicate);
        String firstQueryString = TiDBVisitor.asString(this.select);
        this.select.setHavingClause((TiDBExpression)this.negatedPredicate);
        String secondQueryString = TiDBVisitor.asString(this.select);
        this.select.setHavingClause((TiDBExpression)this.isNullPredicate);
        String thirdQueryString = TiDBVisitor.asString(this.select);
        ArrayList<String> combinedString = new ArrayList<String>();
        List<String> secondResultSet = ComparatorHelper.getCombinedResultSet(firstQueryString, secondQueryString, thirdQueryString, combinedString, !orderBy, (SQLGlobalState)this.state, this.errors);
        ComparatorHelper.assumeResultSetsAreEqual(resultSet, secondResultSet, originalQueryString, combinedString, (SQLGlobalState)this.state);
    }

    @Override
    protected TiDBExpression generatePredicate() {
        return (TiDBExpression)this.gen.generateHavingClause();
    }

    @Override
    public String getLastQueryString() {
        return this.generatedQueryString;
    }
}

