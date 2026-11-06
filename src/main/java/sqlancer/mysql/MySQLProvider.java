/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql;

import com.google.auto.service.AutoService;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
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
import sqlancer.common.schema.AbstractTableColumn;
import sqlancer.mysql.MySQLErrors;
import sqlancer.mysql.MySQLGlobalState;
import sqlancer.mysql.MySQLOptions;
import sqlancer.mysql.MySQLSchema;
import sqlancer.mysql.gen.MySQLAlterTable;
import sqlancer.mysql.gen.MySQLDeleteGenerator;
import sqlancer.mysql.gen.MySQLDropIndex;
import sqlancer.mysql.gen.MySQLInsertGenerator;
import sqlancer.mysql.gen.MySQLSetGenerator;
import sqlancer.mysql.gen.MySQLTableGenerator;
import sqlancer.mysql.gen.MySQLTruncateTableGenerator;
import sqlancer.mysql.gen.MySQLUpdateGenerator;
import sqlancer.mysql.gen.admin.MySQLFlush;
import sqlancer.mysql.gen.admin.MySQLReset;
import sqlancer.mysql.gen.datadef.MySQLIndexGenerator;
import sqlancer.mysql.gen.tblmaintenance.MySQLAnalyzeTable;
import sqlancer.mysql.gen.tblmaintenance.MySQLCheckTable;
import sqlancer.mysql.gen.tblmaintenance.MySQLChecksum;
import sqlancer.mysql.gen.tblmaintenance.MySQLOptimize;
import sqlancer.mysql.gen.tblmaintenance.MySQLRepair;

@AutoService(value={DatabaseProvider.class})
public class MySQLProvider
extends SQLProviderAdapter<MySQLGlobalState, MySQLOptions> {
    public MySQLProvider() {
        super(MySQLGlobalState.class, MySQLOptions.class);
    }

    private static int mapActions(MySQLGlobalState globalState, Action a) {
        Randomly r = globalState.getRandomly();
        int nrPerformed = 0;
        switch (a) {
            case DROP_INDEX: {
                nrPerformed = r.getInteger(0, 2);
                break;
            }
            case SHOW_TABLES: {
                nrPerformed = r.getInteger(0, 1);
                break;
            }
            case INSERT: {
                nrPerformed = r.getInteger(0, globalState.getOptions().getMaxNumberInserts());
                break;
            }
            case REPAIR: {
                nrPerformed = r.getInteger(0, 1);
                break;
            }
            case SET_VARIABLE: {
                nrPerformed = r.getInteger(0, 5);
                break;
            }
            case CREATE_INDEX: {
                nrPerformed = r.getInteger(0, 5);
                break;
            }
            case FLUSH: {
                nrPerformed = Randomly.getBooleanWithSmallProbability() ? r.getInteger(0, 1) : 0;
                break;
            }
            case OPTIMIZE: {
                nrPerformed = Randomly.getBooleanWithSmallProbability() ? r.getInteger(0, 1) : 0;
                break;
            }
            case RESET: {
                nrPerformed = globalState.getOptions().getNumberConcurrentThreads() == 1 ? r.getInteger(0, 1) : 0;
                break;
            }
            case CHECKSUM: 
            case CHECK_TABLE: 
            case ANALYZE_TABLE: {
                nrPerformed = r.getInteger(0, 2);
                break;
            }
            case ALTER_TABLE: {
                nrPerformed = r.getInteger(0, 5);
                break;
            }
            case TRUNCATE_TABLE: {
                nrPerformed = r.getInteger(0, 2);
                break;
            }
            case SELECT_INFO: {
                nrPerformed = r.getInteger(0, 10);
                break;
            }
            case UPDATE: {
                nrPerformed = r.getInteger(0, 10);
                break;
            }
            case DELETE: {
                nrPerformed = r.getInteger(0, 10);
                break;
            }
            default: {
                throw new AssertionError(a);
            }
        }
        return nrPerformed;
    }

    @Override
    public void generateDatabase(MySQLGlobalState globalState) throws Exception {
        while (((MySQLSchema)globalState.getSchema()).getDatabaseTables().size() < 2) {
            String tableName = DBMSCommon.createTableName(((MySQLSchema)globalState.getSchema()).getDatabaseTables().size());
            SQLQueryAdapter createTable = MySQLTableGenerator.generate(globalState, tableName);
            globalState.executeStatement(createTable, new String[0]);
        }
        StatementExecutor<MySQLGlobalState, Action> se = new StatementExecutor<>(globalState, Action.values(), MySQLProvider::mapActions, q -> {
            if (((MySQLSchema)globalState.getSchema()).getDatabaseTables().isEmpty()) {
                throw new IgnoreMeException();
            }
        });
        se.executeStatements();
        if (((MySQLOptions)globalState.getDbmsSpecificOptions()).getTestOracleFactory().stream().anyMatch(o -> o == MySQLOptions.MySQLOracleFactory.CERT)) {
            ExpectedErrors errors = new ExpectedErrors();
            MySQLErrors.addExpressionErrors(errors);
            for (MySQLSchema.MySQLTable table : ((MySQLSchema)globalState.getSchema()).getDatabaseTables()) {
                StringBuilder sb = new StringBuilder();
                sb.append("ANALYZE TABLE ");
                sb.append(table.getName());
                sb.append(" UPDATE HISTOGRAM ON ");
                String columns = table.getColumns().stream().map(AbstractTableColumn::getName).collect(Collectors.joining(", "));
                sb.append(columns + ";");
                globalState.executeStatement(new SQLQueryAdapter(sb.toString(), errors), new String[0]);
            }
        }
    }

    @Override
    public SQLConnection createDatabase(MySQLGlobalState globalState) throws SQLException {
        String username = globalState.getOptions().getUserName();
        String password = globalState.getOptions().getPassword();
        String host = globalState.getOptions().getHost();
        int port = globalState.getOptions().getPort();
        if (host == null) {
            host = "localhost";
        }
        if (port == -1) {
            port = 3306;
        }
        String databaseName = globalState.getDatabaseName();
        globalState.getState().logStatement("DROP DATABASE IF EXISTS " + databaseName);
        globalState.getState().logStatement("CREATE DATABASE " + databaseName);
        globalState.getState().logStatement("USE " + databaseName);
        String url = String.format("jdbc:mysql://%s:%d?serverTimezone=UTC&useSSL=false&allowPublicKeyRetrieval=true", host, port);
        Connection con = DriverManager.getConnection(url, username, password);
        try (Statement s = con.createStatement();){
            s.execute("DROP DATABASE IF EXISTS " + databaseName);
        }
        Statement s = con.createStatement();
        try {
            s.execute("CREATE DATABASE " + databaseName);
        }
        finally {
            if (s != null) {
                s.close();
            }
        }
        s = con.createStatement();
        try {
            s.execute("USE " + databaseName);
        }
        finally {
            if (s != null) {
                s.close();
            }
        }
        return new SQLConnection(con);
    }

    @Override
    public String getDBMSName() {
        return "mysql";
    }

    @Override
    public boolean addRowsToAllTables(MySQLGlobalState globalState) throws Exception {
        List<MySQLSchema.MySQLTable> allTables = ((MySQLSchema)globalState.getSchema()).getDatabaseTables().stream().filter(t -> t.getNrRows(globalState) == 0L && !t.isView()).collect(Collectors.toList());
        for (MySQLSchema.MySQLTable table : allTables) {
            boolean success = false;
            for (int attempt = 0; attempt < 100 && !success; ++attempt) {
                try {
                    for (int i = 0; i < 1; ++i) {
                        SQLQueryAdapter queryAddRows = MySQLInsertGenerator.insertRow(globalState, table);
                        success = globalState.executeStatement(queryAddRows, new String[0]);
                    }
                    continue;
                }
                catch (IgnoreMeException ignoreMeException) {
                    // empty catch block
                }
            }
            if (success) continue;
            throw new IgnoreMeException();
        }
        return true;
    }

    static enum Action implements AbstractAction<MySQLGlobalState>
    {
        SHOW_TABLES(g -> new SQLQueryAdapter("SHOW TABLES")),
        INSERT(MySQLInsertGenerator::insertRow),
        SET_VARIABLE(MySQLSetGenerator::set),
        REPAIR(MySQLRepair::repair),
        OPTIMIZE(MySQLOptimize::optimize),
        CHECKSUM(MySQLChecksum::checksum),
        CHECK_TABLE(MySQLCheckTable::check),
        ANALYZE_TABLE(MySQLAnalyzeTable::analyze),
        FLUSH(MySQLFlush::create),
        RESET(MySQLReset::create),
        CREATE_INDEX(MySQLIndexGenerator::create),
        ALTER_TABLE(MySQLAlterTable::create),
        TRUNCATE_TABLE(MySQLTruncateTableGenerator::generate),
        SELECT_INFO(g -> new SQLQueryAdapter("select TABLE_NAME, ENGINE from information_schema.TABLES where table_schema = '" + g.getDatabaseName() + "'")),
        UPDATE(MySQLUpdateGenerator::create),
        DELETE(MySQLDeleteGenerator::delete),
        DROP_INDEX(MySQLDropIndex::generate);

        private final SQLQueryProvider<MySQLGlobalState> sqlQueryProvider;

        private Action(SQLQueryProvider<MySQLGlobalState> sqlQueryProvider) {
            this.sqlQueryProvider = sqlQueryProvider;
        }

        public SQLQueryAdapter getQuery(MySQLGlobalState globalState) throws Exception {
            return this.sqlQueryProvider.getQuery(globalState);
        }
    }
}

