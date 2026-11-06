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
import sqlancer.cockroachdb.ast.CockroachDBNotOperation;
import sqlancer.cockroachdb.ast.CockroachDBUnaryPostfixOperation;
import sqlancer.cockroachdb.oracle.tlp.CockroachDBTLPBase;

public class CockroachDBTLPWhereOracle
extends CockroachDBTLPBase {
    private String generatedQueryString;

    public CockroachDBTLPWhereOracle(CockroachDBProvider.CockroachDBGlobalState state) {
        super(state);
        this.errors.add("GROUP BY term out of range");
    }

    @Override
    public void check() throws SQLException {
        String originalQueryString;
        super.check();
        this.generatedQueryString = originalQueryString = CockroachDBVisitor.asString(this.select);
        List<String> resultSet = ComparatorHelper.getResultSetFirstColumnAsString(originalQueryString, this.errors, (SQLGlobalState)this.state);
        boolean allowOrderBy = Randomly.getBoolean();
        if (allowOrderBy) {
            this.select.setOrderByClauses(this.gen.getOrderingTerms());
        }
        CockroachDBExpression predicate = this.gen.generateExpression(CockroachDBSchema.CockroachDBDataType.BOOL.get());
        this.select.setWhereClause(predicate);
        String firstQueryString = CockroachDBVisitor.asString(this.select);
        this.select.setWhereClause(new CockroachDBNotOperation(predicate));
        String secondQueryString = CockroachDBVisitor.asString(this.select);
        this.select.setWhereClause(new CockroachDBUnaryPostfixOperation(predicate, CockroachDBUnaryPostfixOperation.CockroachDBUnaryPostfixOperator.IS_NULL));
        String thirdQueryString = CockroachDBVisitor.asString(this.select);
        ArrayList<String> combinedString = new ArrayList<String>();
        List<String> secondResultSet = ComparatorHelper.getCombinedResultSet(firstQueryString, secondQueryString, thirdQueryString, combinedString, !allowOrderBy, (SQLGlobalState)this.state, this.errors);
        ComparatorHelper.assumeResultSetsAreEqual(resultSet, secondResultSet, originalQueryString, combinedString, (SQLGlobalState)this.state);
    }

    @Override
    public String getLastQueryString() {
        return this.generatedQueryString;
    }
}

