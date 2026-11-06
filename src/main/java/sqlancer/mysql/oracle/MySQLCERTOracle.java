/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.oracle;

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
import sqlancer.mysql.MySQLErrors;
import sqlancer.mysql.MySQLGlobalState;
import sqlancer.mysql.MySQLSchema;
import sqlancer.mysql.MySQLVisitor;
import sqlancer.mysql.ast.MySQLBinaryLogicalOperation;
import sqlancer.mysql.ast.MySQLColumnReference;
import sqlancer.mysql.ast.MySQLExpression;
import sqlancer.mysql.ast.MySQLSelect;
import sqlancer.mysql.ast.MySQLTableReference;
import sqlancer.mysql.gen.MySQLExpressionGenerator;

public class MySQLCERTOracle
extends CERTOracleBase<MySQLGlobalState>
implements TestOracle<MySQLGlobalState> {
    private MySQLExpressionGenerator gen;
    private MySQLSelect select;

    public MySQLCERTOracle(MySQLGlobalState globalState) {
        super(globalState);
        MySQLErrors.addExpressionErrors(this.errors);
    }

    @Override
    public void check() throws SQLException {
        this.queryPlan1Sequences = new ArrayList();
        this.queryPlan2Sequences = new ArrayList();
        MySQLSchema.MySQLTables tables = ((MySQLSchema)((MySQLGlobalState)this.state).getSchema()).getRandomTableNonEmptyTables();
        this.gen = (MySQLExpressionGenerator)new MySQLExpressionGenerator((MySQLGlobalState)this.state).setColumns(tables.getColumns());
        ArrayList fetchColumns = new ArrayList();
        fetchColumns.addAll(Randomly.nonEmptySubset(tables.getColumns()).stream().map(c -> new MySQLColumnReference((MySQLSchema.MySQLColumn)c, null)).collect(Collectors.toList()));
        List tableList = tables.getTables().stream().map(t -> new MySQLTableReference((MySQLSchema.MySQLTable)t)).collect(Collectors.toList());
        this.select = new MySQLSelect();
        this.select.setFetchColumns(fetchColumns);
        this.select.setFromList(tableList);
        this.select.setSelectType(Randomly.fromOptions(MySQLSelect.SelectType.values()));
        if (Randomly.getBoolean()) {
            this.select.setWhereClause((MySQLExpression)this.gen.generateExpression());
        }
        if (Randomly.getBoolean()) {
            this.select.setGroupByExpressions(fetchColumns);
            if (Randomly.getBoolean()) {
                this.select.setHavingClause((MySQLExpression)this.gen.generateExpression());
            }
        }
        String queryString1 = MySQLVisitor.asString(this.select);
        int rowCount1 = this.getRow(this.state, queryString1, this.queryPlan1Sequences);
        boolean increase = this.mutate(CERTOracleBase.Mutator.JOIN, CERTOracleBase.Mutator.LIMIT);
        String queryString2 = MySQLVisitor.asString(this.select);
        int rowCount2 = this.getRow(this.state, queryString2, this.queryPlan2Sequences);
        if (DBMSCommon.editDistance(this.queryPlan1Sequences, this.queryPlan2Sequences) > 1) {
            return;
        }
        if (increase && rowCount1 > rowCount2 || !increase && rowCount1 < rowCount2) {
            throw new AssertionError((Object)("Inconsistent result for query: EXPLAIN " + queryString1 + "; --" + rowCount1 + "\nEXPLAIN " + queryString2 + "; --" + rowCount2));
        }
    }

    @Override
    protected boolean mutateDistinct() {
        MySQLSelect.SelectType selectType = this.select.getFromOptions();
        if (selectType != MySQLSelect.SelectType.ALL) {
            this.select.setSelectType(MySQLSelect.SelectType.ALL);
            return true;
        }
        this.select.setSelectType(MySQLSelect.SelectType.DISTINCT);
        return false;
    }

    @Override
    protected boolean mutateWhere() {
        boolean increase;
        boolean bl = increase = this.select.getWhereClause() != null;
        if (increase) {
            this.select.setWhereClause(null);
        } else {
            this.select.setWhereClause((MySQLExpression)this.gen.generateExpression());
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
            this.select.setHavingClause((MySQLExpression)this.gen.generateExpression());
            return false;
        }
        if (this.select.getHavingClause() == null) {
            this.select.setHavingClause((MySQLExpression)this.gen.generateExpression());
            return false;
        }
        this.select.setHavingClause(null);
        return true;
    }

    @Override
    protected boolean mutateAnd() {
        if (this.select.getWhereClause() == null) {
            this.select.setWhereClause((MySQLExpression)this.gen.generateExpression());
        } else {
            MySQLBinaryLogicalOperation newWhere = new MySQLBinaryLogicalOperation((MySQLExpression)this.select.getWhereClause(), (MySQLExpression)this.gen.generateExpression(), MySQLBinaryLogicalOperation.MySQLBinaryLogicalOperator.AND);
            this.select.setWhereClause(newWhere);
        }
        return false;
    }

    @Override
    protected boolean mutateOr() {
        if (this.select.getWhereClause() == null) {
            this.select.setWhereClause((MySQLExpression)this.gen.generateExpression());
            return false;
        }
        MySQLBinaryLogicalOperation newWhere = new MySQLBinaryLogicalOperation((MySQLExpression)this.select.getWhereClause(), (MySQLExpression)this.gen.generateExpression(), MySQLBinaryLogicalOperation.MySQLBinaryLogicalOperator.OR);
        this.select.setWhereClause(newWhere);
        return true;
    }

    private int getRow(SQLGlobalState<?, ?> globalState, String selectStr, List<String> queryPlanSequences) throws AssertionError, SQLException {
        int row = -1;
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
            if (rs != null) {
                while (rs.next()) {
                    int estRows = rs.getInt(10);
                    if (row == -1) {
                        row = estRows;
                    }
                    String operation = rs.getString(2);
                    queryPlanSequences.add(operation);
                }
            }
        }
        catch (Exception e) {
            throw new AssertionError(q.getQueryString(), e);
        }
        if (row == -1) {
            throw new IgnoreMeException();
        }
        return row;
    }
}

