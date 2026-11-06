/*
 * Decompiled with CFR 0.152.
 */
package sqlancer;

import sqlancer.GlobalState;
import sqlancer.common.oracle.TestOracle;

public interface OracleFactory<G extends GlobalState<?, ?, ?>> {
    public TestOracle<G> create(G var1) throws Exception;

    default public boolean requiresAllTablesToContainRows() {
        return false;
    }
}

