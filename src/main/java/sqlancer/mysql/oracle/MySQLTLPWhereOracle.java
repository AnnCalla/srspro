/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.oracle;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import sqlancer.ComparatorHelper;
import sqlancer.Randomly;
import sqlancer.SQLGlobalState;
import sqlancer.mysql.MySQLGlobalState;
import sqlancer.mysql.MySQLVisitor;
import sqlancer.mysql.ast.MySQLExpression;
import sqlancer.mysql.oracle.MySQLQueryPartitioningBase;

public class MySQLTLPWhereOracle
extends MySQLQueryPartitioningBase {
    public MySQLTLPWhereOracle(MySQLGlobalState state) {
        super(state);
    }

    @Override
    public void check() throws SQLException {
        super.check();
        this.select.setWhereClause(null);
        String originalQueryString = MySQLVisitor.asString(this.select);
        List<String> resultSet = ComparatorHelper.getResultSetFirstColumnAsString(originalQueryString, this.errors, (SQLGlobalState)this.state);
        if (Randomly.getBoolean()) {
            this.select.setOrderByClauses(this.gen.generateOrderBys());
        }
        this.select.setOrderByClauses(Collections.emptyList());
        this.select.setWhereClause((MySQLExpression)this.predicate);
        String firstQueryString = MySQLVisitor.asString(this.select);
        this.select.setWhereClause((MySQLExpression)this.negatedPredicate);
        String secondQueryString = MySQLVisitor.asString(this.select);
        this.select.setWhereClause((MySQLExpression)this.isNullPredicate);
        String thirdQueryString = MySQLVisitor.asString(this.select);
        ArrayList<String> combinedString = new ArrayList<String>();
        List<String> secondResultSet = ComparatorHelper.getCombinedResultSet(firstQueryString, secondQueryString, thirdQueryString, combinedString, Randomly.getBoolean(), (SQLGlobalState)this.state, this.errors);
        ComparatorHelper.assumeResultSetsAreEqual(resultSet, secondResultSet, originalQueryString, combinedString, (SQLGlobalState)this.state);
    }
}

