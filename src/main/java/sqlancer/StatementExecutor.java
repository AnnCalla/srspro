/*
 * Decompiled with CFR 0.152.
 */
package sqlancer;

import java.util.ArrayList;
import sqlancer.AbstractAction;
import sqlancer.GlobalState;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.common.query.Query;

public class StatementExecutor<G extends GlobalState<?, ?, ?>, A extends AbstractAction<G>> {
    private final G globalState;
    private final A[] actions;
    private final ActionMapper<G, A> mapping;
    private final AfterQueryAction queryConsumer;

    public StatementExecutor(G globalState, A[] actions, ActionMapper<G, A> mapping, AfterQueryAction queryConsumer) {
        this.globalState = globalState;
        this.actions = actions.clone();
        this.mapping = mapping;
        this.queryConsumer = queryConsumer;
    }

    public void executeStatements() throws Exception {
        Randomly r = ((GlobalState)this.globalState).getRandomly();
        int[] nrRemaining = new int[this.actions.length];
        ArrayList<A> availableActions = new ArrayList<A>();
        int total = 0;
        for (int i = 0; i < this.actions.length; ++i) {
            A action = this.actions[i];
            int nrPerformed = this.mapping.map(this.globalState, action);
            if (nrPerformed != 0) {
                availableActions.add(action);
            }
            nrRemaining[i] = nrPerformed;
            total += nrPerformed;
        }
        while (total != 0) {
            int i;
            AbstractAction nextAction = null;
            int selection = r.getInteger(0, total);
            int previousRange = 0;
            for (i = 0; i < nrRemaining.length; ++i) {
                if (previousRange <= selection && selection < previousRange + nrRemaining[i]) {
                    nextAction = (AbstractAction)this.actions[i];
                    break;
                }
                previousRange += nrRemaining[i];
            }
            assert (nextAction != null);
            assert (nrRemaining[i] > 0);
            int n = i;
            nrRemaining[n] = nrRemaining[n] - 1;
            Query<?> query = null;
            try {
                boolean success;
                int nrTries = 0;
                do {
                    query = nextAction.getQuery(this.globalState);
                    success = ((GlobalState)this.globalState).executeStatement(query, new String[0]);
                } while (nextAction.canBeRetried() && !success && nrTries++ < ((GlobalState)this.globalState).getOptions().getNrStatementRetryCount());
            }
            catch (IgnoreMeException ignoreMeException) {
                // empty catch block
            }
            if (query != null && query.couldAffectSchema()) {
                ((GlobalState)this.globalState).updateSchema();
                this.queryConsumer.notify(query);
            }
            --total;
        }
    }

    @FunctionalInterface
    public static interface ActionMapper<T, A> {
        public int map(T var1, A var2);
    }

    @FunctionalInterface
    public static interface AfterQueryAction {
        public void notify(Query<?> var1) throws Exception;
    }
}

