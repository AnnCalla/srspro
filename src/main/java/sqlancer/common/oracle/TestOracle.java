/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.oracle;

import sqlancer.GlobalState;
import sqlancer.Reproducer;

public interface TestOracle<G extends GlobalState<?, ?, ?>> {
    public void check() throws Exception;

    default public Reproducer<G> getLastReproducer() {
        return null;
    }

    default public String getLastQueryString() {
        throw new AssertionError((Object)"Not supported!");
    }
}

