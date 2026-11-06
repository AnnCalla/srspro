/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.ast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import sqlancer.IgnoreMeException;
import sqlancer.common.ast.newast.Select;
import sqlancer.sqlite3.SQLite3Visitor;
import sqlancer.sqlite3.ast.SQLite3Expression;
import sqlancer.sqlite3.schema.SQLite3Schema;

public class SQLite3Select
extends SQLite3Expression
implements Select<SQLite3Expression.Join, SQLite3Expression, SQLite3Schema.SQLite3Table, SQLite3Schema.SQLite3Column> {
    private SelectType fromOptions = SelectType.ALL;
    private List<SQLite3Expression> fromList = Collections.emptyList();
    private SQLite3Expression whereClause;
    private List<SQLite3Expression> groupByClause = Collections.emptyList();
    private SQLite3Expression limitClause;
    private List<SQLite3Expression> orderByClause = Collections.emptyList();
    private SQLite3Expression offsetClause;
    private List<SQLite3Expression> fetchColumns = Collections.emptyList();
    private List<SQLite3Expression.Join> joinStatements = Collections.emptyList();
    private SQLite3Expression havingClause;
    private SQLite3Expression.SQLite3WithClause withClause;

    public SQLite3Select() {
    }

    public SQLite3Select(SQLite3Select other) {
        this.fromOptions = other.fromOptions;
        this.fromList = new ArrayList<SQLite3Expression>(other.fromList);
        this.whereClause = other.whereClause;
        this.groupByClause = other.groupByClause;
        this.limitClause = other.limitClause;
        this.orderByClause = new ArrayList<SQLite3Expression>(other.orderByClause);
        this.offsetClause = other.offsetClause;
        this.fetchColumns = new ArrayList<SQLite3Expression>(other.fetchColumns);
        this.joinStatements = new ArrayList<SQLite3Expression.Join>();
        for (SQLite3Expression.Join j : other.joinStatements) {
            this.joinStatements.add(new SQLite3Expression.Join(j));
        }
        this.havingClause = other.havingClause;
        this.withClause = other.withClause;
    }

    public void setSelectType(SelectType fromOptions) {
        this.setFromOptions(fromOptions);
    }

    public SelectType getFromOptions() {
        return this.fromOptions;
    }

    public void setFromOptions(SelectType fromOptions) {
        this.fromOptions = fromOptions;
    }

    @Override
    public List<SQLite3Expression> getFromList() {
        return this.fromList;
    }

    @Override
    public void setFromList(List<SQLite3Expression> fromList) {
        this.fromList = fromList;
    }

    public SQLite3Expression getWhereClause() {
        return this.whereClause;
    }

    @Override
    public void setWhereClause(SQLite3Expression whereClause) {
        this.whereClause = whereClause;
    }

    @Override
    public void setGroupByClause(List<SQLite3Expression> groupByClause) {
        this.groupByClause = groupByClause;
    }

    @Override
    public List<SQLite3Expression> getGroupByClause() {
        return this.groupByClause;
    }

    @Override
    public void setLimitClause(SQLite3Expression limitClause) {
        this.limitClause = limitClause;
    }

    public SQLite3Expression getLimitClause() {
        return this.limitClause;
    }

    @Override
    public List<SQLite3Expression> getOrderByClause() {
        return this.orderByClause;
    }

    @Override
    public void setOrderByClauses(List<SQLite3Expression> orderBy) {
        this.orderByClause = orderBy;
    }

    @Override
    public void setOffsetClause(SQLite3Expression offsetClause) {
        this.offsetClause = offsetClause;
    }

    public SQLite3Expression getOffsetClause() {
        return this.offsetClause;
    }

    @Override
    public void setFetchColumns(List<SQLite3Expression> fetchColumns) {
        this.fetchColumns = fetchColumns;
    }

    @Override
    public List<SQLite3Expression> getFetchColumns() {
        return this.fetchColumns;
    }

    @Override
    public void setJoinClauses(List<SQLite3Expression.Join> joinStatements) {
        this.joinStatements = joinStatements;
    }

    @Override
    public List<SQLite3Expression.Join> getJoinClauses() {
        return this.joinStatements;
    }

    @Override
    public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
        return null;
    }

    @Override
    public void setHavingClause(SQLite3Expression havingClause) {
        this.havingClause = havingClause;
    }

    public SQLite3Expression getHavingClause() {
        assert (this.orderByClause != null);
        return this.havingClause;
    }

    @Override
    public String asString() {
        return SQLite3Visitor.asString(this);
    }

    public void setWithClause(SQLite3Expression.SQLite3WithClause withClause) {
        this.withClause = withClause;
    }

    public void updateWithClauseRight(SQLite3Expression withClauseRight) {
        this.withClause.updateRight(withClauseRight);
    }

    public SQLite3Expression getWithClause() {
        return this.withClause;
    }

    public void replaceFromTable(String tableName, SQLite3Expression newFromExpression) {
        int replaceIdx = -1;
        for (int i = 0; i < this.fromList.size(); ++i) {
            SQLite3Expression.SQLite3TableReference tableRef;
            SQLite3Expression f = this.fromList.get(i);
            if (!(f instanceof SQLite3Expression.SQLite3TableReference) || !(tableRef = (SQLite3Expression.SQLite3TableReference)f).getTable().getName().equals(tableName)) continue;
            replaceIdx = i;
        }
        if (replaceIdx == -1) {
            throw new IgnoreMeException();
        }
        this.fromList.set(replaceIdx, newFromExpression);
    }

    public static enum SelectType {
        DISTINCT,
        ALL;

    }
}

