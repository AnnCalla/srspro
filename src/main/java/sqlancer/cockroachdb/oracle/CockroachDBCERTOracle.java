/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.oracle;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.SQLGlobalState;
import sqlancer.cockroachdb.CockroachDBCommon;
import sqlancer.cockroachdb.CockroachDBErrors;
import sqlancer.cockroachdb.CockroachDBProvider;
import sqlancer.cockroachdb.CockroachDBSchema;
import sqlancer.cockroachdb.CockroachDBVisitor;
import sqlancer.cockroachdb.ast.CockroachDBBinaryLogicalOperation;
import sqlancer.cockroachdb.ast.CockroachDBColumnReference;
import sqlancer.cockroachdb.ast.CockroachDBExpression;
import sqlancer.cockroachdb.ast.CockroachDBJoin;
import sqlancer.cockroachdb.ast.CockroachDBSelect;
import sqlancer.cockroachdb.ast.CockroachDBTableReference;
import sqlancer.cockroachdb.gen.CockroachDBExpressionGenerator;
import sqlancer.common.DBMSCommon;
import sqlancer.common.oracle.CERTOracleBase;
import sqlancer.common.oracle.TestOracle;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.common.query.SQLancerResultSet;

public class CockroachDBCERTOracle
extends CERTOracleBase<CockroachDBProvider.CockroachDBGlobalState>
implements TestOracle<CockroachDBProvider.CockroachDBGlobalState> {
    private CockroachDBExpressionGenerator gen;
    private CockroachDBSelect select;

    public CockroachDBCERTOracle(CockroachDBProvider.CockroachDBGlobalState globalState) {
        super(globalState);
        CockroachDBErrors.addExpressionErrors(this.errors);
    }

    @Override
    public void check() throws SQLException {
        this.queryPlan1Sequences = new ArrayList();
        this.queryPlan2Sequences = new ArrayList();
        CockroachDBSchema.CockroachDBTables tables = ((CockroachDBSchema)((CockroachDBProvider.CockroachDBGlobalState)this.state).getSchema()).getRandomTableNonEmptyTables(2);
        List<CockroachDBExpression> tableList = CockroachDBCommon.getTableReferences(tables.getTables().stream().map(t -> new CockroachDBTableReference((CockroachDBSchema.CockroachDBTable)t)).collect(Collectors.toList()));
        this.gen = (CockroachDBExpressionGenerator)new CockroachDBExpressionGenerator((CockroachDBProvider.CockroachDBGlobalState)this.state).setColumns(tables.getColumns());
        ArrayList fetchColumns = new ArrayList();
        fetchColumns.addAll(Randomly.nonEmptySubset(tables.getColumns()).stream().map(c -> new CockroachDBColumnReference((CockroachDBSchema.CockroachDBColumn)c)).collect(Collectors.toList()));
        this.select = new CockroachDBSelect();
        this.select.setFetchColumns(fetchColumns);
        this.select.setFromList(tableList);
        this.select.setDistinct(Randomly.getBoolean());
        if (Randomly.getBoolean()) {
            this.select.setWhereClause(this.gen.generateExpression(CockroachDBSchema.CockroachDBDataType.BOOL.get()));
        }
        if (Randomly.getBoolean()) {
            this.select.setGroupByExpressions(fetchColumns);
            if (Randomly.getBoolean()) {
                this.select.setHavingClause(this.gen.generateExpression(CockroachDBSchema.CockroachDBDataType.BOOL.get()));
            }
        }
        List<CockroachDBExpression> joinExpressions = this.getJoins(tableList, (CockroachDBProvider.CockroachDBGlobalState)this.state);
        this.select.setJoinList(joinExpressions);
        String queryString1 = CockroachDBVisitor.asString(this.select);
        int rowCount1 = this.getRow(this.state, queryString1, this.queryPlan1Sequences);
        boolean increase = this.mutate(new CERTOracleBase.Mutator[0]);
        String queryString2 = CockroachDBVisitor.asString(this.select);
        int rowCount2 = this.getRow(this.state, queryString2, this.queryPlan2Sequences);
        if (DBMSCommon.editDistance(this.queryPlan1Sequences, this.queryPlan2Sequences) > 1) {
            return;
        }
        if (increase && rowCount1 > rowCount2 || !increase && rowCount1 < rowCount2) {
            throw new AssertionError((Object)("Inconsistent result for query: EXPLAIN " + queryString1 + "; --" + rowCount1 + "\nEXPLAIN " + queryString2 + "; --" + rowCount2));
        }
    }

    private List<CockroachDBExpression> getJoins(List<CockroachDBExpression> tableList, CockroachDBProvider.CockroachDBGlobalState globalState) throws AssertionError {
        ArrayList<CockroachDBExpression> joinExpressions = new ArrayList<CockroachDBExpression>();
        while (tableList.size() >= 2 && Randomly.getPercentage() < 0.8) {
            CockroachDBTableReference leftTable = (CockroachDBTableReference)tableList.remove(0);
            CockroachDBTableReference rightTable = (CockroachDBTableReference)tableList.remove(0);
            ArrayList columns = new ArrayList(leftTable.getTable().getColumns());
            columns.addAll(rightTable.getTable().getColumns());
            CockroachDBExpressionGenerator joinGen = (CockroachDBExpressionGenerator)new CockroachDBExpressionGenerator(globalState).setColumns(columns);
            joinExpressions.add(CockroachDBJoin.createJoin(leftTable, rightTable, CockroachDBJoin.JoinType.getRandomExcept(CockroachDBJoin.JoinType.NATURAL), joinGen.generateExpression(CockroachDBSchema.CockroachDBDataType.BOOL.get())));
        }
        return joinExpressions;
    }

    @Override
    protected boolean mutateJoin() {
        if (this.select.getJoinList().isEmpty()) {
            return false;
        }
        CockroachDBJoin join = (CockroachDBJoin)Randomly.fromList(this.select.getJoinList());
        if (join.getJoinType() == CockroachDBJoin.JoinType.CROSS) {
            ArrayList columns = new ArrayList();
            columns.addAll(((CockroachDBTableReference)join.getLeftTable()).getTable().getColumns());
            columns.addAll(((CockroachDBTableReference)join.getRightTable()).getTable().getColumns());
            CockroachDBExpressionGenerator joinGen2 = (CockroachDBExpressionGenerator)new CockroachDBExpressionGenerator((CockroachDBProvider.CockroachDBGlobalState)this.state).setColumns(columns);
            join.setOnCondition(joinGen2.generateExpression(CockroachDBSchema.CockroachDBDataType.BOOL.get()));
        }
        CockroachDBJoin.JoinType newJoinType = CockroachDBJoin.JoinType.INNER;
        newJoinType = join.getJoinType() == CockroachDBJoin.JoinType.LEFT || join.getJoinType() == CockroachDBJoin.JoinType.RIGHT ? CockroachDBJoin.JoinType.getRandomExcept(CockroachDBJoin.JoinType.NATURAL, CockroachDBJoin.JoinType.LEFT, CockroachDBJoin.JoinType.RIGHT) : CockroachDBJoin.JoinType.getRandomExcept(CockroachDBJoin.JoinType.NATURAL, join.getJoinType());
        assert (newJoinType != CockroachDBJoin.JoinType.NATURAL);
        boolean increase = join.getJoinType().ordinal() < newJoinType.ordinal();
        join.setJoinType(newJoinType);
        return increase;
    }

    @Override
    protected boolean mutateDistinct() {
        boolean increase = this.select.isDistinct();
        this.select.setDistinct(!this.select.isDistinct());
        return increase;
    }

    @Override
    protected boolean mutateWhere() {
        boolean increase;
        boolean bl = increase = this.select.getWhereClause() != null;
        if (increase) {
            this.select.setWhereClause(null);
        } else {
            this.select.setWhereClause(this.gen.generateExpression(CockroachDBSchema.CockroachDBDataType.BOOL.get()));
        }
        return increase;
    }

    @Override
    protected boolean mutateGroupBy() {
        boolean increase;
        boolean bl = increase = this.select.getGroupByExpressions().size() > 0;
        if (increase) {
            this.select.clearGroupByExpressions();
        } else {
            this.select.setGroupByExpressions(this.select.getFetchColumns());
        }
        return increase;
    }

    @Override
    protected boolean mutateHaving() {
        if (this.select.getGroupByExpressions().size() == 0) {
            this.select.setGroupByExpressions(this.select.getFetchColumns());
            this.select.setHavingClause(this.gen.generateExpression(CockroachDBSchema.CockroachDBDataType.BOOL.get()));
            return false;
        }
        if (this.select.getHavingClause() == null) {
            this.select.setHavingClause(this.gen.generateExpression(CockroachDBSchema.CockroachDBDataType.BOOL.get()));
            return false;
        }
        this.select.setHavingClause(null);
        return true;
    }

    @Override
    protected boolean mutateAnd() {
        if (this.select.getWhereClause() == null) {
            this.select.setWhereClause(this.gen.generateExpression(CockroachDBSchema.CockroachDBDataType.BOOL.get()));
        } else {
            CockroachDBBinaryLogicalOperation newWhere = new CockroachDBBinaryLogicalOperation((CockroachDBExpression)this.select.getWhereClause(), this.gen.generateExpression(CockroachDBSchema.CockroachDBDataType.BOOL.get()), CockroachDBBinaryLogicalOperation.CockroachDBBinaryLogicalOperator.AND);
            this.select.setWhereClause(newWhere);
        }
        return false;
    }

    @Override
    protected boolean mutateOr() {
        if (this.select.getWhereClause() == null) {
            this.select.setWhereClause(this.gen.generateExpression(CockroachDBSchema.CockroachDBDataType.BOOL.get()));
            return false;
        }
        CockroachDBBinaryLogicalOperation newWhere = new CockroachDBBinaryLogicalOperation((CockroachDBExpression)this.select.getWhereClause(), this.gen.generateExpression(CockroachDBSchema.CockroachDBDataType.BOOL.get()), CockroachDBBinaryLogicalOperation.CockroachDBBinaryLogicalOperator.OR);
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
            this.select.setLimitClause(this.gen.generateConstant(CockroachDBSchema.CockroachDBDataType.INT.get()));
        }
        return increase;
    }

    private int getRow(SQLGlobalState<?, ?> globalState, String selectStr, List<String> queryPlanSequences) throws AssertionError, SQLException {
        int row;
        block17: {
            row = -1;
            String explainQuery = "EXPLAIN (VERBOSE) " + selectStr;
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
            try (SQLancerResultSet rs = q.executeAndGet(globalState, new String[0]);){
                if (rs == null) break block17;
                while (rs.next()) {
                    String content = rs.getString(1);
                    if (content.contains("count:")) {
                        try {
                            int number = Integer.parseInt(content.split("count: ")[1].split(" ")[0].replace(",", ""));
                            if (row == -1) {
                                row = number;
                            }
                        }
                        catch (Exception number) {
                            // empty catch block
                        }
                    }
                    if (!content.contains("• ")) continue;
                    String operation = content.split("• ")[1].split(" ")[0];
                    queryPlanSequences.add(operation);
                }
            }
            catch (Exception e) {
                throw new AssertionError(q.getQueryString(), e);
            }
        }
        if (row == -1) {
            throw new IgnoreMeException();
        }
        return row;
    }
}

