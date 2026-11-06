/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.oracle.tlp;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import sqlancer.ComparatorHelper;
import sqlancer.SQLGlobalState;
import sqlancer.sqlite3.SQLite3GlobalState;
import sqlancer.sqlite3.SQLite3Visitor;
import sqlancer.sqlite3.ast.SQLite3Expression;
import sqlancer.sqlite3.ast.SQLite3Select;
import sqlancer.sqlite3.oracle.tlp.SQLite3TLPBase;

public class SQLite3TLPDistinctOracle
extends SQLite3TLPBase {
    private String generatedQueryString;

    public SQLite3TLPDistinctOracle(SQLite3GlobalState state) {
        super(state);
    }

    @Override
    public void check() throws SQLException {
        String originalQueryString;
        super.check();
        this.select.setSelectType(SQLite3Select.SelectType.DISTINCT);
        this.select.setWhereClause((SQLite3Expression)null);
        this.generatedQueryString = originalQueryString = SQLite3Visitor.asString(this.select);
        List<String> resultSet = ComparatorHelper.getResultSetFirstColumnAsString(originalQueryString, this.errors, (SQLGlobalState)this.state);
        this.select.setWhereClause((SQLite3Expression)this.predicate);
        String firstQueryString = SQLite3Visitor.asString(this.select);
        this.select.setWhereClause((SQLite3Expression)this.negatedPredicate);
        String secondQueryString = SQLite3Visitor.asString(this.select);
        this.select.setWhereClause((SQLite3Expression)this.isNullPredicate);
        String thirdQueryString = SQLite3Visitor.asString(this.select);
        ArrayList<String> combinedString = new ArrayList<String>();
        List<String> secondResultSet = ComparatorHelper.getCombinedResultSetNoDuplicates(firstQueryString, secondQueryString, thirdQueryString, combinedString, true, (SQLGlobalState)this.state, this.errors);
        ComparatorHelper.assumeResultSetsAreEqual(resultSet, secondResultSet, originalQueryString, combinedString, (SQLGlobalState)this.state);
    }

    @Override
    public String getLastQueryString() {
        return this.generatedQueryString;
    }
}

