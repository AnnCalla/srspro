/*
 * Decompiled with CFR 0.152.
 */
package sqlancer;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import sqlancer.DBMSSpecificOptions;
import sqlancer.DatabaseProvider;
import sqlancer.GlobalState;
import sqlancer.IgnoreMeException;
import sqlancer.OracleFactory;
import sqlancer.Randomly;
import sqlancer.Reproducer;
import sqlancer.SQLancerDBConnection;
import sqlancer.StateToReproduce;
import sqlancer.common.DBMSCommon;
import sqlancer.common.oracle.CompositeTestOracle;
import sqlancer.common.oracle.TestOracle;
import sqlancer.common.schema.AbstractSchema;

public abstract class ProviderAdapter<G extends GlobalState<O, ? extends AbstractSchema<G, ?>, C>, O extends DBMSSpecificOptions<? extends OracleFactory<G>>, C extends SQLancerDBConnection>
implements DatabaseProvider<G, O, C> {
    private final Class<G> globalClass;
    private final Class<O> optionClass;
    Map<String, String> queryPlanPool = new HashMap<String, String>();
    static double[] weightedAverageReward;
    int currentSelectRewards;
    int currentSelectCounts;
    int currentMutationOperator = -1;

    protected ProviderAdapter(Class<G> globalClass, Class<O> optionClass) {
        this.globalClass = globalClass;
        this.optionClass = optionClass;
    }

    @Override
    public StateToReproduce getStateToReproduce(String databaseName) {
        return new StateToReproduce(databaseName, this);
    }

    @Override
    public Class<G> getGlobalStateClass() {
        return this.globalClass;
    }

    @Override
    public Class<O> getOptionClass() {
        return this.optionClass;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    @Override
    public Reproducer<G> generateAndTestDatabase(G globalState) throws Exception {
        try {
            this.generateDatabase(globalState);
            this.checkViewsAreValid(globalState);
            globalState.getManager().incrementCreateDatabase();
            TestOracle<G> oracle = this.getTestOracle(globalState);
            for (int i = 0; i < globalState.getOptions().getNrQueries(); ++i) {
                try (StateToReproduce.OracleRunReproductionState localState = globalState.getState().createLocalState()) {
                    assert localState != null;
                    try {
                        oracle.check();
                        globalState.getManager().incrementSelectQueryCount();
                    } catch (IgnoreMeException ignored) {
                        // Inapplicable generated checks do not end the campaign.
                    } catch (AssertionError error) {
                        Reproducer<G> reproducer = oracle.getLastReproducer();
                        if (reproducer != null) {
                            return reproducer;
                        }
                        throw error;
                    }
                    localState.executedWithoutError();
                }
            }
        } finally {
            globalState.getConnection().close();
        }
        return null;
    }

    protected abstract void checkViewsAreValid(G var1) throws SQLException;

    protected TestOracle<G> getTestOracle(G globalState) throws Exception {
        boolean testOracleRequiresMoreThanZeroRows;
        List<? extends OracleFactory<G>> testOracleFactory = globalState.getDbmsSpecificOptions().getTestOracleFactory();
        boolean checkZeroRows = testOracleRequiresMoreThanZeroRows = testOracleFactory.stream().anyMatch(OracleFactory::requiresAllTablesToContainRows);
        if (((OracleFactory)testOracleFactory.get(0)).toString() == "JOIN") {
            this.addRowsToAllTables(globalState);
        }
        if (checkZeroRows && ((AbstractSchema)((GlobalState)globalState).getSchema()).containsTableWithZeroRows(globalState)) {
            if (((GlobalState)globalState).getOptions().enableQPG()) {
                this.addRowsToAllTables(globalState);
            } else {
                throw new IgnoreMeException();
            }
        }
        if (testOracleFactory.size() == 1) {
            return ((OracleFactory)testOracleFactory.get(0)).create(globalState);
        }
        return new CompositeTestOracle(testOracleFactory.stream().map(o -> {
            try {
                return o.create(globalState);
            }
            catch (Exception e1) {
                throw new AssertionError((Object)e1);
            }
        }).collect(Collectors.toList()), globalState);
    }

    public abstract void generateDatabase(G var1) throws Exception;

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    @Override
    public void generateAndTestDatabaseWithQueryPlanGuidance(G globalState) throws Exception {
        if (weightedAverageReward == null) {
            weightedAverageReward = this.initializeWeightedAverageReward();
        }
        try {
            this.generateDatabase(globalState);
            this.checkViewsAreValid(globalState);
            ((GlobalState)globalState).getManager().incrementCreateDatabase();
            Long executedQueryCount = 0L;
            block10: while (executedQueryCount < (long)((GlobalState)globalState).getOptions().getNrQueries()) {
                int numOfNoNewQueryPlans = 0;
                TestOracle<G> oracle = this.getTestOracle(globalState);
                while (executedQueryCount < (long)((GlobalState)globalState).getOptions().getNrQueries()) {
                    try (StateToReproduce.OracleRunReproductionState localState = ((GlobalState)globalState).getState().createLocalState();){
                        assert (localState != null);
                        try {
                            oracle.check();
                            String query = oracle.getLastQueryString();
                            executedQueryCount = executedQueryCount + 1L;
                            numOfNoNewQueryPlans = this.addQueryPlan(query, globalState) ? 0 : ++numOfNoNewQueryPlans;
                            ((GlobalState)globalState).getManager().incrementSelectQueryCount();
                        }
                        catch (IgnoreMeException ignoreMeException) {
                            // empty catch block
                        }
                        localState.executedWithoutError();
                    }
                    if (numOfNoNewQueryPlans <= ((GlobalState)globalState).getOptions().getQPGMaxMutationInterval()) continue;
                    this.mutateTables(globalState);
                    continue block10;
                }
            }
        }
        finally {
            ((GlobalState)globalState).getConnection().close();
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private synchronized boolean mutateTables(G globalState) throws Exception {
        if (this.currentMutationOperator != -1) {
            int n = this.currentMutationOperator;
            weightedAverageReward[n] = weightedAverageReward[n] + (double)this.currentSelectRewards / (double)this.currentSelectCounts * ((GlobalState)globalState).getOptions().getQPGk();
        }
        this.currentMutationOperator = -1;
        int selectedActionIndex = 0;
        selectedActionIndex = Randomly.getPercentage() < ((GlobalState)globalState).getOptions().getQPGProbability() ? ((GlobalState)globalState).getRandomly().getInteger(0, weightedAverageReward.length) : DBMSCommon.getMaxIndexInDoubleArray(weightedAverageReward);
        int reward = 0;
        try {
            this.executeMutator(selectedActionIndex, globalState);
            this.checkViewsAreValid(globalState);
            reward = this.checkQueryPlan(globalState);
        }
        catch (AssertionError | IgnoreMeException object) {
        }
        finally {
            this.updateReward(selectedActionIndex, (double)reward / (double)this.queryPlanPool.size(), globalState);
            this.currentMutationOperator = selectedActionIndex;
        }
        this.currentSelectRewards = 0;
        this.currentSelectCounts = 0;
        return true;
    }

    private boolean addQueryPlan(String selectStr, G globalState) throws Exception {
        String queryPlan = this.getQueryPlan(selectStr, globalState);
        if (((GlobalState)globalState).getOptions().logQueryPlan()) {
            ((GlobalState)globalState).getLogger().writeQueryPlan(queryPlan);
        }
        ++this.currentSelectCounts;
        if (this.queryPlanPool.containsKey(queryPlan)) {
            return false;
        }
        this.queryPlanPool.put(queryPlan, selectStr);
        ++this.currentSelectRewards;
        return true;
    }

    private int checkQueryPlan(G globalState) throws Exception {
        int newQueryPlanFound = 0;
        HashMap<String, String> modifiedQueryPlan = new HashMap<String, String>();
        Iterator<Map.Entry<String, String>> it = this.queryPlanPool.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, String> item = it.next();
            String queryPlan = item.getKey();
            String selectStr = item.getValue();
            String newQueryPlan = this.getQueryPlan(selectStr, globalState);
            if (newQueryPlan.isEmpty()) {
                it.remove();
                continue;
            }
            if (queryPlan.equals(newQueryPlan)) continue;
            it.remove();
            modifiedQueryPlan.put(newQueryPlan, selectStr);
            if (this.queryPlanPool.containsKey(newQueryPlan)) continue;
            ++newQueryPlanFound;
        }
        this.queryPlanPool.putAll(modifiedQueryPlan);
        return newQueryPlanFound;
    }

    private void updateReward(int actionIndex, double reward, G globalState) {
        int n = actionIndex;
        weightedAverageReward[n] = weightedAverageReward[n] + (reward - weightedAverageReward[actionIndex]) * ((GlobalState)globalState).getOptions().getQPGk();
    }

    protected double[] initializeWeightedAverageReward() {
        throw new UnsupportedOperationException();
    }

    protected String getQueryPlan(String selectStr, G globalState) throws Exception {
        throw new UnsupportedOperationException();
    }

    protected void executeMutator(int index, G globalState) throws Exception {
        throw new UnsupportedOperationException();
    }

    protected boolean addRowsToAllTables(G globalState) throws Exception {
        throw new UnsupportedOperationException();
    }
}

