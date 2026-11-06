/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.ast.newast;

import java.util.List;
import sqlancer.common.ast.newast.Expression;
import sqlancer.common.ast.newast.Join;
import sqlancer.common.schema.AbstractTable;
import sqlancer.common.schema.AbstractTableColumn;

public interface Select<J extends Join<E, T, C>, E extends Expression<C>, T extends AbstractTable<C, ?, ?>, C extends AbstractTableColumn<?, ?>>
extends Expression<C> {
    public List<E> getFromList();

    public void setFromList(List<E> var1);

    public Expression<C> getWhereClause();

    public void setWhereClause(E var1);

    public void setGroupByClause(List<E> var1);

    public List<E> getGroupByClause();

    public void setLimitClause(E var1);

    public Expression<C> getLimitClause();

    public List<E> getOrderByClause();

    public void setOrderByClauses(List<E> var1);

    public void setOffsetClause(E var1);

    public Expression<C> getOffsetClause();

    public void setFetchColumns(List<E> var1);

    public List<E> getFetchColumns();

    public void setJoinClauses(List<J> var1);

    public List<J> getJoinClauses();

    public void setHavingClause(E var1);

    public Expression<C> getHavingClause();

    public String asString();
}

