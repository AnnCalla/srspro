/*
 * Decompiled with CFR 0.152.
 */
package sqlancer;

import sqlancer.DBMSSpecificOptions;
import sqlancer.ExecutionTimer;
import sqlancer.GlobalState;
import sqlancer.SQLConnection;
import sqlancer.common.query.Query;
import sqlancer.common.schema.AbstractSchema;

public abstract class SQLGlobalState<O extends DBMSSpecificOptions<?>, S extends AbstractSchema<?, ?>>
extends GlobalState<O, S, SQLConnection> {
    @Override
    protected void executeEpilogue(Query<?> q, boolean success, ExecutionTimer timer) throws Exception {
        boolean logExecutionTime = this.getOptions().logExecutionTime();
        if (success && this.getOptions().printSucceedingStatements()) {
            System.out.println(q.getQueryString());
        }
        if (logExecutionTime) {
            this.getLogger().writeCurrent(" -- " + timer.end().asString());
        }
        if (q.couldAffectSchema()) {
            this.updateSchema();
        }
    }
}

