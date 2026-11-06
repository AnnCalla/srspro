/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.oracle;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.SQLGlobalState;
import sqlancer.common.DBMSCommon;
import sqlancer.common.oracle.CERTOracleBase;
import sqlancer.common.oracle.TestOracle;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.common.query.SQLancerResultSet;
import sqlancer.tidb.TiDBErrors;
import sqlancer.tidb.TiDBExpressionGenerator;
import sqlancer.tidb.TiDBProvider;
import sqlancer.tidb.TiDBSchema;
import sqlancer.tidb.ast.TiDBBinaryLogicalOperation;
import sqlancer.tidb.ast.TiDBColumnReference;
import sqlancer.tidb.ast.TiDBExpression;
import sqlancer.tidb.ast.TiDBJoin;
import sqlancer.tidb.ast.TiDBSelect;
import sqlancer.tidb.ast.TiDBTableReference;
import sqlancer.tidb.visitor.TiDBVisitor;

public class TiDBCERTOracle
extends CERTOracleBase<TiDBProvider.TiDBGlobalState>
implements TestOracle<TiDBProvider.TiDBGlobalState> {
    private TiDBExpressionGenerator gen;
    private TiDBSelect select;

    public TiDBCERTOracle(TiDBProvider.TiDBGlobalState globalState) {
        super(globalState);
        TiDBErrors.addExpressionErrors(this.errors);
    }

    @Override
    public void check() throws SQLException {
        this.queryPlan1Sequences = new ArrayList();
        this.queryPlan2Sequences = new ArrayList();
        TiDBSchema.TiDBTables tables = ((TiDBSchema)((TiDBProvider.TiDBGlobalState)this.state).getSchema()).getRandomTableNonEmptyTables();
        this.gen = (TiDBExpressionGenerator)new TiDBExpressionGenerator((TiDBProvider.TiDBGlobalState)this.state).setColumns(tables.getColumns());
        this.select = new TiDBSelect();
        ArrayList fetchColumns = new ArrayList();
        fetchColumns.addAll(Randomly.nonEmptySubset(tables.getColumns()).stream().map(c -> new TiDBColumnReference((TiDBSchema.TiDBColumn)c)).collect(Collectors.toList()));
        this.select.setFetchColumns(fetchColumns);
        List<TiDBExpression> tableList = tables.getTables().stream().map(t -> new TiDBTableReference((TiDBSchema.TiDBTable)t)).collect(Collectors.toList());
        List<TiDBExpression> joins = TiDBJoin.getJoinsWithoutNature(tableList, (TiDBProvider.TiDBGlobalState)this.state);
        this.select.setJoinList(joins);
        this.select.setFromList(tableList);
        if (Randomly.getBoolean()) {
            this.select.setWhereClause((TiDBExpression)this.gen.generateExpression());
        }
        if (Randomly.getBooleanWithRatherLowProbability()) {
            this.select.setOrderByClauses(this.gen.generateOrderBys());
        }
        if (Randomly.getBoolean()) {
            this.select.setGroupByExpressions(this.select.getFetchColumns());
            if (Randomly.getBoolean()) {
                this.select.setHavingClause((TiDBExpression)this.gen.generateHavingClause());
            }
        }
        if (Randomly.getBoolean()) {
            this.select.setLimitClause((TiDBExpression)this.gen.generateExpression());
        }
        if (Randomly.getBoolean()) {
            this.select.setOffsetClause((TiDBExpression)this.gen.generateExpression());
        }
        String queryString1 = TiDBVisitor.asString(this.select);
        double rowCount1 = this.getRow(this.state, queryString1, this.queryPlan1Sequences);
        boolean increase = this.mutate(CERTOracleBase.Mutator.DISTINCT);
        String queryString2 = TiDBVisitor.asString(this.select);
        double rowCount2 = this.getRow(this.state, queryString2, this.queryPlan2Sequences);
        if (!DBMSCommon.areQueryPlanSequencesSimilar(this.queryPlan1Sequences, this.queryPlan2Sequences)) {
            return;
        }
        if (increase && rowCount1 > rowCount2 + 1.0 || !increase && rowCount1 + 1.0 < rowCount2) {
            throw new AssertionError((Object)("Inconsistent result for query: EXPLAIN " + queryString1 + "; --" + rowCount1 + "\nEXPLAIN " + queryString2 + "; --" + rowCount2));
        }
    }

    @Override
    protected boolean mutateJoin() {
        if (this.select.getJoinList().isEmpty()) {
            return false;
        }
        TiDBJoin join = (TiDBJoin)Randomly.fromList(this.select.getJoinList());
        if (join.getJoinType() == TiDBJoin.JoinType.CROSS) {
            ArrayList columns = new ArrayList();
            columns.addAll(((TiDBTableReference)join.getLeftTable()).getTable().getColumns());
            columns.addAll(((TiDBTableReference)join.getRightTable()).getTable().getColumns());
            TiDBExpressionGenerator joinGen2 = (TiDBExpressionGenerator)new TiDBExpressionGenerator((TiDBProvider.TiDBGlobalState)this.state).setColumns(columns);
            join.setOnCondition((TiDBExpression)joinGen2.generateExpression());
        }
        TiDBJoin.JoinType newJoinType = TiDBJoin.JoinType.INNER;
        newJoinType = join.getJoinType() == TiDBJoin.JoinType.LEFT || join.getJoinType() == TiDBJoin.JoinType.RIGHT ? TiDBJoin.JoinType.getRandomExcept(TiDBJoin.JoinType.NATURAL, TiDBJoin.JoinType.LEFT, TiDBJoin.JoinType.RIGHT) : TiDBJoin.JoinType.getRandomExcept(TiDBJoin.JoinType.NATURAL, join.getJoinType());
        assert (newJoinType != TiDBJoin.JoinType.NATURAL);
        boolean increase = join.getJoinType().ordinal() < newJoinType.ordinal();
        join.setJoinType(newJoinType);
        if (newJoinType == TiDBJoin.JoinType.CROSS) {
            join.setOnCondition(null);
        }
        return increase;
    }

    @Override
    protected boolean mutateWhere() {
        boolean increase;
        boolean bl = increase = this.select.getWhereClause() != null;
        if (increase) {
            this.select.setWhereClause(null);
        } else {
            this.select.setWhereClause((TiDBExpression)this.gen.generateExpression());
        }
        return increase;
    }

    @Override
    protected boolean mutateGroupBy() {
        boolean increase;
        boolean bl = increase = this.select.getGroupByExpressions().size() > 0;
        if (increase) {
            this.select.clearGroupByExpressions();
            this.select.clearHavingClause();
        } else {
            this.select.setGroupByExpressions(this.select.getFetchColumns());
        }
        return increase;
    }

    @Override
    protected boolean mutateHaving() {
        if (this.select.getGroupByExpressions().size() == 0) {
            this.select.setGroupByExpressions(this.select.getFetchColumns());
            this.select.setHavingClause((TiDBExpression)this.gen.generateExpression());
            return false;
        }
        if (this.select.getHavingClause() == null) {
            this.select.setHavingClause((TiDBExpression)this.gen.generateExpression());
            return false;
        }
        this.select.setHavingClause(null);
        return true;
    }

    @Override
    protected boolean mutateAnd() {
        if (this.select.getWhereClause() == null) {
            this.select.setWhereClause((TiDBExpression)this.gen.generateExpression());
        } else {
            TiDBBinaryLogicalOperation newWhere = new TiDBBinaryLogicalOperation((TiDBExpression)this.select.getWhereClause(), (TiDBExpression)this.gen.generateExpression(), TiDBBinaryLogicalOperation.TiDBBinaryLogicalOperator.AND);
            this.select.setWhereClause(newWhere);
        }
        return false;
    }

    @Override
    protected boolean mutateOr() {
        if (this.select.getWhereClause() == null) {
            this.select.setWhereClause((TiDBExpression)this.gen.generateExpression());
            return false;
        }
        TiDBBinaryLogicalOperation newWhere = new TiDBBinaryLogicalOperation((TiDBExpression)this.select.getWhereClause(), (TiDBExpression)this.gen.generateExpression(), TiDBBinaryLogicalOperation.TiDBBinaryLogicalOperator.OR);
        this.select.setWhereClause(newWhere);
        return true;
    }

    @Override
    protected boolean mutateLimit() {
        boolean increase;
        boolean bl = increase = this.select.getLimitClause() != null;
        if (increase) {
            this.select.setLimitClause(null);
        } else {
            this.select.setLimitClause(this.gen.generateConstant(TiDBSchema.TiDBDataType.INT));
        }
        return increase;
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    private double getRow(SQLGlobalState<?, ?> globalState, String selectStr, List<String> queryPlanSequences) throws AssertionError, SQLException {
        double row = -1.0;
        String explainQuery = "EXPLAIN " + selectStr;
        if (globalState.getOptions().logEachSelect()) {
            globalState.getLogger().writeCurrent(explainQuery);
            try {
                globalState.getLogger().getCurrentFileWriter().flush();
            }
            catch (IOException e) {
                e.printStackTrace();
            }
        }
        SQLQueryAdapter q = new SQLQueryAdapter(explainQuery, this.errors);
        try {
            SQLancerResultSet rs = q.executeAndGet(globalState, new String[0]);
            try {
                if (rs != null && rs.next()) {
                    double estRows = Double.parseDouble(rs.getString(2));
                    if (row == -1.0) {
                        row = estRows;
                    }
                    String operation = rs.getString(1).split("_")[0];
                    queryPlanSequences.add(operation);
                    double d = estRows;
                    if (rs == null) return d;
                    rs.close();
                    return d;
                }
                if (rs != null) {
                    rs.close();
                }
            }
            catch (Throwable throwable) {
                if (rs == null) throw throwable;
                try {
                    rs.close();
                    throw throwable;
                }
                catch (Throwable throwable2) {
                    throwable.addSuppressed(throwable2);
                }
                throw throwable;
            }
        }
        catch (Exception e) {
            throw new AssertionError(q.getQueryString(), e);
        }
        if (row != -1.0) return row;
        throw new IgnoreMeException();
    }
}

