/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.gen;

import sqlancer.common.ast.newast.Expression;
import sqlancer.common.schema.AbstractTableColumn;

public interface PartitionGenerator<E extends Expression<C>, C extends AbstractTableColumn<?, ?>> {
    public E negatePredicate(E var1);

    public E isNull(E var1);
}

