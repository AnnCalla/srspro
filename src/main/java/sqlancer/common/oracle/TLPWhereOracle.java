/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.oracle;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import sqlancer.ComparatorHelper;
import sqlancer.GlobalState;
import sqlancer.Randomly;
import sqlancer.Reproducer;
import sqlancer.SQLGlobalState;
import sqlancer.common.ast.newast.Expression;
import sqlancer.common.ast.newast.Join;
import sqlancer.common.ast.newast.Select;
import sqlancer.common.gen.TLPWhereGenerator;
import sqlancer.common.oracle.TestOracle;
import sqlancer.common.oracle.TestOracleUtils;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.schema.AbstractSchema;
import sqlancer.common.schema.AbstractTable;
import sqlancer.common.schema.AbstractTableColumn;
import sqlancer.common.schema.AbstractTables;

public class TLPWhereOracle<Z extends Select<J, E, T, C>, J extends Join<E, T, C>, E extends Expression<C>, S extends AbstractSchema<?, T>, T extends AbstractTable<C, ?, ?>, C extends AbstractTableColumn<?, ?>, G extends SQLGlobalState<?, S>>
implements TestOracle<G> {
    private final G state;
    private TLPWhereGenerator<Z, J, E, T, C> gen;
    private final ExpectedErrors errors;
    private Reproducer<G> reproducer;
    private String generatedQueryString;

    public TLPWhereOracle(G state, TLPWhereGenerator<Z, J, E, T, C> gen, ExpectedErrors expectedErrors) {
        if (state == null || gen == null || expectedErrors == null) {
            throw new IllegalArgumentException("Null variables used to initialize test oracle.");
        }
        this.state = state;
        this.gen = gen;
        this.errors = expectedErrors;
    }

    @Override
    public void check() throws SQLException {
        String originalQueryString;
        this.reproducer = null;
        S s = this.state.getSchema();
        AbstractTables<T, C> targetTables = TestOracleUtils.getRandomTableNonEmptyTables(s);
        this.gen = this.gen.setTablesAndColumns(targetTables);
        Z select = this.gen.generateSelect();
        boolean shouldCreateDummy = true;
        select.setFetchColumns(this.gen.generateFetchColumns(shouldCreateDummy));
        select.setJoinClauses(this.gen.getRandomJoinClauses());
        select.setFromList(this.gen.getTableRefs());
        select.setWhereClause(null);
        this.generatedQueryString = originalQueryString = select.asString();
        List<String> firstResultSet = ComparatorHelper.getResultSetFirstColumnAsString(originalQueryString, this.errors, this.state);
        boolean orderBy = Randomly.getBooleanWithSmallProbability();
        if (orderBy) {
            select.setOrderByClauses(this.gen.generateOrderBys());
        }
        TestOracleUtils.PredicateVariants<E, C> predicates = TestOracleUtils.initializeTernaryPredicateVariants(this.gen, this.gen.generateBooleanExpression());
        select.setWhereClause(predicates.predicate);
        String firstQueryString = select.asString();
        select.setWhereClause(predicates.negatedPredicate);
        String secondQueryString = select.asString();
        select.setWhereClause(predicates.isNullPredicate);
        String thirdQueryString = select.asString();
        ArrayList<String> combinedString = new ArrayList<String>();
        List<String> secondResultSet = ComparatorHelper.getCombinedResultSet(firstQueryString, secondQueryString, thirdQueryString, combinedString, !orderBy, this.state, this.errors);
        ComparatorHelper.assumeResultSetsAreEqual(firstResultSet, secondResultSet, originalQueryString, combinedString, this.state);
        this.reproducer = new TLPWhereReproducer(firstQueryString, secondQueryString, thirdQueryString, originalQueryString, firstResultSet, orderBy);
    }

    @Override
    public Reproducer<G> getLastReproducer() {
        return this.reproducer;
    }

    @Override
    public String getLastQueryString() {
        return this.generatedQueryString;
    }

    private class TLPWhereReproducer
    implements Reproducer<G> {
        final String firstQueryString;
        final String secondQueryString;
        final String thirdQueryString;
        final String originalQueryString;
        final List<String> resultSet;
        final boolean orderBy;

        TLPWhereReproducer(String firstQueryString, String secondQueryString, String thirdQueryString, String originalQueryString, List<String> resultSet, boolean orderBy) {
            this.firstQueryString = firstQueryString;
            this.secondQueryString = secondQueryString;
            this.thirdQueryString = thirdQueryString;
            this.originalQueryString = originalQueryString;
            this.resultSet = resultSet;
            this.orderBy = orderBy;
        }

        @Override
        public boolean bugStillTriggers(G globalState) {
            try {
                ArrayList<String> combinedString1 = new ArrayList<String>();
                List<String> secondResultSet1 = ComparatorHelper.getCombinedResultSet(this.firstQueryString, this.secondQueryString, this.thirdQueryString, combinedString1, !this.orderBy, globalState, TLPWhereOracle.this.errors);
                ComparatorHelper.assumeResultSetsAreEqual(this.resultSet, secondResultSet1, this.originalQueryString, combinedString1, globalState);
            }
            catch (AssertionError triggeredError) {
                return true;
            }
            catch (SQLException sQLException) {
                // empty catch block
            }
            return false;
        }
    }
}

