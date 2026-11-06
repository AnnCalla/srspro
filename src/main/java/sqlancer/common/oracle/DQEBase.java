/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.oracle;

import java.sql.SQLException;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import sqlancer.GlobalState;
import sqlancer.Main;
import sqlancer.MainOptions;
import sqlancer.SQLConnection;
import sqlancer.SQLGlobalState;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.common.query.SQLQueryError;
import sqlancer.common.schema.AbstractRelationalTable;

public abstract class DQEBase<S extends SQLGlobalState<?, ?>> {
    public static String COLUMN_ROWID = "rowId";
    public static String COLUMN_UPDATED = "updated";
    protected final S state;
    protected final ExpectedErrors selectExpectedErrors = new ExpectedErrors();
    protected final ExpectedErrors updateExpectedErrors = new ExpectedErrors();
    protected final ExpectedErrors deleteExpectedErrors = new ExpectedErrors();
    protected final Main.StateLogger logger;
    protected final MainOptions options;
    protected final SQLConnection con;

    public DQEBase(S state) {
        this.state = state;
        this.con = (SQLConnection)((GlobalState)state).getConnection();
        this.logger = ((GlobalState)state).getLogger();
        this.options = ((GlobalState)state).getOptions();
    }

    public abstract void addAuxiliaryColumns(AbstractRelationalTable<?, ?, ?> var1) throws SQLException;

    public void dropAuxiliaryColumns(AbstractRelationalTable<?, ?, ?> table) throws SQLException {
        String tableName = table.getName();
        String dropColumnRowId = String.format("ALTER TABLE %s DROP COLUMN %s", tableName, COLUMN_ROWID);
        new SQLQueryAdapter(dropColumnRowId).execute(this.state, new String[0]);
        String dropColumnUpdated = String.format("ALTER TABLE %s DROP COLUMN %s", tableName, COLUMN_UPDATED);
        new SQLQueryAdapter(dropColumnUpdated).execute(this.state, new String[0]);
    }

    public static class SQLQueryResult {
        private final Map<AbstractRelationalTable<?, ?, ?>, Set<String>> accessedRows;
        private final List<SQLQueryError> queryErrors;

        public SQLQueryResult(Map<AbstractRelationalTable<?, ?, ?>, Set<String>> accessedRows, List<SQLQueryError> queryErrors) {
            this.accessedRows = accessedRows;
            this.queryErrors = queryErrors;
        }

        public Map<AbstractRelationalTable<?, ?, ?>, Set<String>> getAccessedRows() {
            return this.accessedRows;
        }

        public List<SQLQueryError> getQueryErrors() {
            return this.queryErrors;
        }

        public boolean hasEmptyErrors() {
            return this.queryErrors.isEmpty();
        }

        public boolean hasErrors() {
            return !this.hasEmptyErrors();
        }

        public boolean hasSameErrors(SQLQueryResult that) {
            if (this.queryErrors.size() != that.getQueryErrors().size()) {
                return false;
            }
            Collections.sort(this.queryErrors);
            Collections.sort(that.getQueryErrors());
            for (int i = 0; i < this.queryErrors.size(); ++i) {
                if (this.queryErrors.get(i).equals(that.getQueryErrors().get(i))) continue;
                return false;
            }
            return true;
        }

        public boolean hasAccessedRows() {
            if (this.accessedRows.isEmpty()) {
                return false;
            }
            for (Set<String> accessedRow : this.accessedRows.values()) {
                if (accessedRow.isEmpty()) continue;
                return true;
            }
            return false;
        }

        public boolean hasSameAccessedRows(SQLQueryResult that) {
            return this.accessedRows.equals(that.getAccessedRows());
        }
    }
}

