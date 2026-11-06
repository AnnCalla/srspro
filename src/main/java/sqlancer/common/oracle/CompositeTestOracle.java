/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.oracle;

import java.util.List;
import sqlancer.GlobalState;
import sqlancer.common.oracle.TestOracle;

public class CompositeTestOracle<G extends GlobalState<?, ?, ?>>
implements TestOracle<G> {
    private final List<TestOracle<G>> oracles;
    private final G globalState;
    private int i;
    private int iLast;

    public CompositeTestOracle(List<TestOracle<G>> oracles, G globalState) {
        this.globalState = globalState;
        this.oracles = oracles;
    }

    @Override
    public void check() throws Exception {
        try {
            boolean lastOracleIndex;
            this.oracles.get(this.i).check();
            this.iLast = this.i;
            boolean bl = lastOracleIndex = this.i == this.oracles.size() - 1;
            if (!lastOracleIndex) {
                ((GlobalState)this.globalState).getManager().incrementSelectQueryCount();
            }
        }
        finally {
            this.i = (this.i + 1) % this.oracles.size();
        }
    }

    @Override
    public String getLastQueryString() {
        return this.oracles.get(this.iLast).getLastQueryString();
    }
}

