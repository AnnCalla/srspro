/*
 * Decompiled with CFR 0.152.
 */
package sqlancer;

import java.util.List;
import sqlancer.GlobalState;
import sqlancer.OracleFactory;

public interface DBMSSpecificOptions<F extends OracleFactory<? extends GlobalState<?, ?, ?>>> {
    public List<F> getTestOracleFactory();
}

