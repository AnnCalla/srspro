/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mariadb;

import com.google.auto.service.AutoService;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.DatabaseProvider;
import sqlancer.IgnoreMeException;
import sqlancer.MainOptions;
import sqlancer.Randomly;
import sqlancer.SQLConnection;
import sqlancer.SQLGlobalState;
import sqlancer.SQLProviderAdapter;
import sqlancer.common.DBMSCommon;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.mariadb.MariaDBOptions;
import sqlancer.mariadb.MariaDBSchema;
import sqlancer.mariadb.gen.MariaDBIndexGenerator;
import sqlancer.mariadb.gen.MariaDBInsertGenerator;
import sqlancer.mariadb.gen.MariaDBSetGenerator;
import sqlancer.mariadb.gen.MariaDBTableAdminCommandGenerator;
import sqlancer.mariadb.gen.MariaDBTableGenerator;
import sqlancer.mariadb.gen.MariaDBTruncateGenerator;
import sqlancer.mariadb.gen.MariaDBUpdateGenerator;

@AutoService(value={DatabaseProvider.class})
public class MariaDBProvider
extends SQLProviderAdapter<MariaDBProvider.MariaDBGlobalState, MariaDBOptions> {
    public static final int MAX_EXPRESSION_DEPTH = 3;

    public MariaDBProvider() {
        super(MariaDBGlobalState.class, MariaDBOptions.class);
    }

    @Override
    public void generateDatabase(MariaDBGlobalState globalState) throws Exception {
        MainOptions options = globalState.getOptions();
        int targetTableCount = (int)Randomly.getNotCachedInteger(2, 5);
        while (((MariaDBSchema)globalState.getSchema()).getDatabaseTables().size() < targetTableCount) {
            String tableName = DBMSCommon.createTableName(((MariaDBSchema)globalState.getSchema()).getDatabaseTables().size());
            SQLQueryAdapter createTable = MariaDBTableGenerator.generate(tableName, globalState.getRandomly(), (MariaDBSchema)globalState.getSchema());
            globalState.executeStatement(createTable, new String[0]);
        }
        int[] nrRemaining = new int[Action.values().length];
        ArrayList<Action> actions = new ArrayList<Action>();
        int total = 0;
        for (int i = 0; i < Action.values().length; ++i) {
            Action action = Action.values()[i];
            int nrPerformed = 0;
            switch (action) {
                case CHECKSUM: 
                case CHECK_TABLE: 
                case TRUNCATE: 
                case REPAIR_TABLE: 
                case OPTIMIZE: 
                case ANALYZE_TABLE: 
                case UPDATE: 
                case CREATE_INDEX: {
                    nrPerformed = globalState.getRandomly().getInteger(0, 2);
                    break;
                }
                case SET: {
                    nrPerformed = 20;
                    break;
                }
                case INSERT: {
                    nrPerformed = globalState.getRandomly().getInteger(10, options.getMaxNumberInserts());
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
            SQLQueryAdapter query;
            Action nextAction = null;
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
            try {
                switch (nextAction) {
                    case CHECKSUM: {
                        query = MariaDBTableAdminCommandGenerator.checksumTable((MariaDBSchema)globalState.getSchema());
                        break;
                    }
                    case CHECK_TABLE: {
                        query = MariaDBTableAdminCommandGenerator.checkTable((MariaDBSchema)globalState.getSchema());
                        break;
                    }
                    case TRUNCATE: {
                        query = MariaDBTruncateGenerator.truncate((MariaDBSchema)globalState.getSchema());
                        break;
                    }
                    case REPAIR_TABLE: {
                        query = MariaDBTableAdminCommandGenerator.repairTable((MariaDBSchema)globalState.getSchema());
                        break;
                    }
                    case INSERT: {
                        query = MariaDBInsertGenerator.insert((MariaDBSchema)globalState.getSchema(), globalState.getRandomly());
                        break;
                    }
                    case OPTIMIZE: {
                        query = MariaDBTableAdminCommandGenerator.optimizeTable((MariaDBSchema)globalState.getSchema());
                        break;
                    }
                    case ANALYZE_TABLE: {
                        query = MariaDBTableAdminCommandGenerator.analyzeTable((MariaDBSchema)globalState.getSchema());
                        break;
                    }
                    case UPDATE: {
                        query = MariaDBUpdateGenerator.update((MariaDBSchema)globalState.getSchema(), globalState.getRandomly());
                        break;
                    }
                    case CREATE_INDEX: {
                        query = MariaDBIndexGenerator.generate((MariaDBSchema)globalState.getSchema());
                        break;
                    }
                    case SET: {
                        query = MariaDBSetGenerator.set(globalState.getRandomly(), options);
                        break;
                    }
                    default: {
                        throw new AssertionError(nextAction);
                    }
                }
            }
            catch (IgnoreMeException e) {
                --total;
                continue;
            }
            try {
                globalState.executeStatement(query, new String[0]);
            }
            catch (Throwable t) {
                System.err.println(query.getQueryString());
                throw t;
            }
            --total;
        }
    }

    @Override
    public SQLConnection createDatabase(MariaDBGlobalState globalState) throws SQLException {
        globalState.getState().logStatement("DROP DATABASE IF EXISTS " + globalState.getDatabaseName());
        globalState.getState().logStatement("CREATE DATABASE " + globalState.getDatabaseName());
        globalState.getState().logStatement("USE " + globalState.getDatabaseName());
        String username = globalState.getOptions().getUserName();
        String password = globalState.getOptions().getPassword();
        String host = globalState.getOptions().getHost();
        int port = globalState.getOptions().getPort();
        if (host == null) {
            host = "localhost";
        }
        if (port == -1) {
            port = 3307;
        }
        String url = String.format("jdbc:mariadb://%s:%d", host, port);
        Connection con = DriverManager.getConnection(url, username, password);
        try (Statement s = con.createStatement();){
            s.execute("DROP DATABASE IF EXISTS " + globalState.getDatabaseName());
        }
        Statement s = con.createStatement();
        try {
            s.execute("CREATE DATABASE " + globalState.getDatabaseName());
        }
        finally {
            if (s != null) {
                s.close();
            }
        }
        s = con.createStatement();
        try {
            s.execute("USE " + globalState.getDatabaseName());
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
        return "mariadb";
    }

    @Override
    public boolean addRowsToAllTables(MariaDBGlobalState globalState) throws Exception {
        List<MariaDBSchema.MariaDBTable> allTables = ((MariaDBSchema)globalState.getSchema()).getDatabaseTables().stream().filter(t -> t.getNrRows(globalState) == 0L && !t.isView()).collect(Collectors.toList());
        for (MariaDBSchema.MariaDBTable table : allTables) {
            boolean success = false;
            do {
                try {
                    for (int i = 0; i < 1; ++i) {
                        SQLQueryAdapter queryAddRows = MariaDBInsertGenerator.insert((MariaDBSchema)globalState.getSchema(), globalState.getRandomly(), table);
                        success = globalState.executeStatement(queryAddRows, new String[0]);
                    }
                }
                catch (IgnoreMeException ignoreMeException) {
                    // empty catch block
                }
            } while (!success);
        }
        return true;
    }

    public static class MariaDBGlobalState
    extends SQLGlobalState<MariaDBOptions, MariaDBSchema> {
        @Override
        protected MariaDBSchema readSchema() throws SQLException {
            return MariaDBSchema.fromConnection((SQLConnection)this.getConnection(), this.getDatabaseName());
        }
    }

    static enum Action {
        ANALYZE_TABLE,
        CHECKSUM,
        CHECK_TABLE,
        CREATE_INDEX,
        INSERT,
        OPTIMIZE,
        REPAIR_TABLE,
        SET,
        TRUNCATE,
        UPDATE;

    }
}

