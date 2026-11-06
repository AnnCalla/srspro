/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.oracle.tlp;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import sqlancer.ComparatorHelper;
import sqlancer.Randomly;
import sqlancer.SQLGlobalState;
import sqlancer.postgres.PostgresGlobalState;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.PostgresVisitor;
import sqlancer.postgres.ast.PostgresExpression;
import sqlancer.postgres.gen.PostgresCommon;
import sqlancer.postgres.oracle.tlp.PostgresTLPBase;

public class PostgresTLPHavingOracle
extends PostgresTLPBase {
    public PostgresTLPHavingOracle(PostgresGlobalState state) {
        super(state);
        PostgresCommon.addGroupingErrors(this.errors);
    }

    @Override
    public void check() throws SQLException {
        super.check();
        this.havingCheck();
    }

    protected void havingCheck() throws SQLException {
        if (Randomly.getBoolean()) {
            this.select.setWhereClause(this.gen.generateExpression(PostgresSchema.PostgresDataType.BOOLEAN));
        }
        this.select.setGroupByExpressions(this.gen.generateExpressions(Randomly.smallNumber() + 1));
        this.select.setHavingClause(null);
        String originalQueryString = PostgresVisitor.asString(this.select);
        List<String> resultSet = ComparatorHelper.getResultSetFirstColumnAsString(originalQueryString, this.errors, (SQLGlobalState)this.state);
        boolean orderBy = Randomly.getBoolean();
        if (orderBy) {
            this.select.setOrderByClauses(this.gen.generateOrderBy());
        }
        this.select.setHavingClause((PostgresExpression)this.predicate);
        String firstQueryString = PostgresVisitor.asString(this.select);
        this.select.setHavingClause((PostgresExpression)this.negatedPredicate);
        String secondQueryString = PostgresVisitor.asString(this.select);
        this.select.setHavingClause((PostgresExpression)this.isNullPredicate);
        String thirdQueryString = PostgresVisitor.asString(this.select);
        ArrayList<String> combinedString = new ArrayList<String>();
        List<String> secondResultSet = ComparatorHelper.getCombinedResultSet(firstQueryString, secondQueryString, thirdQueryString, combinedString, !orderBy, (SQLGlobalState)this.state, this.errors);
        ComparatorHelper.assumeResultSetsAreEqual(resultSet, secondResultSet, originalQueryString, combinedString, (SQLGlobalState)this.state);
    }

    @Override
    protected PostgresExpression generatePredicate() {
        return this.gen.generateHavingClause();
    }

    @Override
    List<PostgresExpression> generateFetchColumns() {
        List<PostgresExpression> expressions = this.gen.allowAggregates(true).generateExpressions(Randomly.smallNumber() + 1);
        this.gen.allowAggregates(false);
        return expressions;
    }
}

