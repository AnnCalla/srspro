/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.query;

import sqlancer.GlobalState;
import sqlancer.SQLancerDBConnection;
import sqlancer.common.log.Loggable;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLancerResultSet;

public abstract class Query<C extends SQLancerDBConnection>
implements Loggable {
    public abstract String getQueryString();

    public abstract String getUnterminatedQueryString();

    public abstract boolean couldAffectSchema();

    public abstract <G extends GlobalState<?, ?, C>> boolean execute(G var1, String ... var2) throws Exception;

    public abstract ExpectedErrors getExpectedErrors();

    public String toString() {
        return this.getQueryString();
    }

    public <G extends GlobalState<?, ?, C>> SQLancerResultSet executeAndGet(G globalState, String ... fills) throws Exception {
        throw new AssertionError();
    }

    public <G extends GlobalState<?, ?, C>> boolean executeLogged(G globalState) throws Exception {
        this.logQueryString(globalState);
        return this.execute(globalState, new String[0]);
    }

    public <G extends GlobalState<?, ?, C>> SQLancerResultSet executeAndGetLogged(G globalState) throws Exception {
        this.logQueryString(globalState);
        return this.executeAndGet(globalState, new String[0]);
    }

    private <G extends GlobalState<?, ?, C>> void logQueryString(G globalState) {
        if (globalState.getOptions().logEachSelect()) {
            globalState.getLogger().writeCurrent(this.getQueryString());
        }
    }
}

