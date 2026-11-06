/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.oracle;

import java.sql.SQLException;
import java.util.Objects;
import java.util.function.Function;
import sqlancer.GlobalState;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.Reproducer;
import sqlancer.SQLGlobalState;
import sqlancer.common.ast.newast.Expression;
import sqlancer.common.ast.newast.Join;
import sqlancer.common.ast.newast.Select;
import sqlancer.common.gen.NoRECGenerator;
import sqlancer.common.oracle.TestOracle;
import sqlancer.common.oracle.TestOracleUtils;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.common.query.SQLancerResultSet;
import sqlancer.common.schema.AbstractSchema;
import sqlancer.common.schema.AbstractTable;
import sqlancer.common.schema.AbstractTableColumn;
import sqlancer.common.schema.AbstractTables;

public class NoRECOracle<Z extends Select<J, E, T, C>, J extends Join<E, T, C>, E extends Expression<C>, S extends AbstractSchema<?, T>, T extends AbstractTable<C, ?, ?>, C extends AbstractTableColumn<?, ?>, G extends SQLGlobalState<?, S>>
implements TestOracle<G> {
    private final G state;
    private NoRECGenerator<Z, J, E, T, C> gen;
    private final ExpectedErrors errors;
    private Reproducer<G> reproducer;
    private String lastQueryString;

    public NoRECOracle(G state, NoRECGenerator<Z, J, E, T, C> gen, ExpectedErrors expectedErrors) {
        if (state == null || gen == null || expectedErrors == null) {
            throw new IllegalArgumentException("Null variables used to initialize test oracle.");
        }
        this.state = state;
        this.gen = gen;
        this.errors = expectedErrors;
        this.reproducer = null;
    }

    @Override
    public void check() throws SQLException {
        String optimizedQueryString;
        this.reproducer = null;
        S schema = this.state.getSchema();
        AbstractTables<T, C> targetTables = TestOracleUtils.getRandomTableNonEmptyTables(schema);
        this.gen = this.gen.setTablesAndColumns(targetTables);
        Z select = this.gen.generateSelect();
        select.setJoinClauses(this.gen.getRandomJoinClauses());
        select.setFromList(this.gen.getTableRefs());
        E randomWhereCondition = this.gen.generateBooleanExpression();
        boolean shouldUseAggregate = Randomly.getBoolean();
        this.lastQueryString = optimizedQueryString = this.gen.generateOptimizedQueryString(select, randomWhereCondition, shouldUseAggregate);
        if (((GlobalState)this.state).getOptions().logEachSelect()) {
            ((GlobalState)this.state).getLogger().writeCurrent(optimizedQueryString);
        }
        String unoptimizedQueryString = this.gen.generateUnoptimizedQueryString(select, randomWhereCondition);
        if (((GlobalState)this.state).getOptions().logEachSelect()) {
            ((GlobalState)this.state).getLogger().writeCurrent(unoptimizedQueryString);
        }
        int optimizedCount = shouldUseAggregate ? this.extractCounts(optimizedQueryString, this.errors, (SQLGlobalState<?, ?>)this.state) : this.countRows(optimizedQueryString, this.errors, (SQLGlobalState<?, ?>)this.state);
        int unoptimizedCount = this.extractCounts(unoptimizedQueryString, this.errors, (SQLGlobalState<?, ?>)this.state);
        if (optimizedCount == -1 || unoptimizedCount == -1) {
            throw new IgnoreMeException();
        }
        if (unoptimizedCount != optimizedCount) {
            Function<G, Integer> optimizedQuery = state -> shouldUseAggregate ? this.extractCounts(optimizedQueryString, this.errors, (SQLGlobalState<?, ?>)state) : this.countRows(optimizedQueryString, this.errors, (SQLGlobalState<?, ?>)state);
            Function<G, Integer> unoptimizedQuery = state -> this.extractCounts(unoptimizedQueryString, this.errors, (SQLGlobalState<?, ?>)state);
            this.reproducer = new NoRECReproducer<G>(optimizedQuery, unoptimizedQuery);
            String queryFormatString = "-- %s;\n-- count: %d";
            String firstQueryStringWithCount = String.format(queryFormatString, optimizedQueryString, optimizedCount);
            String secondQueryStringWithCount = String.format(queryFormatString, unoptimizedQueryString, unoptimizedCount);
            ((GlobalState)this.state).getState().getLocalState().log(String.format("%s\n%s", firstQueryStringWithCount, secondQueryStringWithCount));
            String assertionMessage = String.format("the counts mismatch (%d and %d)!\n%s\n%s", optimizedCount, unoptimizedCount, firstQueryStringWithCount, secondQueryStringWithCount);
            throw new AssertionError((Object)assertionMessage);
        }
    }

    @Override
    public String getLastQueryString() {
        return this.lastQueryString;
    }

    @Override
    public Reproducer<G> getLastReproducer() {
        return this.reproducer;
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    private int countRows(String queryString, ExpectedErrors errors, SQLGlobalState<?, ?> state) {
        SQLQueryAdapter q = new SQLQueryAdapter(queryString, errors, false, false);
        int count = 0;
        try (SQLancerResultSet rs = q.executeAndGet(state, new String[0]);){
            if (rs == null) {
                int n = -1;
                return n;
            }
            try {
                while (rs.next()) {
                    ++count;
                }
                return count;
            }
            catch (SQLException e) {
                count = -1;
                return count;
            }
        }
        catch (Exception e) {
            if (!(e instanceof IgnoreMeException)) throw new AssertionError(q.getQueryString(), e);
            throw (IgnoreMeException)e;
        }
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    private int extractCounts(String queryString, ExpectedErrors errors, SQLGlobalState<?, ?> state) {
        SQLQueryAdapter q = new SQLQueryAdapter(queryString, errors, false, false);
        int count = 0;
        try (SQLancerResultSet rs = q.executeAndGet(state, new String[0]);){
            if (rs == null) {
                int n = -1;
                return n;
            }
            try {
                while (rs.next()) {
                    count += rs.getInt(1);
                }
                return count;
            }
            catch (SQLException e) {
                count = -1;
                return count;
            }
        }
        catch (Exception e) {
            if (!(e instanceof IgnoreMeException)) throw new AssertionError(q.getQueryString(), e);
            throw (IgnoreMeException)e;
        }
    }

    private static class NoRECReproducer<G extends SQLGlobalState<?, ?>>
    implements Reproducer<G> {
        private final Function<G, Integer> optimizedQuery;
        private final Function<G, Integer> unoptimizedQuery;

        NoRECReproducer(Function<G, Integer> optimizedQuery, Function<G, Integer> unoptimizedQuery) {
            this.optimizedQuery = optimizedQuery;
            this.unoptimizedQuery = unoptimizedQuery;
        }

        @Override
        public boolean bugStillTriggers(G globalState) {
            return !Objects.equals(this.optimizedQuery.apply(globalState), this.unoptimizedQuery.apply(globalState));
        }
    }
}

