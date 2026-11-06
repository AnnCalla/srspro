/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb;

import com.google.auto.service.AutoService;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import sqlancer.AbstractAction;
import sqlancer.DatabaseProvider;
import sqlancer.GlobalState;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.Reproducer;
import sqlancer.SQLConnection;
import sqlancer.SQLGlobalState;
import sqlancer.SQLProviderAdapter;
import sqlancer.StatementExecutor;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.common.query.SQLQueryProvider;
import sqlancer.common.query.SQLancerResultSet;
import sqlancer.tidb.TiDBErrors;
import sqlancer.tidb.TiDBOptions;
import sqlancer.tidb.TiDBSchema;
import sqlancer.tidb.gen.TiDBAlterTableGenerator;
import sqlancer.tidb.gen.TiDBAnalyzeTableGenerator;
import sqlancer.tidb.gen.TiDBDeleteGenerator;
import sqlancer.tidb.gen.TiDBIndexGenerator;
import sqlancer.tidb.gen.TiDBInsertGenerator;
import sqlancer.tidb.gen.TiDBSetGenerator;
import sqlancer.tidb.gen.TiDBTableGenerator;
import sqlancer.tidb.gen.TiDBUpdateGenerator;

@AutoService(value={DatabaseProvider.class})
public class TiDBProvider
extends SQLProviderAdapter<TiDBProvider.TiDBGlobalState, TiDBOptions> {
    private static final AtomicBoolean PREFIX_CLEANUP_DONE = new AtomicBoolean();
    private static final Object DATABASE_LIFECYCLE_LOCK = new Object();

    public TiDBProvider() {
        super(TiDBGlobalState.class, TiDBOptions.class);
    }

    private static int mapActions(TiDBGlobalState globalState, Action a) {
        Randomly r = globalState.getRandomly();
        switch (a) {
            case ANALYZE_TABLE: 
            case CREATE_INDEX: {
                return r.getInteger(0, 2);
            }
            case INSERT: {
                int maxInserts = globalState.getOptions().getMaxNumberInserts();
                return maxInserts <= 10 ? maxInserts : r.getInteger(10, maxInserts);
            }
            case TRUNCATE: 
            case DELETE: 
            case ADMIN_CHECKSUM_TABLE: {
                return r.getInteger(0, 2);
            }
            case SET: 
            case UPDATE: {
                return r.getInteger(0, 5);
            }
            case ALTER_TABLE: {
                return r.getInteger(0, 10);
            }
            case CREATE_TABLE: {
                return 0;
            }
        }
        throw new AssertionError(a);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    @Override
    public Reproducer<TiDBGlobalState> generateAndTestDatabase(TiDBGlobalState globalState) throws Exception {
        Reproducer<TiDBGlobalState> reproducer = null;
        boolean completedWithoutBug = false;
        try {
            reproducer = super.generateAndTestDatabase(globalState);
            completedWithoutBug = reproducer == null;
            Reproducer<TiDBGlobalState> reproducer2 = reproducer;
            return reproducer2;
        }
        finally {
            if (completedWithoutBug && ((TiDBOptions)globalState.getDbmsSpecificOptions()).dropDatabaseAfterSuccess) {
                TiDBProvider.dropDatabaseAfterSuccessfulRun(globalState);
            }
        }
    }

    @Override
    public void generateDatabase(TiDBGlobalState globalState) throws Exception {
        for (int i = 0; i < Randomly.fromOptions(2); ++i) {
            SQLQueryAdapter qt;
            boolean success;
            int nrTries = 0;
            while (!(success = globalState.executeStatement(qt = new TiDBTableGenerator().getQuery(globalState), new String[0])) && nrTries++ < globalState.getOptions().getNrStatementRetryCount()) {
            }
            if (success) continue;
            throw new IgnoreMeException();
        }
        StatementExecutor<TiDBProvider.TiDBGlobalState, Action> se = new StatementExecutor<>(globalState, Action.values(), TiDBProvider::mapActions, q -> {
            if (((TiDBSchema)globalState.getSchema()).getDatabaseTables().isEmpty()) {
                throw new IgnoreMeException();
            }
        });
        try {
            se.executeStatements();
        }
        catch (SQLException e) {
            if (e.getMessage().contains("references invalid table(s) or column(s) or function(s) or definer/invoker of view lack rights to use them")) {
                throw new IgnoreMeException();
            }
            throw new AssertionError((Object)e);
        }
        if (((TiDBOptions)globalState.getDbmsSpecificOptions()).getTestOracleFactory().stream().anyMatch(o -> o == TiDBOptions.TiDBOracleFactory.CERT)) {
            globalState.executeStatement(new SQLQueryAdapter("SET @@sql_mode='STRICT_TRANS_TABLES,NO_ZERO_IN_DATE,NO_ZERO_DATE,ERROR_FOR_DIVISION_BY_ZERO,NO_AUTO_CREATE_USER,NO_ENGINE_SUBSTITUTION';"), new String[0]);
            ExpectedErrors errors = new ExpectedErrors();
            TiDBErrors.addExpressionErrors(errors);
            for (TiDBSchema.TiDBTable table : ((TiDBSchema)globalState.getSchema()).getDatabaseTables()) {
                if (table.isView()) continue;
                globalState.executeStatement(new SQLQueryAdapter("ANALYZE TABLE " + table.getName() + ";", errors), new String[0]);
            }
        }
        if (((TiDBOptions)globalState.getDbmsSpecificOptions()).tiflash) {
            ExpectedErrors errors = new ExpectedErrors();
            TiDBErrors.addExpressionErrors(errors);
            for (TiDBSchema.TiDBTable table : ((TiDBSchema)globalState.getSchema()).getDatabaseTables()) {
                if (table.isView()) continue;
                globalState.executeStatement(new SQLQueryAdapter("ALTER TABLE " + table.getName() + " SET TIFLASH REPLICA 1;", errors), new String[0]);
            }
            if (Randomly.getBoolean()) {
                globalState.executeStatement(new SQLQueryAdapter("set @@tidb_enforce_mpp=1;"), new String[0]);
            }
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    @Override
    public SQLConnection createDatabase(TiDBGlobalState globalState) throws SQLException {
        String host = globalState.getOptions().getHost();
        int port = globalState.getOptions().getPort();
        if (host == null) {
            host = "localhost";
        }
        if (port == -1) {
            port = 4000;
        }
        String databaseName = globalState.getDatabaseName();
        String url = TiDBProvider.getRootJdbcUrl(host, port);
        globalState.getState().logStatement("USE test");
        globalState.getState().logStatement("DROP DATABASE IF EXISTS " + databaseName);
        String createDatabaseCommand = "CREATE DATABASE " + databaseName;
        globalState.getState().logStatement(createDatabaseCommand);
        globalState.getState().logStatement("USE " + databaseName);
        try (Connection con = DriverManager.getConnection(url, globalState.getOptions().getUserName(), globalState.getOptions().getPassword());){
            Object object = DATABASE_LIFECYCLE_LOCK;
            synchronized (object) {
                if (((TiDBOptions)globalState.getDbmsSpecificOptions()).dropDatabasesWithPrefixBeforeStart && PREFIX_CLEANUP_DONE.compareAndSet(false, true)) {
                    TiDBProvider.dropDatabasesWithPrefix(con, globalState.getOptions().getDatabasePrefix());
                }
                try (Statement s = con.createStatement();){
                    s.execute("DROP DATABASE IF EXISTS " + databaseName);
                    if (((TiDBOptions)globalState.getDbmsSpecificOptions()).nonPreparePlanCache) {
                        s.execute("set global tidb_enable_non_prepared_plan_cache=ON;");
                    }
                }
                Statement s = con.createStatement();
                try {
                    s.execute(createDatabaseCommand);
                }
                finally {
                    if (s != null) {
                        s.close();
                    }
                }
            }
        }
        Connection con = DriverManager.getConnection(url + databaseName, globalState.getOptions().getUserName(), globalState.getOptions().getPassword());
        return new SQLConnection(con);
    }

    private static String getRootJdbcUrl(String host, int port) {
        return String.format("jdbc:mysql://%s:%d/", host, port);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static void dropDatabaseAfterSuccessfulRun(TiDBGlobalState globalState) {
        String databaseName = globalState.getDatabaseName();
        String host = globalState.getOptions().getHost();
        int port = globalState.getOptions().getPort();
        if (host == null) {
            host = "localhost";
        }
        if (port == -1) {
            port = 4000;
        }
        Object object = DATABASE_LIFECYCLE_LOCK;
        synchronized (object) {
            try (Connection con = DriverManager.getConnection(TiDBProvider.getRootJdbcUrl(host, port), globalState.getOptions().getUserName(), globalState.getOptions().getPassword());
                 Statement s = con.createStatement();){
                s.execute("DROP DATABASE IF EXISTS " + databaseName);
            }
            catch (SQLException e) {
                System.err.println("TiDB cleanup failed for database " + databaseName + ": " + e.getMessage());
            }
        }
    }

    private static void dropDatabasesWithPrefix(Connection con, String databasePrefix) throws SQLException {
        ArrayList<String> databasesToDrop = new ArrayList<String>();
        try (java.sql.PreparedStatement s = con.prepareStatement("SELECT SCHEMA_NAME FROM INFORMATION_SCHEMA.SCHEMATA WHERE SCHEMA_NAME LIKE ? ESCAPE '\\\\'");){
            s.setString(1, TiDBProvider.escapeLikePattern(databasePrefix) + "%");
            try (ResultSet rs = s.executeQuery();){
                while (rs.next()) {
                    databasesToDrop.add(rs.getString(1));
                }
            }
        }
        Statement s = con.createStatement();
        try {
            for (String databaseName : databasesToDrop) {
                s.execute("DROP DATABASE IF EXISTS " + TiDBProvider.quoteIdentifier(databaseName));
            }
        }
        finally {
            if (s != null) {
                s.close();
            }
        }
    }

    private static String escapeLikePattern(String input) {
        return input.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static String quoteIdentifier(String input) {
        return "`" + input.replace("`", "``") + "`";
    }

    @Override
    public String getDBMSName() {
        return "tidb";
    }

    @Override
    public String getQueryPlan(String selectStr, TiDBGlobalState globalState) throws Exception {
        String queryPlan = "";
        if (globalState.getOptions().logEachSelect()) {
            globalState.getLogger().writeCurrent(selectStr);
            try {
                globalState.getLogger().getCurrentFileWriter().flush();
            }
            catch (IOException e) {
                e.printStackTrace();
            }
        }
        SQLQueryAdapter q = new SQLQueryAdapter("EXPLAIN FORMAT=brief " + selectStr);
        try (SQLancerResultSet rs = q.executeAndGet(globalState, new String[0]);){
            if (rs != null) {
                while (rs.next()) {
                    String targetQueryPlan = rs.getString(1).replace("├─", "").replace("└─", "").replace("│", "").trim() + ";";
                    queryPlan = (String)queryPlan + targetQueryPlan;
                }
            }
        }
        catch (Throwable e) {
            e.printStackTrace();
        }
        return queryPlan;
    }

    @Override
    protected double[] initializeWeightedAverageReward() {
        return new double[Action.values().length];
    }

    @Override
    protected void executeMutator(int index, TiDBGlobalState globalState) throws Exception {
        SQLQueryAdapter queryMutateTable = Action.values()[index].getQuery(globalState);
        globalState.executeStatement(queryMutateTable, new String[0]);
    }

    @Override
    public boolean addRowsToAllTables(TiDBGlobalState globalState) throws Exception {
        return true;
    }

    public static class TiDBGlobalState
    extends SQLGlobalState<TiDBOptions, TiDBSchema> {
        @Override
        protected TiDBSchema readSchema() throws SQLException {
            return TiDBSchema.fromConnection((SQLConnection)this.getConnection(), this.getDatabaseName());
        }
    }

    public static enum Action implements AbstractAction<TiDBGlobalState>
    {
        CREATE_TABLE(TiDBTableGenerator::createRandomTableStatement),
        CREATE_INDEX(TiDBIndexGenerator::getQuery),
        INSERT(TiDBInsertGenerator::getQuery),
        ALTER_TABLE(TiDBAlterTableGenerator::getQuery),
        TRUNCATE(g -> new SQLQueryAdapter("TRUNCATE " + ((TiDBSchema)g.getSchema()).getRandomTable(t -> !t.isView()).getName())),
        UPDATE(TiDBUpdateGenerator::getQuery),
        DELETE(TiDBDeleteGenerator::getQuery),
        SET(TiDBSetGenerator::getQuery),
        ADMIN_CHECKSUM_TABLE(g -> new SQLQueryAdapter("ADMIN CHECKSUM TABLE " + ((TiDBSchema.TiDBTable)((TiDBSchema)g.getSchema()).getRandomTable()).getName())),
        ANALYZE_TABLE(TiDBAnalyzeTableGenerator::getQuery);

        private final SQLQueryProvider<TiDBGlobalState> sqlQueryProvider;

        private Action(SQLQueryProvider<TiDBGlobalState> sqlQueryProvider) {
            this.sqlQueryProvider = sqlQueryProvider;
        }

        public SQLQueryAdapter getQuery(TiDBGlobalState state) throws Exception {
            return this.sqlQueryProvider.getQuery(state);
        }
    }
}

