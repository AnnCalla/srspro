/*
 * Decompiled with CFR 0.152.
 */
package sqlancer;

import sqlancer.DBMSSpecificOptions;
import sqlancer.GlobalState;
import sqlancer.Reproducer;
import sqlancer.SQLancerDBConnection;
import sqlancer.StateToReproduce;
import sqlancer.common.log.LoggableFactory;

public interface DatabaseProvider<G extends GlobalState<O, ?, C>, O extends DBMSSpecificOptions<?>, C extends SQLancerDBConnection> {
    public Class<G> getGlobalStateClass();

    public Class<O> getOptionClass();

    public Reproducer<G> generateAndTestDatabase(G var1) throws Exception;

    public void generateAndTestDatabaseWithQueryPlanGuidance(G var1) throws Exception;

    public C createDatabase(G var1) throws Exception;

    public String getDBMSName();

    public LoggableFactory getLoggableFactory();

    public StateToReproduce getStateToReproduce(String var1);
}

