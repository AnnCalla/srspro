/*
 * Decompiled with CFR 0.152.
 */
package sqlancer;

import sqlancer.DBMSSpecificOptions;
import sqlancer.ExecutionTimer;
import sqlancer.Main;
import sqlancer.MainOptions;
import sqlancer.Randomly;
import sqlancer.SQLancerDBConnection;
import sqlancer.StateToReproduce;
import sqlancer.common.query.Query;
import sqlancer.common.query.SQLancerResultSet;
import sqlancer.common.schema.AbstractSchema;
import sqlancer.common.schema.AbstractTable;

public abstract class GlobalState<O extends DBMSSpecificOptions<?>, S extends AbstractSchema<?, ?>, C extends SQLancerDBConnection> {
    protected C databaseConnection;
    private Randomly r;
    private MainOptions options;
    private O dbmsSpecificOptions;
    private S schema;
    private Main.StateLogger logger;
    private StateToReproduce state;
    private Main.QueryManager<C> manager;
    private String databaseName;

    public void setConnection(C con) {
        this.databaseConnection = con;
    }

    public C getConnection() {
        return this.databaseConnection;
    }

    public void setDbmsSpecificOptions(Object dbmsSpecificOptions) {
        this.dbmsSpecificOptions = (O)dbmsSpecificOptions;
    }

    public O getDbmsSpecificOptions() {
        return this.dbmsSpecificOptions;
    }

    public void setRandomly(Randomly r) {
        this.r = r;
    }

    public Randomly getRandomly() {
        return this.r;
    }

    public MainOptions getOptions() {
        return this.options;
    }

    public void setMainOptions(MainOptions options) {
        this.options = options;
    }

    public void setStateLogger(Main.StateLogger logger) {
        this.logger = logger;
    }

    public Main.StateLogger getLogger() {
        return this.logger;
    }

    public void setState(StateToReproduce state) {
        this.state = state;
    }

    public StateToReproduce getState() {
        return this.state;
    }

    public Main.QueryManager<C> getManager() {
        return this.manager;
    }

    public void setManager(Main.QueryManager<C> manager) {
        this.manager = manager;
    }

    public String getDatabaseName() {
        return this.databaseName;
    }

    public void setDatabaseName(String databaseName) {
        this.databaseName = databaseName;
    }

    private ExecutionTimer executePrologue(Query<?> q) throws Exception {
        boolean logExecutionTime = this.getOptions().logExecutionTime();
        ExecutionTimer timer = null;
        if (logExecutionTime) {
            timer = new ExecutionTimer().start();
        }
        if (this.getOptions().printAllStatements()) {
            System.out.println(q.getLogString());
        }
        if (this.getOptions().logEachSelect()) {
            if (logExecutionTime) {
                this.getLogger().writeCurrentNoLineBreak(q.getLogString());
            } else {
                this.getLogger().writeCurrent(q.getLogString());
            }
        }
        return timer;
    }

    protected abstract void executeEpilogue(Query<?> var1, boolean var2, ExecutionTimer var3) throws Exception;

    public boolean executeStatement(Query<C> q, String ... fills) throws Exception {
        ExecutionTimer timer = this.executePrologue(q);
        boolean success = this.manager.execute(q, fills);
        this.executeEpilogue(q, success, timer);
        return success;
    }

    public SQLancerResultSet executeStatementAndGet(Query<C> q, String ... fills) throws Exception {
        boolean success;
        ExecutionTimer timer = this.executePrologue(q);
        SQLancerResultSet result = this.manager.executeAndGet(q, fills);
        boolean bl = success = result != null;
        if (success) {
            result.registerEpilogue(() -> {
                try {
                    this.executeEpilogue(q, success, timer);
                }
                catch (Exception e) {
                    throw new AssertionError((Object)e);
                }
            });
        }
        return result;
    }

    public S getSchema() {
        if (this.schema == null) {
            try {
                this.updateSchema();
            }
            catch (Exception e) {
                throw new AssertionError((Object)e.getMessage());
            }
        }
        return this.schema;
    }

    protected void setSchema(S schema) {
        this.schema = schema;
    }

    public void updateSchema() throws Exception {
        this.setSchema(this.readSchema());
        for (AbstractTable table : this.schema.getDatabaseTables()) {
            table.recomputeCount();
        }
    }

    protected abstract S readSchema() throws Exception;
}

