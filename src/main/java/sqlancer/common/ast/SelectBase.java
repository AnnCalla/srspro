/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.ast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SelectBase<T> {
    List<T> fetchColumns;
    List<T> groupByExpressions = Collections.emptyList();
    List<T> orderByExpressions = Collections.emptyList();
    List<T> joinList = Collections.emptyList();
    List<T> fromList;
    T whereClause;
    T havingClause;
    T limitClause;
    T offsetClause;
    T onClause;

    public void setFetchColumns(List<T> fetchColumns) {
        if (fetchColumns == null || fetchColumns.isEmpty()) {
            throw new IllegalArgumentException();
        }
        this.fetchColumns = fetchColumns;
    }

    public List<T> getFetchColumns() {
        if (this.fetchColumns == null) {
            throw new IllegalStateException();
        }
        return this.fetchColumns;
    }

    public void setonClause(T onClause) {
        this.onClause = onClause;
    }

    public T getonClause() {
        return this.onClause;
    }

    public void setFromList(List<T> fromList) {
        if (fromList == null) {
            throw new IllegalArgumentException();
        }
        this.fromList = fromList;
    }

    public List<T> getFromList() {
        if (this.fromList == null) {
            return new ArrayList();
        }
        return this.fromList;
    }

    public void setGroupByExpressions(List<T> groupByExpressions) {
        if (groupByExpressions == null) {
            throw new IllegalArgumentException();
        }
        this.groupByExpressions = groupByExpressions;
    }

    public void clearGroupByExpressions() {
        this.groupByExpressions = Collections.emptyList();
    }

    public List<T> getGroupByExpressions() {
        return this.groupByExpressions;
    }

    public void setOrderByClauses(List<T> orderByExpressions) {
        if (orderByExpressions == null) {
            throw new IllegalArgumentException();
        }
        this.orderByExpressions = orderByExpressions;
    }

    public List<T> getOrderByClause() {
        assert (this.orderByExpressions != null);
        return this.orderByExpressions;
    }

    public void setWhereClause(T whereClause) {
        this.whereClause = whereClause;
    }

    public T getWhereClause() {
        return this.whereClause;
    }

    public void setHavingClause(T havingClause) {
        this.havingClause = havingClause;
    }

    public T getHavingClause() {
        return this.havingClause;
    }

    public void clearHavingClause() {
        this.havingClause = null;
    }

    public void setLimitClause(T limitClause) {
        this.limitClause = limitClause;
    }

    public T getLimitClause() {
        return this.limitClause;
    }

    public void setOffsetClause(T offsetClause) {
        this.offsetClause = offsetClause;
    }

    public T getOffsetClause() {
        return this.offsetClause;
    }

    public List<T> getJoinList() {
        return this.joinList;
    }

    public void setJoinList(List<T> joinList) {
        if (joinList == null) {
            throw new IllegalArgumentException();
        }
        this.joinList = joinList;
    }
}

