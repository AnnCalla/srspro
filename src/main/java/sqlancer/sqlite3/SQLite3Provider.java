/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3;

import com.google.auto.service.AutoService;
import java.io.File;
import java.io.IOException;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.AbstractAction;
import sqlancer.DatabaseProvider;
import sqlancer.GlobalState;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.SQLConnection;
import sqlancer.SQLProviderAdapter;
import sqlancer.StatementExecutor;
import sqlancer.common.DBMSCommon;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.common.query.SQLQueryProvider;
import sqlancer.common.query.SQLancerResultSet;
import sqlancer.sqlite3.SQLite3Errors;
import sqlancer.sqlite3.SQLite3GlobalState;
import sqlancer.sqlite3.SQLite3Options;
import sqlancer.sqlite3.SQLite3OracleFactory;
import sqlancer.sqlite3.SQLite3SpecialStringGenerator;
import sqlancer.sqlite3.gen.SQLite3AnalyzeGenerator;
import sqlancer.sqlite3.gen.SQLite3CreateVirtualRtreeTabelGenerator;
import sqlancer.sqlite3.gen.SQLite3ExplainGenerator;
import sqlancer.sqlite3.gen.SQLite3PragmaGenerator;
import sqlancer.sqlite3.gen.SQLite3ReindexGenerator;
import sqlancer.sqlite3.gen.SQLite3TransactionGenerator;
import sqlancer.sqlite3.gen.SQLite3VacuumGenerator;
import sqlancer.sqlite3.gen.SQLite3VirtualFTSTableCommandGenerator;
import sqlancer.sqlite3.gen.ddl.SQLite3AlterTable;
import sqlancer.sqlite3.gen.ddl.SQLite3CreateTriggerGenerator;
import sqlancer.sqlite3.gen.ddl.SQLite3CreateVirtualFTSTableGenerator;
import sqlancer.sqlite3.gen.ddl.SQLite3DropIndexGenerator;
import sqlancer.sqlite3.gen.ddl.SQLite3DropTableGenerator;
import sqlancer.sqlite3.gen.ddl.SQLite3IndexGenerator;
import sqlancer.sqlite3.gen.ddl.SQLite3TableGenerator;
import sqlancer.sqlite3.gen.ddl.SQLite3ViewGenerator;
import sqlancer.sqlite3.gen.dml.SQLite3DeleteGenerator;
import sqlancer.sqlite3.gen.dml.SQLite3InsertGenerator;
import sqlancer.sqlite3.gen.dml.SQLite3StatTableGenerator;
import sqlancer.sqlite3.gen.dml.SQLite3UpdateGenerator;
import sqlancer.sqlite3.schema.SQLite3Schema;

@AutoService(value={DatabaseProvider.class})
public class SQLite3Provider
extends SQLProviderAdapter<SQLite3GlobalState, SQLite3Options> {
    public static boolean allowFloatingPointFp = true;
    public static boolean mustKnowResult;
    private static final List<String> DEFAULT_PRAGMAS;

    public SQLite3Provider() {
        super(SQLite3GlobalState.class, SQLite3Options.class);
    }

    private static int mapActions(SQLite3GlobalState globalState, Action a) {
        int nrPerformed = 0;
        Randomly r = globalState.getRandomly();
        switch (a) {
            case CREATE_VIEW: {
                nrPerformed = r.getInteger(0, 2);
                break;
            }
            case DELETE: 
            case DROP_VIEW: 
            case DROP_INDEX: {
                nrPerformed = r.getInteger(0, 0);
                break;
            }
            case ALTER: {
                nrPerformed = r.getInteger(0, 0);
                break;
            }
            case EXPLAIN: 
            case CREATE_TRIGGER: 
            case DROP_TABLE: {
                nrPerformed = r.getInteger(0, 0);
                break;
            }
            case VACUUM: 
            case CHECK_RTREE_TABLE: {
                nrPerformed = r.getInteger(0, 3);
                break;
            }
            case INSERT: {
                nrPerformed = r.getInteger(0, globalState.getOptions().getMaxNumberInserts());
                break;
            }
            case MANIPULATE_STAT_TABLE: {
                nrPerformed = r.getInteger(0, 5);
                break;
            }
            case CREATE_INDEX: {
                nrPerformed = r.getInteger(0, 5);
                break;
            }
            case VIRTUAL_TABLE_ACTION: 
            case UPDATE: {
                nrPerformed = r.getInteger(0, 30);
                break;
            }
            case PRAGMA: {
                nrPerformed = r.getInteger(0, 20);
                break;
            }
            case CREATE_TABLE: 
            case CREATE_VIRTUALTABLE: 
            case CREATE_RTREETABLE: {
                nrPerformed = 0;
                break;
            }
            default: {
                nrPerformed = r.getInteger(1, 10);
            }
        }
        return nrPerformed;
    }

    @Override
    public void generateDatabase(SQLite3GlobalState globalState) throws Exception {
        Randomly r = new Randomly(SQLite3SpecialStringGenerator::generate);
        globalState.setRandomly(r);
        if (((SQLite3Options)globalState.getDbmsSpecificOptions()).generateDatabase) {
            SQLQueryAdapter tableQuery;
            this.addSensiblePragmaDefaults(globalState);
            int nrTablesToCreate = 1;
            if (Randomly.getBoolean()) {
                ++nrTablesToCreate;
            }
            while (Randomly.getBooleanWithSmallProbability()) {
                ++nrTablesToCreate;
            }
            int i = 0;
            do {
                tableQuery = this.getTableQuery(globalState, i++);
                globalState.executeStatement(tableQuery, new String[0]);
            } while (((SQLite3Schema)globalState.getSchema()).getDatabaseTables().size() < nrTablesToCreate);
            assert (((SQLite3Schema)globalState.getSchema()).getTables().getTables().size() == nrTablesToCreate);
            this.checkTablesForGeneratedColumnLoops(globalState);
            if (((SQLite3Options)globalState.getDbmsSpecificOptions()).testDBStats && Randomly.getBooleanWithSmallProbability()) {
                tableQuery = new SQLQueryAdapter("CREATE VIRTUAL TABLE IF NOT EXISTS stat USING dbstat(main)");
                globalState.executeStatement(tableQuery, new String[0]);
            }
            StatementExecutor<SQLite3GlobalState, Action> se = new StatementExecutor<>(globalState, Action.values(), SQLite3Provider::mapActions, q -> {
                if (q.couldAffectSchema() && ((SQLite3Schema)globalState.getSchema()).getDatabaseTables().isEmpty()) {
                    throw new IgnoreMeException();
                }
            });
            se.executeStatements();
            SQLQueryAdapter query = SQLite3TransactionGenerator.generateCommit(globalState);
            globalState.executeStatement(query, new String[0]);
            query = SQLite3TransactionGenerator.generateRollbackTransaction(globalState);
            globalState.executeStatement(query, new String[0]);
        }
    }

    private void checkTablesForGeneratedColumnLoops(SQLite3GlobalState globalState) throws Exception {
        for (SQLite3Schema.SQLite3Table table : ((SQLite3Schema)globalState.getSchema()).getDatabaseTables()) {
            SQLQueryAdapter q = new SQLQueryAdapter("SELECT * FROM " + table.getName(), ExpectedErrors.from("needs an odd number of arguments", " requires an even number of arguments", "generated column loop", "integer overflow", "malformed JSON", "JSON cannot hold BLOB values", "JSON path error", "labels must be TEXT", "table does not support scanning"));
            if (q.execute(globalState, new String[0])) continue;
            throw new IgnoreMeException();
        }
    }

    private SQLQueryAdapter getTableQuery(SQLite3GlobalState globalState, int i) throws AssertionError {
        SQLQueryAdapter tableQuery;
        ArrayList<TableType> options = new ArrayList<TableType>(Arrays.asList(TableType.values()));
        if (!((SQLite3Options)globalState.getDbmsSpecificOptions()).testFts) {
            options.remove((Object)TableType.FTS);
        }
        if (!((SQLite3Options)globalState.getDbmsSpecificOptions()).testRtree) {
            options.remove((Object)TableType.RTREE);
        }
        switch (Randomly.fromList(options)) {
            case NORMAL: {
                String tableName = DBMSCommon.createTableName(i);
                tableQuery = SQLite3TableGenerator.createTableStatement(tableName, globalState);
                break;
            }
            case FTS: {
                String ftsTableName = "v" + DBMSCommon.createTableName(i);
                tableQuery = SQLite3CreateVirtualFTSTableGenerator.createTableStatement(ftsTableName, globalState.getRandomly());
                break;
            }
            case RTREE: {
                String rTreeTableName = "rt" + i;
                tableQuery = SQLite3CreateVirtualRtreeTabelGenerator.createTableStatement(rTreeTableName, globalState);
                break;
            }
            default: {
                throw new AssertionError();
            }
        }
        return tableQuery;
    }

    private void addSensiblePragmaDefaults(SQLite3GlobalState globalState) throws Exception {
        ArrayList<String> pragmasToExecute = new ArrayList<String>();
        if (!Randomly.getBooleanWithSmallProbability()) {
            pragmasToExecute.addAll(DEFAULT_PRAGMAS);
        }
        if (Randomly.getBoolean() && ((SQLite3Options)globalState.getDbmsSpecificOptions()).oracles != SQLite3OracleFactory.PQS) {
            pragmasToExecute.add("PRAGMA case_sensitive_like=ON;");
        }
        if (Randomly.getBoolean() && ((SQLite3Options)globalState.getDbmsSpecificOptions()).oracles != SQLite3OracleFactory.PQS) {
            pragmasToExecute.add(String.format("PRAGMA encoding = '%s';", Randomly.fromOptions("UTF-8", "UTF-16", "UTF-16le", "UTF-16be")));
        }
        for (String s : pragmasToExecute) {
            globalState.executeStatement(new SQLQueryAdapter(s), new String[0]);
        }
    }

    @Override
    public SQLConnection createDatabase(SQLite3GlobalState globalState) throws SQLException {
        File dataBase;
        File dir = new File("." + File.separator + "databases");
        if (!dir.exists()) {
            dir.mkdir();
        }
        if ((dataBase = new File(dir, globalState.getDatabaseName() + ".db")).exists() && ((SQLite3Options)globalState.getDbmsSpecificOptions()).deleteIfExists) {
            dataBase.delete();
        }
        String url = "jdbc:sqlite:" + dataBase.getAbsolutePath();
        return new SQLConnection(DriverManager.getConnection(url));
    }

    @Override
    public String getDBMSName() {
        return "sqlite3";
    }

    @Override
    public String getQueryPlan(String selectStr, SQLite3GlobalState globalState) throws Exception {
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
        ExpectedErrors errors = new ExpectedErrors();
        SQLite3Errors.addExpectedExpressionErrors(errors);
        SQLite3Errors.addMatchQueryErrors(errors);
        SQLite3Errors.addQueryErrors(errors);
        SQLite3Errors.addInsertUpdateErrors(errors);
        SQLQueryAdapter q = new SQLQueryAdapter(SQLite3ExplainGenerator.explain(selectStr), errors);
        try (SQLancerResultSet rs = q.executeAndGet(globalState, new String[0]);){
            if (rs != null) {
                while (rs.next()) {
                    queryPlan = (String)queryPlan + rs.getString(4) + ";";
                }
            }
        }
        catch (AssertionError | SQLException e) {
            queryPlan = "";
        }
        return queryPlan;
    }

    @Override
    protected double[] initializeWeightedAverageReward() {
        return new double[Action.values().length];
    }

    @Override
    protected void executeMutator(int index, SQLite3GlobalState globalState) throws Exception {
        SQLQueryAdapter queryMutateTable = Action.values()[index].getQuery(globalState);
        globalState.executeStatement(queryMutateTable, new String[0]);
    }

    @Override
    protected boolean addRowsToAllTables(SQLite3GlobalState globalState) throws Exception {
        List<SQLite3Schema.SQLite3Table> tablesNoRow = ((SQLite3Schema)globalState.getSchema()).getDatabaseTables().stream().filter(t -> t.getNrRows(globalState) == 0L).collect(Collectors.toList());
        for (SQLite3Schema.SQLite3Table table : tablesNoRow) {
            SQLQueryAdapter queryAddRows = SQLite3InsertGenerator.insertRow(globalState, table);
            globalState.executeStatement(queryAddRows, new String[0]);
        }
        return true;
    }

    static {
        DEFAULT_PRAGMAS = Arrays.asList("PRAGMA cache_size = 50000;", "PRAGMA temp_store=MEMORY;", "PRAGMA synchronous=off;");
    }

    private static enum TableType {
        NORMAL,
        FTS,
        RTREE;

    }

    public static enum Action implements AbstractAction<SQLite3GlobalState>
    {
        PRAGMA(SQLite3PragmaGenerator::insertPragma),
        CREATE_INDEX(SQLite3IndexGenerator::insertIndex),
        CREATE_VIEW(SQLite3ViewGenerator::generate),
        CREATE_TRIGGER(SQLite3CreateTriggerGenerator::create),
        CREATE_TABLE(SQLite3TableGenerator::createRandomTableStatement),
        CREATE_VIRTUALTABLE(SQLite3CreateVirtualFTSTableGenerator::createRandomTableStatement),
        CREATE_RTREETABLE(SQLite3CreateVirtualRtreeTabelGenerator::createRandomTableStatement),
        INSERT(SQLite3InsertGenerator::insertRow),
        DELETE(SQLite3DeleteGenerator::deleteContent),
        ALTER(SQLite3AlterTable::alterTable),
        UPDATE(SQLite3UpdateGenerator::updateRow),
        DROP_INDEX(SQLite3DropIndexGenerator::dropIndex),
        DROP_TABLE(SQLite3DropTableGenerator::dropTable),
        DROP_VIEW(SQLite3ViewGenerator::dropView),
        VACUUM(SQLite3VacuumGenerator::executeVacuum),
        REINDEX(SQLite3ReindexGenerator::executeReindex),
        ANALYZE(SQLite3AnalyzeGenerator::generateAnalyze),
        EXPLAIN(SQLite3ExplainGenerator::explain),
        CHECK_RTREE_TABLE(g -> {
            SQLite3Schema.SQLite3Table table = ((SQLite3Schema)g.getSchema()).getRandomTableOrBailout(t -> t.getName().startsWith("r"));
            String format = String.format("SELECT rtreecheck('%s');", table.getName());
            return new SQLQueryAdapter(format, ExpectedErrors.from("The database file is locked"));
        }),
        VIRTUAL_TABLE_ACTION(SQLite3VirtualFTSTableCommandGenerator::create),
        MANIPULATE_STAT_TABLE(SQLite3StatTableGenerator::getQuery),
        TRANSACTION_START(SQLite3TransactionGenerator::generateBeginTransaction){

            @Override
            public boolean canBeRetried() {
                return false;
            }
        }
        ,
        ROLLBACK_TRANSACTION(SQLite3TransactionGenerator::generateRollbackTransaction){

            @Override
            public boolean canBeRetried() {
                return false;
            }
        }
        ,
        COMMIT(SQLite3TransactionGenerator::generateCommit){

            @Override
            public boolean canBeRetried() {
                return false;
            }
        };

        private final SQLQueryProvider<SQLite3GlobalState> sqlQueryProvider;

        private Action(SQLQueryProvider<SQLite3GlobalState> sqlQueryProvider) {
            this.sqlQueryProvider = sqlQueryProvider;
        }

        public SQLQueryAdapter getQuery(SQLite3GlobalState state) throws Exception {
            return this.sqlQueryProvider.getQuery(state);
        }
    }
}

