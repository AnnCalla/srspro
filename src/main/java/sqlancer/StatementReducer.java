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

public class StatementReducer<G extends GlobalState<O, ?, C>, O extends DBMSSpecificOptions<?>, C extends SQLancerDBConnection>
implements Reducer<G> {
    private final DatabaseProvider<G, O, C> provider;
    private boolean observedChange;
    private int partitionNum;
    private long currentReduceSteps;
    private long currentReduceTime;
    private long maxReduceSteps;
    private long maxReduceTime;
    Instant timeOfReductionBegins;

    public StatementReducer(DatabaseProvider<G, O, C> provider) {
        this.provider = provider;
    }

    private boolean hasNotReachedLimit(long curr, long limit) {
        if (limit == -1L) {
            return true;
        }
        return curr < limit;
    }

    @Override
    public void reduce(G state, Reproducer<G> reproducer, G newGlobalState) throws Exception {
        this.maxReduceTime = ((GlobalState)state).getOptions().getMaxStatementReduceTime();
        this.maxReduceSteps = ((GlobalState)state).getOptions().getMaxStatementReduceSteps();
        List<Query<C>> knownToReproduceBugStatements = new ArrayList<Query<C>>();
        for (Query<?> stat : ((GlobalState)state).getState().getStatements()) {
            knownToReproduceBugStatements.add((Query<C>)stat);
        }
        if (knownToReproduceBugStatements.size() <= 1) {
            return;
        }
        this.timeOfReductionBegins = Instant.now();
        this.currentReduceSteps = 0L;
        this.currentReduceTime = 0L;
        this.partitionNum = 2;
        while (knownToReproduceBugStatements.size() >= 2 && this.hasNotReachedLimit(this.currentReduceSteps, this.maxReduceSteps) && this.hasNotReachedLimit(this.currentReduceTime, this.maxReduceTime)) {
            this.observedChange = false;
            knownToReproduceBugStatements = this.tryReduction(state, reproducer, newGlobalState, knownToReproduceBugStatements);
            if (this.observedChange) continue;
            if (this.partitionNum == knownToReproduceBugStatements.size()) break;
            this.partitionNum = Math.min(this.partitionNum * 2, knownToReproduceBugStatements.size());
        }
        ((GlobalState)newGlobalState).getState().setStatements(new ArrayList(knownToReproduceBugStatements));
        ((GlobalState)newGlobalState).getLogger().logReduced(((GlobalState)newGlobalState).getState());
    }

    private List<Query<C>> tryReduction(G state, Reproducer<G> reproducer, G newGlobalState, List<Query<C>> knownToReproduceBugStatements) throws Exception {
        List<Query<C>> statements = knownToReproduceBugStatements;
        int subLength = statements.size() / this.partitionNum;
        for (int start = 0; start < statements.size(); start += subLength) {
            try (C con2 = this.provider.createDatabase(newGlobalState);){
                ((GlobalState)newGlobalState).setConnection(con2);
                ArrayList<Query<C>> candidateStatements = new ArrayList<Query<C>>(statements);
                int endPoint = Math.min(start + subLength, candidateStatements.size());
                candidateStatements.subList(start, endPoint).clear();
                ((GlobalState)newGlobalState).getState().setStatements(new ArrayList(candidateStatements));
                for (Query query : candidateStatements) {
                    try {
                        query.execute(newGlobalState, new String[0]);
                    }
                    catch (Throwable throwable) {}
                }
                try {
                    if (reproducer.bugStillTriggers(newGlobalState)) {
                        this.observedChange = true;
                        statements = candidateStatements;
                        this.partitionNum = Math.max(this.partitionNum - 1, 2);
                        ((GlobalState)newGlobalState).getLogger().logReduced(((GlobalState)newGlobalState).getState());
                        break;
                    }
                }
                catch (Throwable throwable) {
                    // empty catch block
                }
            }
            catch (Exception e) {
                e.printStackTrace();
            }
            ++this.currentReduceSteps;
            Instant currentInstant = Instant.now();
            this.currentReduceTime = Duration.between(this.timeOfReductionBegins, currentInstant).getSeconds();
            if (this.hasNotReachedLimit(this.currentReduceSteps, this.maxReduceSteps) && this.hasNotReachedLimit(this.currentReduceTime, this.maxReduceTime)) continue;
            return statements;
        }
        return statements;
    }

    private void printQueries(List<Query<C>> statements) {
        System.out.println("===============================");
        for (Query<C> q : statements) {
            System.out.println(q.getLogString());
        }
        System.out.println("===============================");
    }
}

