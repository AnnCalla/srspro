/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.query;

import sqlancer.common.query.SQLQueryAdapter;

@FunctionalInterface
public interface SQLQueryProvider<S> {
    public SQLQueryAdapter getQuery(S var1) throws Exception;
}

