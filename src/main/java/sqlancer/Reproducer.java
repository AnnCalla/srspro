/*
 * Decompiled with CFR 0.152.
 */
package sqlancer;

import sqlancer.GlobalState;

public interface Reproducer<G extends GlobalState<?, ?, ?>> {
    public boolean bugStillTriggers(G var1);
}

