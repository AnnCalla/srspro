/*
 * Decompiled with CFR 0.152.
 */
package sqlancer;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import sqlancer.DBMSSpecificOptions;
import sqlancer.DatabaseProvider;
import sqlancer.GlobalState;
import sqlancer.Reducer;
import sqlancer.Reproducer;
import sqlancer.SQLancerDBConnection;
import sqlancer.common.query.Query;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.transformations.RemoveClausesOfSelect;
import sqlancer.transformations.RemoveColumnsOfSelect;
import sqlancer.transformations.RemoveElementsOfExpressionList;
import sqlancer.transformations.RemoveRowsOfInsert;
import sqlancer.transformations.RemoveUnions;
import sqlancer.transformations.RoundDoubleConstant;
import sqlancer.transformations.SimplifyConstant;
import sqlancer.transformations.SimplifyExpressions;
import sqlancer.transformations.Transformation;

public class ASTBasedReducer<G extends GlobalState<O, ?, C>, O extends DBMSSpecificOptions<?>, C extends SQLancerDBConnection>
implements Reducer<G> {
    private final DatabaseProvider<G, O, C> provider;
    private G state;
    private G newGlobalState;
    private Reproducer<G> reproducer;
    private List<Query<C>> reducedStatements;

    public ASTBasedReducer(DatabaseProvider<G, O, C> provider) {
        this.provider = provider;
    }

    private void updateStatements(String queryString, int index) {
        boolean couldAffectSchema = queryString.contains("CREATE TABLE") || queryString.contains("EXPLAIN");
        this.reducedStatements.set(index, (Query<C>)(Query<?>)new SQLQueryAdapter(queryString, couldAffectSchema));
    }

    @Override
    public void reduce(G state, Reproducer<G> reproducer, G newGlobalState) throws Exception {
        boolean observeChange;
        this.state = state;
        this.newGlobalState = newGlobalState;
        this.reproducer = reproducer;
        long maxReduceTime = ((GlobalState)state).getOptions().getMaxStatementReduceTime();
        long maxReduceSteps = ((GlobalState)state).getOptions().getMaxStatementReduceSteps();
        List<Query<?>> initialBugInducingStatements = ((GlobalState)state).getState().getStatements();
        ((GlobalState)newGlobalState).getState().setStatements(new ArrayList(initialBugInducingStatements));
        ArrayList<Transformation> transformations = new ArrayList<Transformation>();
        transformations.add(new RemoveUnions());
        transformations.add(new RemoveClausesOfSelect());
        transformations.add(new RemoveRowsOfInsert());
        transformations.add(new RemoveColumnsOfSelect());
        transformations.add(new RemoveElementsOfExpressionList());
        transformations.add(new SimplifyExpressions());
        transformations.add(new SimplifyConstant());
        transformations.add(new RoundDoubleConstant());
        Transformation.setBugJudgement(() -> {
            try {
                return this.bugStillTriggers();
            }
            catch (Exception exception) {
                return false;
            }
        });
        this.reducedStatements = new ArrayList<Query<C>>();
        for (Query<?> query : initialBugInducingStatements) {
            this.reducedStatements.add((Query<C>)query);
        }
        Instant startTime = Instant.now();
        block1: do {
            observeChange = false;
            for (Transformation t : transformations) {
                for (int i = 0; i < this.reducedStatements.size(); ++i) {
                    Instant currentTime = Instant.now();
                    if (maxReduceTime != -1L && Duration.between(startTime, currentTime).getSeconds() >= maxReduceTime || maxReduceSteps != -1L && Transformation.getReduceSteps() >= maxReduceSteps) break block1;
                    Query<C> query = this.reducedStatements.get(i);
                    boolean initFlag = t.init(query.getQueryString());
                    int index = i;
                    t.setStatementChangedCallBack(statementString -> this.updateStatements((String)statementString, index));
                    if (!initFlag) {
                        ((GlobalState)newGlobalState).getLogger().logReducer("warning: failed parsing the statement at transformer : " + String.valueOf(t));
                        continue;
                    }
                    t.apply();
                    observeChange |= t.changed();
                }
            }
        } while (observeChange);
        ((GlobalState)newGlobalState).getState().setStatements(new ArrayList(this.reducedStatements));
        ((GlobalState)newGlobalState).getLogger().logReduced(((GlobalState)newGlobalState).getState());
    }

    public boolean bugStillTriggers() throws Exception {
        try (C con2 = this.provider.createDatabase(this.newGlobalState);){
            ((GlobalState)this.newGlobalState).setConnection(con2);
            ArrayList<Query<C>> candidateStatements = new ArrayList<Query<C>>(this.reducedStatements);
            ((GlobalState)this.newGlobalState).getState().setStatements(new ArrayList(candidateStatements));
            for (Query query : candidateStatements) {
                try {
                    query.execute(this.newGlobalState, new String[0]);
                }
                catch (Throwable throwable) {}
            }
            try {
                if (this.reproducer.bugStillTriggers(this.newGlobalState)) {
                    ((GlobalState)this.newGlobalState).getLogger().logReduced(((GlobalState)this.newGlobalState).getState());
                    boolean bl = true;
                    return bl;
                }
            }
            catch (Throwable throwable) {
                // empty catch block
            }
        }
        return false;
    }
}

