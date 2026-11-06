/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.query;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import sqlancer.GlobalState;
import sqlancer.Main;
import sqlancer.SQLConnection;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.Query;
import sqlancer.common.query.SQLancerResultSet;

public class SQLQueryAdapter
extends Query<SQLConnection> {
    private final String query;
    private final ExpectedErrors expectedErrors;
    private final boolean couldAffectSchema;
    private int maxRows;

    public SQLQueryAdapter(String query) {
        this(query, new ExpectedErrors());
    }

    public SQLQueryAdapter(String query, boolean couldAffectSchema) {
        this(query, new ExpectedErrors(), couldAffectSchema);
    }

    public SQLQueryAdapter(String query, ExpectedErrors expectedErrors) {
        this(query, expectedErrors, SQLQueryAdapter.guessAffectSchemaFromQuery(query));
    }

    public SQLQueryAdapter(String query, ExpectedErrors expectedErrors, boolean couldAffectSchema) {
        this(query, expectedErrors, couldAffectSchema, true);
    }

    public SQLQueryAdapter(String query, ExpectedErrors expectedErrors, boolean couldAffectSchema, boolean canonicalizeString) {
        this.query = canonicalizeString ? this.canonicalizeString(query) : query;
        this.expectedErrors = expectedErrors;
        this.couldAffectSchema = couldAffectSchema;
        this.checkQueryString();
    }

    private static boolean guessAffectSchemaFromQuery(String query) {
        return query.contains("CREATE TABLE") && !query.startsWith("EXPLAIN");
    }

    private String canonicalizeString(String s) {
        if (s.endsWith(";")) {
            return s;
        }
        if (!s.contains("--")) {
            return s + ";";
        }
        return s;
    }

    private void checkQueryString() {
        if (!this.couldAffectSchema && SQLQueryAdapter.guessAffectSchemaFromQuery(this.query)) {
            throw new AssertionError((Object)"CREATE TABLE statements should set couldAffectSchema to true");
        }
    }

    @Override
    public String getQueryString() {
        return this.query;
    }

    @Override
    public String getUnterminatedQueryString() {
        String result = this.query.endsWith(";") ? this.query.substring(0, this.query.length() - 1) : this.query;
        assert (!result.endsWith(";"));
        return result;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    @Override
    public <G extends GlobalState<?, ?, SQLConnection>> boolean execute(G globalState, String ... fills) throws SQLException {
        Statement s;
        if (fills.length > 0) {
            s = globalState.getConnection().prepareStatement(fills[0]);
            for (int i = 1; i < fills.length; ++i) {
                ((PreparedStatement)s).setString(i, fills[i]);
            }
        } else {
            s = globalState.getConnection().createStatement();
        }
        try {
            if (fills.length > 0) {
                ((PreparedStatement)s).execute();
            } else {
                s.execute(this.query);
            }
            Main.nrSuccessfulActions.addAndGet(1L);
            return true;
        }
        catch (Exception e) {
            Main.nrUnsuccessfulActions.addAndGet(1L);
            this.checkException(e);
            boolean bl = false;
            return bl;
        }
        finally {
            s.close();
        }
    }

    public void checkException(Exception e) throws AssertionError {
        for (Throwable ex = e; ex != null; ex = ex.getCause()) {
            if (!this.expectedErrors.errorIsExpected(ex.getMessage())) continue;
            return;
        }
        throw new AssertionError(this.query, e);
    }

    /** Limits the rows the server sends for executeAndGet; 0 means unlimited. */
    public SQLQueryAdapter withMaxRows(int maxRows) {
        this.maxRows = maxRows;
        return this;
    }

    @Override
    public <G extends GlobalState<?, ?, SQLConnection>> SQLancerResultSet executeAndGet(G globalState, String ... fills) throws SQLException {
        Statement s;
        if (fills.length > 0) {
            s = globalState.getConnection().prepareStatement(fills[0]);
            for (int i = 1; i < fills.length; ++i) {
                ((PreparedStatement)s).setString(i, fills[i]);
            }
        } else {
            s = globalState.getConnection().createStatement();
        }
        try {
            if (this.maxRows > 0) {
                s.setMaxRows(this.maxRows);
            }
            ResultSet result = fills.length > 0 ? ((PreparedStatement)s).executeQuery() : s.executeQuery(this.query);
            Main.nrSuccessfulActions.addAndGet(1L);
            if (result == null) {
                return null;
            }
            return new SQLancerResultSet(result);
        }
        catch (Exception e) {
            s.close();
            Main.nrUnsuccessfulActions.addAndGet(1L);
            this.checkException(e);
            return null;
        }
    }

    @Override
    public boolean couldAffectSchema() {
        return this.couldAffectSchema;
    }

    @Override
    public ExpectedErrors getExpectedErrors() {
        return this.expectedErrors;
    }

    @Override
    public String getLogString() {
        return this.getQueryString();
    }
}

