/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.duckdb;

import com.google.auto.service.AutoService;
import java.io.File;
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
import sqlancer.MainOptions;
import sqlancer.Randomly;
import sqlancer.SQLConnection;
import sqlancer.SQLGlobalState;
import sqlancer.SQLProviderAdapter;
import sqlancer.StatementExecutor;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.common.query.SQLQueryProvider;
import sqlancer.duckdb.DuckDBOptions;
import sqlancer.duckdb.DuckDBSchema;
import sqlancer.duckdb.gen.DuckDBDeleteGenerator;
import sqlancer.duckdb.gen.DuckDBIndexGenerator;
import sqlancer.duckdb.gen.DuckDBInsertGenerator;
import sqlancer.duckdb.gen.DuckDBTableGenerator;
import sqlancer.duckdb.gen.DuckDBUpdateGenerator;

@AutoService(value={DatabaseProvider.class})
public class DuckDBProvider
extends SQLProviderAdapter<DuckDBProvider.DuckDBGlobalState, DuckDBOptions> {
    public DuckDBProvider() {
        super(DuckDBGlobalState.class, DuckDBOptions.class);
    }

    private static int mapActions(DuckDBGlobalState globalState, Action a) {
        Randomly r = globalState.getRandomly();
        switch (a) {
            case INSERT: {
                return r.getInteger(10, globalState.getOptions().getMaxNumberInserts());
            }
            case CREATE_INDEX: {
                if (!((DuckDBOptions)globalState.getDbmsSpecificOptions()).testIndexes) {
                    return 0;
                }
            }
            case UPDATE: {
                return r.getInteger(0, ((DuckDBOptions)globalState.getDbmsSpecificOptions()).maxNumUpdates + 1);
            }
            case VACUUM: 
            case ANALYZE: 
            case DELETE: {
                return r.getInteger(0, ((DuckDBOptions)globalState.getDbmsSpecificOptions()).maxNumDeletes + 1);
            }
        }
        throw new AssertionError(a);
    }

    @Override
    public void generateDatabase(DuckDBGlobalState globalState) throws Exception {
        for (int i = 0; i < Randomly.fromOptions(2); ++i) {
            boolean success = false;
            do {
                try {
                    SQLQueryAdapter qt = new DuckDBTableGenerator().getQuery(globalState);
                    success = globalState.executeStatement(qt, new String[0]);
                }
                catch (IgnoreMeException ignoreMeException) {
                    // empty catch block
                }
            } while (!success);
        }
        if (((DuckDBSchema)globalState.getSchema()).getDatabaseTables().isEmpty()) {
            throw new IgnoreMeException();
        }
        StatementExecutor<DuckDBProvider.DuckDBGlobalState, Action> se = new StatementExecutor<>(globalState, Action.values(), DuckDBProvider::mapActions, q -> {
            if (((DuckDBSchema)globalState.getSchema()).getDatabaseTables().isEmpty()) {
                throw new IgnoreMeException();
            }
        });
        se.executeStatements();
    }

    public void tryDeleteFile(String fname) {
        try {
            File f = new File(fname);
            f.delete();
        }
        catch (Exception exception) {
            // empty catch block
        }
    }

    public void tryDeleteDatabase(String dbpath) {
        if (dbpath.equals("") || dbpath.equals(":memory:")) {
            return;
        }
        this.tryDeleteFile(dbpath);
        this.tryDeleteFile(dbpath + ".wal");
    }

    @Override
    public SQLConnection createDatabase(DuckDBGlobalState globalState) throws SQLException {
        String databaseFile = System.getProperty("duckdb.database.file", "");
        String url = "jdbc:duckdb:" + databaseFile;
        this.tryDeleteDatabase(databaseFile);
        MainOptions options = globalState.getOptions();
        if (!options.isDefaultUsername() || !options.isDefaultPassword()) {
            throw new AssertionError((Object)"DuckDB doesn't support credentials (username/password)");
        }
        Connection conn = DriverManager.getConnection(url);
        Statement stmt = conn.createStatement();
        stmt.execute("PRAGMA checkpoint_threshold='1 byte';");
        stmt.close();
        return new SQLConnection(conn);
    }

    @Override
    public String getDBMSName() {
        return "duckdb";
    }

    @Override
    public boolean addRowsToAllTables(DuckDBGlobalState globalState) throws Exception {
        List<DuckDBSchema.DuckDBTable> tablesNoRow = ((DuckDBSchema)globalState.getSchema()).getDatabaseTables().stream().filter(t -> t.getNrRows(globalState) == 0L && !t.isView()).collect(Collectors.toList());
        for (DuckDBSchema.DuckDBTable table : tablesNoRow) {
            boolean success = false;
            do {
                try {
                    SQLQueryAdapter queryAddRows = DuckDBInsertGenerator.insert(globalState, table);
                    success = globalState.executeStatement(queryAddRows, new String[0]);
                }
                catch (IgnoreMeException ignoreMeException) {
                    // empty catch block
                }
            } while (!success);
        }
        return true;
    }

    public static class DuckDBGlobalState
    extends SQLGlobalState<DuckDBOptions, DuckDBSchema> {
        @Override
        protected DuckDBSchema readSchema() throws SQLException {
            return DuckDBSchema.fromConnection((SQLConnection)this.getConnection(), this.getDatabaseName());
        }
    }

    public static enum Action implements AbstractAction<DuckDBGlobalState>
    {
        INSERT(DuckDBInsertGenerator::getQuery),
        CREATE_INDEX(DuckDBIndexGenerator::getQuery),
        VACUUM(g -> new SQLQueryAdapter("VACUUM;")),
        ANALYZE(g -> new SQLQueryAdapter("ANALYZE;")),
        DELETE(DuckDBDeleteGenerator::generate),
        UPDATE(DuckDBUpdateGenerator::getQuery);

        private final SQLQueryProvider<DuckDBGlobalState> sqlQueryProvider;

        private Action(SQLQueryProvider<DuckDBGlobalState> sqlQueryProvider) {
            this.sqlQueryProvider = sqlQueryProvider;
        }

        public SQLQueryAdapter getQuery(DuckDBGlobalState state) throws Exception {
            return this.sqlQueryProvider.getQuery(state);
        }
    }
}

