/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.oracle.tlp;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import sqlancer.ComparatorHelper;
import sqlancer.Randomly;
import sqlancer.SQLGlobalState;
import sqlancer.cockroachdb.CockroachDBProvider;
import sqlancer.cockroachdb.CockroachDBSchema;
import sqlancer.cockroachdb.CockroachDBVisitor;
import sqlancer.cockroachdb.ast.CockroachDBExpression;
import sqlancer.cockroachdb.oracle.tlp.CockroachDBTLPBase;

public class CockroachDBTLPHavingOracle
extends CockroachDBTLPBase {
    private String generatedQueryString;

    public CockroachDBTLPHavingOracle(CockroachDBProvider.CockroachDBGlobalState state) {
        super(state);
        this.errors.add("GROUP BY term out of range");
    }

    @Override
    public void check() throws SQLException {
        String originalQueryString;
        boolean orderBy;
        super.check();
        if (Randomly.getBoolean()) {
            this.select.setWhereClause(this.gen.generateExpression(CockroachDBSchema.CockroachDBDataType.BOOL.get()));
        }
        if (orderBy = Randomly.getBoolean()) {
            this.select.setOrderByClauses(this.gen.generateOrderBys());
        }
        this.select.setGroupByExpressions(this.gen.generateExpressions(Randomly.smallNumber() + 1));
        this.select.setHavingClause(null);
        this.generatedQueryString = originalQueryString = CockroachDBVisitor.asString(this.select);
        List<String> resultSet = ComparatorHelper.getResultSetFirstColumnAsString(originalQueryString, this.errors, (SQLGlobalState)this.state);
        CockroachDBExpression predicate = this.gen.generateExpression(CockroachDBSchema.CockroachDBDataType.BOOL.get());
        this.select.setHavingClause(predicate);
        String firstQueryString = CockroachDBVisitor.asString(this.select);
        this.select.setHavingClause(this.gen.negatePredicate(predicate));
        String secondQueryString = CockroachDBVisitor.asString(this.select);
        this.select.setHavingClause(this.gen.isNull(predicate));
        String thirdQueryString = CockroachDBVisitor.asString(this.select);
        ArrayList<String> combinedString = new ArrayList<String>();
        List<String> secondResultSet = ComparatorHelper.getCombinedResultSet(firstQueryString, secondQueryString, thirdQueryString, combinedString, !orderBy, (SQLGlobalState)this.state, this.errors);
        ComparatorHelper.assumeResultSetsAreEqual(resultSet, secondResultSet, originalQueryString, combinedString, (SQLGlobalState)this.state);
    }

    @Override
    protected CockroachDBExpression generatePredicate() {
        return this.gen.generateHavingClause();
    }

    @Override
    public String getLastQueryString() {
        return this.generatedQueryString;
    }
}

