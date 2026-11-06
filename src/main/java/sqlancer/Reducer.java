/*
 * Decompiled with CFR 0.152.
 */
package sqlancer;

import sqlancer.GlobalState;
import sqlancer.Reproducer;

public interface Reducer<G extends GlobalState<?, ?, ?>> {
    public void reduce(G var1, Reproducer<G> var2, G var3) throws Exception;
}

