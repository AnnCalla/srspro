/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.oracle;

import java.util.ArrayList;
import java.util.List;
import sqlancer.GlobalState;
import sqlancer.IgnoreMeException;
import sqlancer.SQLancerDBConnection;
import sqlancer.common.oracle.TestOracle;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.Query;
import sqlancer.common.query.SQLancerResultSet;
import sqlancer.common.schema.AbstractRowValue;

public abstract class PivotedQuerySynthesisBase<S extends GlobalState<?, ?, C>, R extends AbstractRowValue<?, ?, ?>, E, C extends SQLancerDBConnection>
implements TestOracle<S> {
    protected final ExpectedErrors errors = new ExpectedErrors();
    protected final List<E> rectifiedPredicates = new ArrayList();
    protected List<E> pivotRowExpression = new ArrayList();
    protected final S globalState;
    protected R pivotRow;

    protected PivotedQuerySynthesisBase(S globalState) {
        this.globalState = globalState;
    }

    @Override
    public final void check() throws Exception {
        this.rectifiedPredicates.clear();
        Query<C> pivotRowQuery = this.getRectifiedQuery();
        if (((GlobalState)this.globalState).getOptions().logEachSelect()) {
            ((GlobalState)this.globalState).getLogger().writeCurrent(pivotRowQuery.getQueryString());
        }
        Query<C> isContainedQuery = this.getContainmentCheckQuery(pivotRowQuery);
        if (((GlobalState)this.globalState).getOptions().logEachSelect()) {
            ((GlobalState)this.globalState).getLogger().writeCurrent(isContainedQuery.getQueryString());
        }
        ((GlobalState)this.globalState).getState().getLocalState().log(isContainedQuery.getQueryString());
        boolean pivotRowIsContained = this.containsRows(isContainedQuery);
        if (!pivotRowIsContained) {
            this.reportMissingPivotRow(pivotRowQuery);
        }
    }

    private boolean containsRows(Query<C> query) throws Exception {
        try (SQLancerResultSet result = query.executeAndGet(this.globalState, new String[0]);){
            if (result == null) {
                throw new IgnoreMeException();
            }
            boolean bl = !result.isClosed();
            return bl;
        }
    }

    protected void reportMissingPivotRow(Query<?> query) {
        ((GlobalState)this.globalState).getState().getLocalState().log("-- pivot row values:");
        String expectedPivotRowString = ((AbstractRowValue)this.pivotRow).asStringGroupedByTables();
        ((GlobalState)this.globalState).getState().getLocalState().log(expectedPivotRowString);
        StringBuilder sb = new StringBuilder();
        if (!this.rectifiedPredicates.isEmpty()) {
            sb.append("--\n-- rectified predicates and their expected values:\n");
            for (E rectifiedPredicate : this.rectifiedPredicates) {
                sb.append("--");
                sb.append(this.getExpectedValues(rectifiedPredicate).replace("\n", "\n-- "));
            }
            sb.append("\n");
        }
        if (!this.pivotRowExpression.isEmpty()) {
            sb.append("-- pivot row expressions and their expected values:\n");
            for (E pivotRowExpression : this.pivotRowExpression) {
                sb.append("--");
                sb.append(this.getExpectedValues(pivotRowExpression).replace("\n", "\n--"));
                sb.append("\n");
            }
        }
        ((GlobalState)this.globalState).getState().getLocalState().log(sb.toString());
        throw new AssertionError(query);
    }

    protected abstract Query<C> getContainmentCheckQuery(Query<?> var1) throws Exception;

    protected abstract Query<C> getRectifiedQuery() throws Exception;

    protected abstract String getExpectedValues(E var1);
}

