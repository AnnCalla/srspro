/*
 * Decompiled with CFR 0.152.
 */
package sqlancer;

import java.io.Closeable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import sqlancer.DatabaseProvider;
import sqlancer.common.query.Query;

public class StateToReproduce {
    private List<Query<?>> statements = new ArrayList();
    private final String databaseName;
    private final DatabaseProvider<?, ?, ?> databaseProvider;
    public String databaseVersion;
    protected long seedValue;
    String exception;
    public OracleRunReproductionState localState;

    public StateToReproduce(String databaseName, DatabaseProvider<?, ?, ?> databaseProvider) {
        this.databaseName = databaseName;
        this.databaseProvider = databaseProvider;
    }

    public String getException() {
        return this.exception;
    }

    public String getDatabaseName() {
        return this.databaseName;
    }

    public String getDatabaseVersion() {
        return this.databaseVersion;
    }

    public void logStatement(String queryString) {
        if (queryString == null) {
            throw new IllegalArgumentException();
        }
        this.logStatement(this.databaseProvider.getLoggableFactory().getQueryForStateToReproduce(queryString));
    }

    public void logStatement(Query<?> query) {
        if (query == null) {
            throw new IllegalArgumentException();
        }
        this.statements.add(query);
    }

    public List<Query<?>> getStatements() {
        return Collections.unmodifiableList(this.statements);
    }

    @Deprecated
    public void commentStatements() {
        for (int i = 0; i < this.statements.size(); ++i) {
            Query<?> statement = this.statements.get(i);
            Query<?> newQuery = this.databaseProvider.getLoggableFactory().commentOutQuery(statement);
            this.statements.set(i, newQuery);
        }
    }

    public long getSeedValue() {
        return this.seedValue;
    }

    public OracleRunReproductionState getLocalState() {
        return this.localState;
    }

    public OracleRunReproductionState createLocalState() {
        return new OracleRunReproductionState();
    }

    public void setStatements(List<Query<?>> statements) {
        this.statements = statements;
    }

    public class OracleRunReproductionState
    implements Closeable {
        private final List<Query<?>> statements = new ArrayList();
        private boolean success;

        public OracleRunReproductionState() {
            StateToReproduce.this.localState = this;
        }

        public void executedWithoutError() {
            this.success = true;
        }

        public void log(String s) {
            this.statements.add(StateToReproduce.this.databaseProvider.getLoggableFactory().getQueryForStateToReproduce(s));
        }

        @Override
        public void close() {
            if (!this.success) {
                StateToReproduce.this.statements.addAll(this.statements);
            }
        }
    }
}

