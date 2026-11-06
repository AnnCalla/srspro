/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.oracle;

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
import sqlancer.postgres.PostgresGlobalState;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.PostgresVisitor;
import sqlancer.postgres.ast.PostgresBinaryLogicalOperation;
import sqlancer.postgres.ast.PostgresColumnReference;
import sqlancer.postgres.ast.PostgresConstant;
import sqlancer.postgres.ast.PostgresExpression;
import sqlancer.postgres.ast.PostgresJoin;
import sqlancer.postgres.ast.PostgresSelect;
import sqlancer.postgres.ast.PostgresTableReference;
import sqlancer.postgres.gen.PostgresCommon;
import sqlancer.postgres.gen.PostgresExpressionGenerator;

public class PostgresCERTOracle
extends CERTOracleBase<PostgresGlobalState>
implements TestOracle<PostgresGlobalState> {
    private PostgresExpressionGenerator gen;
    private PostgresSelect select;

    public PostgresCERTOracle(PostgresGlobalState globalState) {
        super(globalState);
        PostgresCommon.addCommonExpressionErrors(this.errors);
        PostgresCommon.addCommonInsertUpdateErrors(this.errors);
        PostgresCommon.addGroupingErrors(this.errors);
        PostgresCommon.addCommonInsertUpdateErrors(this.errors);
        PostgresCommon.addCommonRangeExpressionErrors(this.errors);
    }

    @Override
    public void check() throws SQLException {
        this.queryPlan1Sequences = new ArrayList();
        this.queryPlan2Sequences = new ArrayList();
        PostgresSchema.PostgresTables tables = ((PostgresSchema)((PostgresGlobalState)this.state).getSchema()).getRandomTableNonEmptyTables();
        List<PostgresExpression> tableList = tables.getTables().stream().map(t -> new PostgresTableReference((PostgresSchema.PostgresTable)t)).collect(Collectors.toList());
        this.gen = new PostgresExpressionGenerator((PostgresGlobalState)this.state).setColumns(tables.getColumns());
        ArrayList fetchColumns = new ArrayList();
        fetchColumns.addAll(Randomly.nonEmptySubset(tables.getColumns()).stream().map(c -> new PostgresColumnReference((PostgresSchema.PostgresColumn)c)).collect(Collectors.toList()));
        this.select = new PostgresSelect();
        this.select.setFetchColumns(fetchColumns);
        this.select.setFromList(tableList);
        List<PostgresExpression> joins = PostgresJoin.getJoins(tableList, (PostgresGlobalState)this.state);
        this.select.setJoinList(joins);
        this.select.setSelectType(Randomly.fromOptions(PostgresSelect.SelectType.values()));
        if (Randomly.getBoolean()) {
            this.select.setWhereClause(this.gen.generateExpression(0, PostgresSchema.PostgresDataType.BOOLEAN));
        }
        if (Randomly.getBoolean()) {
            this.select.setGroupByExpressions(fetchColumns);
            if (Randomly.getBoolean()) {
                this.select.setWhereClause(this.gen.generateExpression(0, PostgresSchema.PostgresDataType.BOOLEAN));
            }
        }
        String queryString1 = PostgresVisitor.asString(this.select);
        int rowCount1 = this.getRow(this.state, queryString1, this.queryPlan1Sequences);
        boolean increase = this.mutate(CERTOracleBase.Mutator.LIMIT);
        String queryString2 = PostgresVisitor.asString(this.select);
        int rowCount2 = this.getRow(this.state, queryString2, this.queryPlan2Sequences);
        if (DBMSCommon.editDistance(this.queryPlan1Sequences, this.queryPlan2Sequences) > 1) {
            return;
        }
        if (increase && rowCount1 > rowCount2 + 1 || !increase && rowCount1 + 1 < rowCount2) {
            throw new AssertionError((Object)("Inconsistent result for query: EXPLAIN " + queryString1 + "; --" + rowCount1 + "\nEXPLAIN " + queryString2 + "; --" + rowCount2));
        }
    }

    @Override
    protected boolean mutateJoin() {
        if (this.select.getJoinList().isEmpty()) {
            return false;
        }
        PostgresJoin join = (PostgresJoin)Randomly.fromList(this.select.getJoinList());
        if (join.getType() == PostgresJoin.PostgresJoinType.CROSS) {
            ArrayList<PostgresSchema.PostgresColumn> columns = new ArrayList<PostgresSchema.PostgresColumn>();
            columns.addAll(((PostgresTableReference)join.getLeftTable()).getTable().getColumns());
            columns.addAll(((PostgresTableReference)join.getRightTable()).getTable().getColumns());
            PostgresExpressionGenerator joinGen2 = new PostgresExpressionGenerator((PostgresGlobalState)this.state).setColumns(columns);
            join.setOnClause(joinGen2.generateExpression(0, PostgresSchema.PostgresDataType.BOOLEAN));
        }
        PostgresJoin.PostgresJoinType newJoinType = PostgresJoin.PostgresJoinType.INNER;
        newJoinType = join.getType() == PostgresJoin.PostgresJoinType.LEFT || join.getType() == PostgresJoin.PostgresJoinType.RIGHT ? PostgresJoin.PostgresJoinType.getRandomExcept(PostgresJoin.PostgresJoinType.LEFT, PostgresJoin.PostgresJoinType.RIGHT) : PostgresJoin.PostgresJoinType.getRandomExcept(join.getType());
        boolean increase = join.getType().ordinal() < newJoinType.ordinal();
        join.setType(newJoinType);
        if (newJoinType == PostgresJoin.PostgresJoinType.CROSS) {
            join.setOnClause(null);
        }
        return increase;
    }

    @Override
    protected boolean mutateDistinct() {
        PostgresSelect.SelectType selectType = this.select.getSelectOption();
        if (selectType != PostgresSelect.SelectType.ALL) {
            this.select.setSelectType(PostgresSelect.SelectType.ALL);
            return true;
        }
        this.select.setSelectType(PostgresSelect.SelectType.DISTINCT);
        return false;
    }

    @Override
    protected boolean mutateWhere() {
        boolean increase;
        boolean bl = increase = this.select.getWhereClause() != null;
        if (increase) {
            this.select.setWhereClause(null);
        } else {
            this.select.setWhereClause(this.gen.generateExpression(0, PostgresSchema.PostgresDataType.BOOLEAN));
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
            this.select.setHavingClause(this.gen.generateExpression(0, PostgresSchema.PostgresDataType.BOOLEAN));
            return false;
        }
        if (this.select.getHavingClause() == null) {
            this.select.setHavingClause(this.gen.generateExpression(0, PostgresSchema.PostgresDataType.BOOLEAN));
            return false;
        }
        this.select.setHavingClause(null);
        return true;
    }

    @Override
    protected boolean mutateAnd() {
        if (this.select.getWhereClause() == null) {
            this.select.setWhereClause(this.gen.generateExpression(0, PostgresSchema.PostgresDataType.BOOLEAN));
        } else {
            PostgresBinaryLogicalOperation newWhere = new PostgresBinaryLogicalOperation((PostgresExpression)this.select.getWhereClause(), this.gen.generateExpression(0, PostgresSchema.PostgresDataType.BOOLEAN), PostgresBinaryLogicalOperation.BinaryLogicalOperator.AND);
            this.select.setWhereClause(newWhere);
        }
        return false;
    }

    @Override
    protected boolean mutateOr() {
        if (this.select.getWhereClause() == null) {
            this.select.setWhereClause(this.gen.generateExpression(0, PostgresSchema.PostgresDataType.BOOLEAN));
            return false;
        }
        PostgresBinaryLogicalOperation newWhere = new PostgresBinaryLogicalOperation((PostgresExpression)this.select.getWhereClause(), this.gen.generateExpression(0, PostgresSchema.PostgresDataType.BOOLEAN), PostgresBinaryLogicalOperation.BinaryLogicalOperator.OR);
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
            Randomly r = new Randomly();
            this.select.setLimitClause(PostgresConstant.createIntConstant((int)Math.abs(r.getInteger())));
        }
        return increase;
    }

    private int getRow(SQLGlobalState<?, ?> globalState, String selectStr, List<String> queryPlanSequences) throws AssertionError, SQLException {
        int row;
        block17: {
            row = -1;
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
            try (SQLancerResultSet rs = q.executeAndGet(globalState, new String[0]);){
                if (rs == null) break block17;
                while (rs.next()) {
                    String content = rs.getString(1).trim();
                    if (content.contains("rows=")) {
                        try {
                            int ind = content.indexOf("rows=");
                            int number = Integer.parseInt(content.substring(ind + 5).split(" ")[0]);
                            if (row == -1) {
                                row = number;
                            }
                        }
                        catch (Exception ind) {
                            // empty catch block
                        }
                    }
                    String[] planPart = content.split("-> ");
                    String plan = planPart[planPart.length - 1];
                    queryPlanSequences.add(plan.split("  ")[0].trim());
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

