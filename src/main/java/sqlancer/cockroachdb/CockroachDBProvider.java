/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb;

import com.google.auto.service.AutoService;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.DatabaseProvider;
import sqlancer.IgnoreMeException;
import sqlancer.Main;
import sqlancer.MainOptions;
import sqlancer.Randomly;
import sqlancer.SQLConnection;
import sqlancer.SQLGlobalState;
import sqlancer.SQLProviderAdapter;
import sqlancer.cockroachdb.CockroachDBErrors;
import sqlancer.cockroachdb.CockroachDBOptions;
import sqlancer.cockroachdb.CockroachDBSchema;
import sqlancer.cockroachdb.gen.CockroachDBCommentOnGenerator;
import sqlancer.cockroachdb.gen.CockroachDBCreateStatisticsGenerator;
import sqlancer.cockroachdb.gen.CockroachDBDeleteGenerator;
import sqlancer.cockroachdb.gen.CockroachDBDropTableGenerator;
import sqlancer.cockroachdb.gen.CockroachDBDropViewGenerator;
import sqlancer.cockroachdb.gen.CockroachDBIndexGenerator;
import sqlancer.cockroachdb.gen.CockroachDBInsertGenerator;
import sqlancer.cockroachdb.gen.CockroachDBRandomQuerySynthesizer;
import sqlancer.cockroachdb.gen.CockroachDBSetClusterSettingGenerator;
import sqlancer.cockroachdb.gen.CockroachDBSetSessionGenerator;
import sqlancer.cockroachdb.gen.CockroachDBShowGenerator;
import sqlancer.cockroachdb.gen.CockroachDBTableGenerator;
import sqlancer.cockroachdb.gen.CockroachDBTruncateGenerator;
import sqlancer.cockroachdb.gen.CockroachDBUpdateGenerator;
import sqlancer.cockroachdb.gen.CockroachDBViewGenerator;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.common.query.SQLQueryProvider;
import sqlancer.common.query.SQLancerResultSet;

@AutoService(value={DatabaseProvider.class})
public class CockroachDBProvider
extends SQLProviderAdapter<CockroachDBProvider.CockroachDBGlobalState, CockroachDBOptions> {
    public CockroachDBProvider() {
        super(CockroachDBGlobalState.class, CockroachDBOptions.class);
    }

    @Override
    public void generateDatabase(CockroachDBGlobalState globalState) throws Exception {
        Main.QueryManager<SQLConnection> manager = globalState.getManager();
        MainOptions options = globalState.getOptions();
        ArrayList<String> standardSettings = new ArrayList<String>();
        standardSettings.add("--Don't send automatic bug reports");
        standardSettings.add("SET CLUSTER SETTING debug.panic_on_failed_assertions = true;");
        standardSettings.add("SET CLUSTER SETTING diagnostics.reporting.enabled    = false;");
        standardSettings.add("SET CLUSTER SETTING diagnostics.reporting.send_crash_reports = false;");
        standardSettings.add("-- Disable the collection of metrics and hope that it helps performance");
        standardSettings.add("SET CLUSTER SETTING sql.metrics.statement_details.enabled = 'off'");
        standardSettings.add("SET CLUSTER SETTING sql.metrics.statement_details.plan_collection.enabled = 'off'");
        standardSettings.add("SET CLUSTER SETTING sql.stats.automatic_collection.enabled = 'off'");
        standardSettings.add("SET CLUSTER SETTING timeseries.storage.enabled = 'off'");
        if (((CockroachDBOptions)globalState.getDbmsSpecificOptions()).testHashIndexes) {
            standardSettings.add("set experimental_enable_hash_sharded_indexes='on';");
        }
        if (((CockroachDBOptions)globalState.getDbmsSpecificOptions()).testTempTables) {
            standardSettings.add("SET experimental_enable_temp_tables = 'on'");
        }
        for (String s : standardSettings) {
            manager.execute(new SQLQueryAdapter(s), new String[0]);
        }
        for (int i = 0; i < Randomly.fromOptions(2); ++i) {
            boolean success = false;
            do {
                try {
                    SQLQueryAdapter q = CockroachDBTableGenerator.generate(globalState);
                    success = globalState.executeStatement(q, new String[0]);
                }
                catch (IgnoreMeException q) {
                    // empty catch block
                }
            } while (!success);
        }
        int[] nrRemaining = new int[Action.values().length];
        ArrayList<Action> actions = new ArrayList<Action>();
        int total = 0;
        for (int i = 0; i < Action.values().length; ++i) {
            Action action = Action.values()[i];
            int nrPerformed = 0;
            switch (action) {
                case INSERT: {
                    nrPerformed = globalState.getRandomly().getInteger(0, options.getMaxNumberInserts());
                    break;
                }
                case UPDATE: 
                case SPLIT: {
                    nrPerformed = globalState.getRandomly().getInteger(0, 3);
                    break;
                }
                case EXPLAIN: {
                    nrPerformed = globalState.getRandomly().getInteger(0, 10);
                    break;
                }
                case SHOW: 
                case TRUNCATE: 
                case DELETE: 
                case CREATE_STATISTICS: {
                    nrPerformed = globalState.getRandomly().getInteger(0, 2);
                    break;
                }
                case CREATE_VIEW: {
                    nrPerformed = globalState.getRandomly().getInteger(0, 2);
                    break;
                }
                case SET_SESSION: 
                case SET_CLUSTER_SETTING: {
                    nrPerformed = globalState.getRandomly().getInteger(0, 3);
                    break;
                }
                case CREATE_INDEX: {
                    nrPerformed = globalState.getRandomly().getInteger(0, 10);
                    break;
                }
                case COMMENT_ON: 
                case SCRUB: {
                    nrPerformed = 0;
                    break;
                }
                case TRANSACTION: 
                case CREATE_TABLE: 
                case DROP_TABLE: 
                case DROP_VIEW: {
                    nrPerformed = 0;
                    break;
                }
                default: {
                    throw new AssertionError((Object)action);
                }
            }
            if (nrPerformed != 0) {
                actions.add(action);
            }
            nrRemaining[action.ordinal()] = nrPerformed;
            total += nrPerformed;
        }
        while (total != 0) {
            Enum nextAction = null;
            int selection = globalState.getRandomly().getInteger(0, total);
            int previousRange = 0;
            for (int i = 0; i < nrRemaining.length; ++i) {
                if (previousRange <= selection && selection < previousRange + nrRemaining[i]) {
                    nextAction = Action.values()[i];
                    break;
                }
                previousRange += nrRemaining[i];
            }
            assert (nextAction != null);
            assert (nrRemaining[nextAction.ordinal()] > 0);
            int n = nextAction.ordinal();
            nrRemaining[n] = nrRemaining[n] - 1;
            SQLQueryAdapter query = null;
            try {
                boolean success;
                int nrTries = 0;
                while (!(success = globalState.executeStatement(query = ((Action)nextAction).getQuery(globalState), new String[0])) && nrTries++ < 1000) {
                }
            }
            catch (IgnoreMeException ignoreMeException) {
                // empty catch block
            }
            if (query != null && query.couldAffectSchema() && ((CockroachDBSchema)globalState.getSchema()).getDatabaseTables().isEmpty()) {
                throw new IgnoreMeException();
            }
            --total;
        }
        if (((CockroachDBOptions)globalState.getDbmsSpecificOptions()).getTestOracleFactory().stream().anyMatch(o -> o == CockroachDBOptions.CockroachDBOracleFactory.CERT)) {
            ExpectedErrors errors = new ExpectedErrors();
            CockroachDBErrors.addExpressionErrors(errors);
            for (CockroachDBSchema.CockroachDBTable table : ((CockroachDBSchema)globalState.getSchema()).getDatabaseTables()) {
                globalState.executeStatement(new SQLQueryAdapter("ANALYZE " + table.getName() + ";", errors), new String[0]);
            }
        }
    }

    @Override
    public SQLConnection createDatabase(CockroachDBGlobalState globalState) throws SQLException {
        String host = globalState.getOptions().getHost();
        int port = globalState.getOptions().getPort();
        if (host == null) {
            host = "localhost";
        }
        if (port == -1) {
            port = 26257;
        }
        String databaseName = globalState.getDatabaseName();
        String url = String.format("jdbc:postgresql://%s:%d/test", host, port);
        Connection con = DriverManager.getConnection(url, globalState.getOptions().getUserName(), globalState.getOptions().getPassword());
        globalState.getState().logStatement("USE test");
        globalState.getState().logStatement("DROP DATABASE IF EXISTS " + databaseName + " CASCADE");
        String createDatabaseCommand = "CREATE DATABASE " + databaseName;
        globalState.getState().logStatement(createDatabaseCommand);
        globalState.getState().logStatement("USE " + databaseName);
        try (Statement s = con.createStatement();){
            s.execute("DROP DATABASE IF EXISTS " + databaseName);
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
        con.close();
        con = DriverManager.getConnection(String.format("jdbc:postgresql://%s:%d/%s", host, port, databaseName), globalState.getOptions().getUserName(), globalState.getOptions().getPassword());
        return new SQLConnection(con);
    }

    @Override
    public String getDBMSName() {
        return "cockroachdb";
    }

    @Override
    public String getQueryPlan(String selectStr, CockroachDBGlobalState globalState) throws Exception {
        String queryPlan = "";
        String explainQuery = "EXPLAIN (OPT) " + selectStr;
        if (globalState.getOptions().logEachSelect()) {
            globalState.getLogger().writeCurrent(explainQuery);
            try {
                globalState.getLogger().getCurrentFileWriter().flush();
            }
            catch (IOException e) {
                e.printStackTrace();
            }
        }
        SQLQueryAdapter q = new SQLQueryAdapter(explainQuery);
        boolean afterProjection = false;
        try (SQLancerResultSet rs = q.executeAndGet(globalState, new String[0]);){
            if (rs != null) {
                while (rs.next()) {
                    String targetQueryPlan = rs.getString(1).replace("└──", "").replace("├──", "").replace("│", "").trim() + ";";
                    if (afterProjection) {
                        afterProjection = false;
                        continue;
                    }
                    if (targetQueryPlan.startsWith("projections")) {
                        afterProjection = true;
                    }
                    if (targetQueryPlan.contains(">") || targetQueryPlan.contains("<") || targetQueryPlan.contains("=") || targetQueryPlan.contains("*") || targetQueryPlan.contains("+") || targetQueryPlan.contains("'")) continue;
                    queryPlan = (String)queryPlan + targetQueryPlan;
                }
            }
        }
        catch (AssertionError e) {
            throw new AssertionError((Object)("Explain failed: " + explainQuery));
        }
        return queryPlan;
    }

    @Override
    protected double[] initializeWeightedAverageReward() {
        return new double[Action.values().length];
    }

    @Override
    protected void executeMutator(int index, CockroachDBGlobalState globalState) throws Exception {
        SQLQueryAdapter queryMutateTable = Action.values()[index].getQuery(globalState);
        globalState.executeStatement(queryMutateTable, new String[0]);
    }

    @Override
    public boolean addRowsToAllTables(CockroachDBGlobalState globalState) throws Exception {
        List<CockroachDBSchema.CockroachDBTable> tablesNoRow = ((CockroachDBSchema)globalState.getSchema()).getDatabaseTables().stream().filter(t -> t.getNrRows(globalState) == 0L).collect(Collectors.toList());
        for (CockroachDBSchema.CockroachDBTable table : tablesNoRow) {
            SQLQueryAdapter queryAddRows = CockroachDBInsertGenerator.insert(globalState, table);
            globalState.executeStatement(queryAddRows, new String[0]);
        }
        return true;
    }

    public static class CockroachDBGlobalState
    extends SQLGlobalState<CockroachDBOptions, CockroachDBSchema> {
        @Override
        protected CockroachDBSchema readSchema() throws SQLException {
            return CockroachDBSchema.fromConnection((SQLConnection)this.getConnection(), this.getDatabaseName());
        }
    }

    public static enum Action {
        CREATE_TABLE(CockroachDBTableGenerator::generate),
        CREATE_INDEX(CockroachDBIndexGenerator::create),
        CREATE_VIEW(CockroachDBViewGenerator::generate),
        CREATE_STATISTICS(CockroachDBCreateStatisticsGenerator::create),
        INSERT(CockroachDBInsertGenerator::insert),
        UPDATE(CockroachDBUpdateGenerator::gen),
        SET_SESSION(CockroachDBSetSessionGenerator::create),
        SET_CLUSTER_SETTING(CockroachDBSetClusterSettingGenerator::create),
        DELETE(CockroachDBDeleteGenerator::delete),
        TRUNCATE(CockroachDBTruncateGenerator::truncate),
        DROP_TABLE(CockroachDBDropTableGenerator::drop),
        DROP_VIEW(CockroachDBDropViewGenerator::drop),
        COMMENT_ON(CockroachDBCommentOnGenerator::comment),
        SHOW(CockroachDBShowGenerator::show),
        TRANSACTION(g -> {
            String s = Randomly.fromOptions("BEGIN", "ROLLBACK", "COMMIT");
            return new SQLQueryAdapter(s, ExpectedErrors.from("there is no transaction in progress", "there is already a transaction in progress", "current transaction is aborted"));
        }),
        EXPLAIN(g -> {
            StringBuilder sb = new StringBuilder("EXPLAIN ");
            ExpectedErrors errors = new ExpectedErrors();
            if (Randomly.getBoolean()) {
                sb.append("(");
                sb.append(Randomly.fromOptions("VERBOSE", "TYPES", "OPT", "DISTSQL", "VEC"));
                sb.append(") ");
                errors.add("cannot set EXPLAIN mode more than once");
                errors.add("unable to vectorize execution plan");
                errors.add("unsupported type");
                errors.add("vectorize is set to 'off'");
            }
            sb.append(CockroachDBRandomQuerySynthesizer.generate(g, Randomly.smallNumber() + 1));
            CockroachDBErrors.addExpressionErrors(errors);
            return new SQLQueryAdapter(sb.toString(), errors);
        }),
        SCRUB(g -> new SQLQueryAdapter("EXPERIMENTAL SCRUB table " + ((CockroachDBSchema)g.getSchema()).getRandomTable(t -> !t.isView()).getName(), ExpectedErrors.from("scrub-fk: column \"t.rowid\" does not exist", "check-constraint: cannot access temporary tables of other sessions"))),
        SPLIT(g -> {
            StringBuilder sb = new StringBuilder("ALTER INDEX ");
            CockroachDBSchema.CockroachDBTable randomTable = (CockroachDBSchema.CockroachDBTable)((CockroachDBSchema)g.getSchema()).getRandomTable();
            sb.append(randomTable.getName());
            sb.append("@");
            sb.append(randomTable.getRandomIndex());
            if (Randomly.getBoolean()) {
                sb.append(" SPLIT AT VALUES (true), (false);");
            } else {
                sb.append(" SPLIT AT VALUES (NULL);");
            }
            return new SQLQueryAdapter(sb.toString(), ExpectedErrors.from("must be of type"));
        });

        private final SQLQueryProvider<CockroachDBGlobalState> sqlQueryProvider;

        private Action(SQLQueryProvider<CockroachDBGlobalState> sqlQueryProvider) {
            this.sqlQueryProvider = sqlQueryProvider;
        }

        public SQLQueryAdapter getQuery(CockroachDBGlobalState state) throws Exception {
            return this.sqlQueryProvider.getQuery(state);
        }
    }
}

