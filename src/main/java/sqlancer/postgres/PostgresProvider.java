/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres;

import com.google.auto.service.AutoService;
import java.net.URI;
import java.net.URISyntaxException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.Properties;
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
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.common.query.SQLQueryProvider;
import sqlancer.common.query.SQLancerResultSet;
import sqlancer.postgres.PostgresGlobalState;
import sqlancer.postgres.PostgresOptions;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.gen.PostgresAlterTableGenerator;
import sqlancer.postgres.gen.PostgresAnalyzeGenerator;
import sqlancer.postgres.gen.PostgresClusterGenerator;
import sqlancer.postgres.gen.PostgresCommentGenerator;
import sqlancer.postgres.gen.PostgresDeleteGenerator;
import sqlancer.postgres.gen.PostgresDiscardGenerator;
import sqlancer.postgres.gen.PostgresDropIndexGenerator;
import sqlancer.postgres.gen.PostgresIndexGenerator;
import sqlancer.postgres.gen.PostgresInsertGenerator;
import sqlancer.postgres.gen.PostgresNotifyGenerator;
import sqlancer.postgres.gen.PostgresReindexGenerator;
import sqlancer.postgres.gen.PostgresSequenceGenerator;
import sqlancer.postgres.gen.PostgresSetGenerator;
import sqlancer.postgres.gen.PostgresStatisticsGenerator;
import sqlancer.postgres.gen.PostgresTableGenerator;
import sqlancer.postgres.gen.PostgresTransactionGenerator;
import sqlancer.postgres.gen.PostgresTruncateGenerator;
import sqlancer.postgres.gen.PostgresUpdateGenerator;
import sqlancer.postgres.gen.PostgresVacuumGenerator;
import sqlancer.postgres.gen.PostgresViewGenerator;

@AutoService(value={DatabaseProvider.class})
public class PostgresProvider
extends SQLProviderAdapter<PostgresGlobalState, PostgresOptions> {
    public static boolean generateOnlyKnown;
    protected String entryURL;
    protected String username;
    protected String password;
    protected String entryPath;
    protected String host;
    protected int port;
    protected String testURL;
    protected String databaseName;
    protected String createDatabaseCommand;
    protected String extensionsList;

    public PostgresProvider() {
        super(PostgresGlobalState.class, PostgresOptions.class);
    }

    protected PostgresProvider(Class<PostgresGlobalState> globalClass, Class<PostgresOptions> optionClass) {
        super(globalClass, optionClass);
    }

    protected static int mapActions(PostgresGlobalState globalState, Action a) {
        int nrPerformed;
        Randomly r = globalState.getRandomly();
        switch (a) {
            case CREATE_INDEX: 
            case CLUSTER: {
                nrPerformed = r.getInteger(0, 3);
                break;
            }
            case CREATE_STATISTICS: {
                nrPerformed = r.getInteger(0, 5);
                break;
            }
            case DISCARD: 
            case DROP_INDEX: {
                nrPerformed = r.getInteger(0, 5);
                break;
            }
            case COMMIT: {
                nrPerformed = r.getInteger(0, 0);
                break;
            }
            case ALTER_TABLE: {
                nrPerformed = r.getInteger(0, 5);
                break;
            }
            case REINDEX: 
            case RESET: {
                nrPerformed = r.getInteger(0, 3);
                break;
            }
            case DELETE: 
            case RESET_ROLE: 
            case SET: {
                nrPerformed = r.getInteger(0, 5);
                break;
            }
            case ANALYZE: {
                nrPerformed = r.getInteger(0, 3);
                break;
            }
            case VACUUM: 
            case SET_CONSTRAINTS: 
            case COMMENT_ON: 
            case NOTIFY: 
            case LISTEN: 
            case UNLISTEN: 
            case CREATE_SEQUENCE: 
            case DROP_STATISTICS: 
            case TRUNCATE: {
                nrPerformed = r.getInteger(0, 2);
                break;
            }
            case CREATE_VIEW: {
                nrPerformed = r.getInteger(0, 2);
                break;
            }
            case UPDATE: {
                nrPerformed = r.getInteger(0, 10);
                break;
            }
            case INSERT: {
                nrPerformed = r.getInteger(0, globalState.getOptions().getMaxNumberInserts());
                break;
            }
            default: {
                throw new AssertionError(a);
            }
        }
        return nrPerformed;
    }

    @Override
    public void generateDatabase(PostgresGlobalState globalState) throws Exception {
        this.readFunctions(globalState);
        this.createTables(globalState, Randomly.fromOptions(4, 5, 6));
        this.prepareTables(globalState);
        this.extensionsList = ((PostgresOptions)globalState.getDbmsSpecificOptions()).extensions;
        if (!this.extensionsList.isEmpty()) {
            String[] extensionNames = this.extensionsList.split(",");
            globalState.executeStatement(new SQLQueryAdapter("CREATE SCHEMA extensions;", true), new String[0]);
            for (int i = 0; i < extensionNames.length; ++i) {
                globalState.executeStatement(new SQLQueryAdapter("CREATE EXTENSION " + extensionNames[i] + " WITH SCHEMA extensions;", true), new String[0]);
            }
        }
    }

    @Override
    public SQLConnection createDatabase(PostgresGlobalState globalState) throws SQLException {
        if (((PostgresOptions)globalState.getDbmsSpecificOptions()).getTestOracleFactory().stream().anyMatch(o -> o == PostgresOptions.PostgresOracleFactory.PQS)) {
            generateOnlyKnown = true;
        }
        this.username = globalState.getOptions().getUserName();
        this.password = globalState.getOptions().getPassword();
        this.host = globalState.getOptions().getHost();
        this.port = globalState.getOptions().getPort();
        this.entryPath = "/test";
        this.entryURL = ((PostgresOptions)globalState.getDbmsSpecificOptions()).connectionURL;
        if (this.entryURL.startsWith("jdbc:")) {
            this.entryURL = this.entryURL.substring(5);
        }
        String entryDatabaseName = this.entryPath.substring(1);
        this.databaseName = globalState.getDatabaseName();
        try {
            URI uri = new URI(this.entryURL);
            String userInfoURI = uri.getUserInfo();
            String pathURI = uri.getPath();
            if (userInfoURI != null) {
                if (userInfoURI.contains(":")) {
                    String[] userInfo = userInfoURI.split(":", 2);
                    this.username = userInfo[0];
                    this.password = userInfo[1];
                } else {
                    this.username = userInfoURI;
                    this.password = null;
                }
                int userInfoIndex = this.entryURL.indexOf(userInfoURI);
                String preUserInfo = this.entryURL.substring(0, userInfoIndex);
                String postUserInfo = this.entryURL.substring(userInfoIndex + userInfoURI.length() + 1);
                this.entryURL = preUserInfo + postUserInfo;
            }
            if (pathURI != null) {
                this.entryPath = pathURI;
            }
            if (this.host == null) {
                this.host = uri.getHost();
            }
            if (this.port == -1) {
                this.port = uri.getPort();
            }
            this.entryURL = String.format("%s://%s:%d/%s", uri.getScheme(), this.host, this.port, entryDatabaseName);
        }
        catch (URISyntaxException e) {
            throw new AssertionError((Object)e);
        }
        Properties connectionProperties = this.connectionProperties(globalState);
        Connection con = DriverManager.getConnection("jdbc:" + this.entryURL, connectionProperties);
        globalState.getState().logStatement(String.format("\\c %s;", entryDatabaseName));
        globalState.getState().logStatement("DROP DATABASE IF EXISTS " + this.databaseName);
        this.createDatabaseCommand = this.getCreateDatabaseCommand(globalState);
        globalState.getState().logStatement(this.createDatabaseCommand);
        try (Statement s = con.createStatement();){
            s.execute("DROP DATABASE IF EXISTS " + this.databaseName);
        }
        Statement s = con.createStatement();
        try {
            s.execute(this.createDatabaseCommand);
        }
        finally {
            if (s != null) {
                s.close();
            }
        }
        con.close();
        int databaseIndex = this.entryURL.indexOf(entryDatabaseName);
        String preDatabaseName = this.entryURL.substring(0, databaseIndex);
        String postDatabaseName = this.entryURL.substring(databaseIndex + entryDatabaseName.length());
        this.testURL = preDatabaseName + this.databaseName + postDatabaseName;
        globalState.getState().logStatement(String.format("\\c %s;", this.databaseName));
        con = DriverManager.getConnection("jdbc:" + this.testURL, connectionProperties);
        return new SQLConnection(con);
    }

    private Properties connectionProperties(PostgresGlobalState globalState) {
        Properties properties = new Properties();
        if (this.username != null) {
            properties.setProperty("user", this.username);
        }
        if (this.password != null) {
            properties.setProperty("password", this.password);
        }
        // Without a read timeout a server that stops answering blocks the worker thread forever.
        int socketTimeout = ((PostgresOptions)globalState.getDbmsSpecificOptions()).getSocketTimeoutSeconds();
        if (socketTimeout > 0) {
            properties.setProperty("socketTimeout", Integer.toString(socketTimeout));
            properties.setProperty("connectTimeout", "30");
            properties.setProperty("tcpKeepAlive", "true");
        }
        return properties;
    }

    protected void readFunctions(PostgresGlobalState globalState) throws SQLException {
        SQLQueryAdapter query = new SQLQueryAdapter("SELECT proname, provolatile FROM pg_proc;");
        SQLancerResultSet rs = query.executeAndGet(globalState, new String[0]);
        while (rs.next()) {
            String functionName = rs.getString(1);
            Character functionType = Character.valueOf(rs.getString(2).charAt(0));
            globalState.addFunctionAndType(functionName, functionType);
        }
    }

    protected void createTables(PostgresGlobalState globalState, int numTables) throws Exception {
        while (((PostgresSchema)globalState.getSchema()).getDatabaseTables().size() < numTables) {
            boolean success = false;
            do {
                try {
                    String tableName = DBMSCommon.createTableName(((PostgresSchema)globalState.getSchema()).getDatabaseTables().size());
                    SQLQueryAdapter createTable = PostgresTableGenerator.generate(tableName, (PostgresSchema)globalState.getSchema(), generateOnlyKnown, globalState);
                    success = globalState.executeStatement(createTable, new String[0]);
                }
                catch (IgnoreMeException ignoreMeException) {
                    // empty catch block
                }
            } while (!success);
        }
    }

    protected void prepareTables(PostgresGlobalState globalState) throws Exception {
        StatementExecutor<PostgresGlobalState, Action> se = new StatementExecutor<>(globalState, Action.values(), PostgresProvider::mapActions, q -> {
            if (((PostgresSchema)globalState.getSchema()).getDatabaseTables().isEmpty()) {
                throw new IgnoreMeException();
            }
        });
        se.executeStatements();
        globalState.executeStatement(new SQLQueryAdapter("COMMIT", true), new String[0]);
        globalState.executeStatement(new SQLQueryAdapter("SET SESSION statement_timeout = 10000;\n"), new String[0]);
    }

    private String getCreateDatabaseCommand(PostgresGlobalState state) {
        StringBuilder sb = new StringBuilder();
        sb.append("CREATE DATABASE " + this.databaseName + " ");
        if (((PostgresOptions)state.getDbmsSpecificOptions()).testCollations) {
            if (Randomly.getBoolean()) {
                if (Randomly.getBoolean()) {
                    sb.append("WITH ENCODING '");
                    sb.append(Randomly.fromOptions("utf8"));
                    sb.append("' ");
                }
                for (String lc : Arrays.asList("LC_COLLATE", "LC_CTYPE")) {
                    if (state.getCollates().isEmpty() || !Randomly.getBoolean()) continue;
                    sb.append(String.format(" %s = '%s'", lc, Randomly.fromList(state.getCollates())));
                }
                sb.append(" TEMPLATE template0");
            }
        } else {
            sb.append("WITH ENCODING 'UTF8' TEMPLATE template0");
        }
        return sb.toString();
    }

    @Override
    public String getDBMSName() {
        return "postgres";
    }

    @Override
    public boolean addRowsToAllTables(PostgresGlobalState globalState) throws Exception {
        List<PostgresSchema.PostgresTable> tablesNoRow = ((PostgresSchema)globalState.getSchema()).getDatabaseTables().stream().filter(t -> t.getNrRows(globalState) == 0L).collect(Collectors.toList());
        for (PostgresSchema.PostgresTable table : tablesNoRow) {
            SQLQueryAdapter queryAddRows = PostgresInsertGenerator.insert(globalState, table);
            globalState.executeStatement(queryAddRows, new String[0]);
        }
        return true;
    }

    public static enum Action implements AbstractAction<PostgresGlobalState>
    {
        ANALYZE(PostgresAnalyzeGenerator::create),
        ALTER_TABLE(g -> PostgresAlterTableGenerator.create(((PostgresSchema)g.getSchema()).getRandomTable(t -> !t.isView()), g, generateOnlyKnown)),
        CLUSTER(PostgresClusterGenerator::create),
        COMMIT(g -> {
            SQLQueryAdapter query = Randomly.getBoolean() ? new SQLQueryAdapter("COMMIT", true) : (Randomly.getBoolean() ? PostgresTransactionGenerator.executeBegin() : new SQLQueryAdapter("ROLLBACK", true));
            return query;
        }),
        CREATE_STATISTICS(PostgresStatisticsGenerator::insert),
        DROP_STATISTICS(PostgresStatisticsGenerator::remove),
        DELETE(PostgresDeleteGenerator::create),
        DISCARD(PostgresDiscardGenerator::create),
        DROP_INDEX(PostgresDropIndexGenerator::create),
        INSERT(PostgresInsertGenerator::insert),
        UPDATE(PostgresUpdateGenerator::create),
        TRUNCATE(PostgresTruncateGenerator::create),
        VACUUM(PostgresVacuumGenerator::create),
        REINDEX(PostgresReindexGenerator::create),
        SET(PostgresSetGenerator::create),
        CREATE_INDEX(PostgresIndexGenerator::generate),
        SET_CONSTRAINTS(g -> {
            StringBuilder sb = new StringBuilder();
            sb.append("SET CONSTRAINTS ALL ");
            sb.append(Randomly.fromOptions("DEFERRED", "IMMEDIATE"));
            return new SQLQueryAdapter(sb.toString());
        }),
        RESET_ROLE(g -> new SQLQueryAdapter("RESET ROLE")),
        COMMENT_ON(PostgresCommentGenerator::generate),
        RESET(g -> new SQLQueryAdapter("RESET ALL")),
        NOTIFY(PostgresNotifyGenerator::createNotify),
        LISTEN(g -> PostgresNotifyGenerator.createListen()),
        UNLISTEN(g -> PostgresNotifyGenerator.createUnlisten()),
        CREATE_SEQUENCE(PostgresSequenceGenerator::createSequence),
        CREATE_VIEW(PostgresViewGenerator::create);

        private final SQLQueryProvider<PostgresGlobalState> sqlQueryProvider;

        private Action(SQLQueryProvider<PostgresGlobalState> sqlQueryProvider) {
            this.sqlQueryProvider = sqlQueryProvider;
        }

        public SQLQueryAdapter getQuery(PostgresGlobalState state) throws Exception {
            return this.sqlQueryProvider.getQuery(state);
        }
    }
}

