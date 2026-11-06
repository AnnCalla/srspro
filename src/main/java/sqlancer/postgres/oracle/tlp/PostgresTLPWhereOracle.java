/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.oracle.tlp;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import sqlancer.ComparatorHelper;
import sqlancer.Randomly;
import sqlancer.SQLGlobalState;
import sqlancer.postgres.PostgresGlobalState;
import sqlancer.postgres.PostgresVisitor;
import sqlancer.postgres.ast.PostgresExpression;
import sqlancer.postgres.oracle.tlp.PostgresTLPBase;

public class PostgresTLPWhereOracle
extends PostgresTLPBase {
    public PostgresTLPWhereOracle(PostgresGlobalState state) {
        super(state);
    }

    @Override
    public void check() throws SQLException {
        super.check();
        this.whereCheck();
    }

    protected void whereCheck() throws SQLException {
        if (Randomly.getBooleanWithRatherLowProbability()) {
            this.select.setOrderByClauses(this.gen.generateOrderBy());
        }
        String originalQueryString = PostgresVisitor.asString(this.select);
        List<String> resultSet = ComparatorHelper.getResultSetFirstColumnAsString(originalQueryString, this.errors, (SQLGlobalState)this.state);
        this.select.setOrderByClauses(Collections.emptyList());
        this.select.setWhereClause((PostgresExpression)this.predicate);
        String firstQueryString = PostgresVisitor.asString(this.select);
        this.select.setWhereClause((PostgresExpression)this.negatedPredicate);
        String secondQueryString = PostgresVisitor.asString(this.select);
        this.select.setWhereClause((PostgresExpression)this.isNullPredicate);
        String thirdQueryString = PostgresVisitor.asString(this.select);
        ArrayList<String> combinedString = new ArrayList<String>();
        List<String> secondResultSet = ComparatorHelper.getCombinedResultSet(firstQueryString, secondQueryString, thirdQueryString, combinedString, Randomly.getBoolean(), (SQLGlobalState)this.state, this.errors);
        ComparatorHelper.assumeResultSetsAreEqual(resultSet, secondResultSet, originalQueryString, combinedString, (SQLGlobalState)this.state);
    }
}

