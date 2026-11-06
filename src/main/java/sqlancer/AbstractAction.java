/*
 * Decompiled with CFR 0.152.
 */
package sqlancer;

import sqlancer.common.query.Query;

public interface AbstractAction<G> {
    public Query<?> getQuery(G var1) throws Exception;

    default public boolean canBeRetried() {
        return true;
    }
}

