/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.gen;

import java.util.List;
import sqlancer.common.ast.newast.Expression;
import sqlancer.common.ast.newast.Join;
import sqlancer.common.ast.newast.Select;
import sqlancer.common.gen.PartitionGenerator;
import sqlancer.common.schema.AbstractTable;
import sqlancer.common.schema.AbstractTableColumn;
import sqlancer.common.schema.AbstractTables;

public interface TLPWhereGenerator<S extends Select<J, E, T, C>, J extends Join<E, T, C>, E extends Expression<C>, T extends AbstractTable<C, ?, ?>, C extends AbstractTableColumn<?, ?>>
extends PartitionGenerator<E, C> {
    public TLPWhereGenerator<S, J, E, T, C> setTablesAndColumns(AbstractTables<T, C> var1);

    public E generateBooleanExpression();

    public S generateSelect();

    public List<J> getRandomJoinClauses();

    public List<E> getTableRefs();

    public List<E> generateFetchColumns(boolean var1);

    public List<E> generateOrderBys();
}

