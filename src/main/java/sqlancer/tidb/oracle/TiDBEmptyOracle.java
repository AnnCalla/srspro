/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.oracle;

import java.sql.SQLException;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.ComparatorHelper;
import sqlancer.Randomly;
import sqlancer.common.oracle.CERTOracleBase;
import sqlancer.common.oracle.TestOracle;
import sqlancer.tidb.TiDBErrors;
import sqlancer.tidb.TiDBExpressionGenerator;
import sqlancer.tidb.TiDBProvider;
import sqlancer.tidb.TiDBSchema;
import sqlancer.tidb.ast.TiDBColumnReference;
import sqlancer.tidb.ast.TiDBConstant;
import sqlancer.tidb.ast.TiDBExpression;
import sqlancer.tidb.ast.TiDBJoin;
import sqlancer.tidb.ast.TiDBSelect;
import sqlancer.tidb.ast.TiDBTableReference;
import sqlancer.tidb.visitor.TiDBVisitor;

public class TiDBEmptyOracle
extends CERTOracleBase<TiDBProvider.TiDBGlobalState>
implements TestOracle<TiDBProvider.TiDBGlobalState> {
    private TiDBExpressionGenerator gen;
    private TiDBSelect select;

    public TiDBEmptyOracle(TiDBProvider.TiDBGlobalState globalState) {
        super(globalState);
        TiDBErrors.addExpressionErrors(this.errors);
    }

    @Override
    public void check() throws SQLException {
        TiDBSchema.TiDBTables tables = ((TiDBSchema)((TiDBProvider.TiDBGlobalState)this.state).getSchema()).getRandomTableNonEmptyTables(2);
        List<TiDBExpression> tableList = tables.getTables().stream().map(t -> new TiDBTableReference((TiDBSchema.TiDBTable)t)).collect(Collectors.toList());
        this.gen = (TiDBExpressionGenerator)new TiDBExpressionGenerator((TiDBProvider.TiDBGlobalState)this.state).setColumns(tables.getColumns());
        this.select = new TiDBSelect();
        List fetchColumns = ((TiDBTableReference)tableList.get(0)).getTable().getColumns().stream().map(c -> new TiDBColumnReference((TiDBSchema.TiDBColumn)c)).collect(Collectors.toList());
        this.select.setFetchColumns(fetchColumns);
        this.select.setFromList(tableList.stream().limit(1L).collect(Collectors.toList()));
        String tableStr = TiDBVisitor.asString((TiDBExpression)tableList.get(1));
        TiDBConstant limitClause = this.generateLimit();
        TiDBExpression filter = null;
        int strategy = ((TiDBProvider.TiDBGlobalState)this.state).getRandomly().getintMintoMax(1, 2);
        switch (strategy) {
            case 1: {
                Object firstQueryString;
                TiDBJoin.JoinType joinType = Randomly.fromOptions(TiDBJoin.JoinType.CROSS, TiDBJoin.JoinType.INNER, TiDBJoin.JoinType.STRAIGHT, TiDBJoin.JoinType.LEFT, TiDBJoin.JoinType.RIGHT, TiDBJoin.JoinType.SEMI, TiDBJoin.JoinType.ANTI);
                List<TiDBJoin> joinList = TiDBJoin.getJoinOppositeCon(tableList, (TiDBProvider.TiDBGlobalState)this.state, joinType);
                this.select.setJoinList(joinList.stream().limit(1L).map(j -> j).collect(Collectors.toList()));
                if (joinType != TiDBJoin.JoinType.SEMI && joinType != TiDBJoin.JoinType.ANTI) {
                    filter = joinList.get(1).getOnCondition();
                    if (Randomly.getBoolean()) {
                        this.select.setWhereClause((TiDBExpression)this.gen.generateExpression());
                        this.select.setHavingClause(filter);
                    } else {
                        this.select.setWhereClause(filter);
                        this.select.setHavingClause((TiDBExpression)this.gen.generateExpression());
                    }
                    firstQueryString = TiDBVisitor.asString(this.select);
                } else {
                    firstQueryString = TiDBVisitor.asString(this.select);
                    filter = joinList.get(0).getOnCondition();
                    String filterStr = TiDBVisitor.asString(filter);
                    firstQueryString = joinType == TiDBJoin.JoinType.SEMI ? (String)firstQueryString + " HAVING NOT EXISTS (SELECT 1 FROM " + tableStr + " WHERE " + filterStr + ")" : (String)firstQueryString + " HAVING EXISTS (SELECT 1 FROM " + tableStr + " WHERE " + filterStr + ")";
                }
                int selectIndex = ((String)firstQueryString).indexOf("SELECT") + 6;
                int fromIndex = ((String)firstQueryString).indexOf("FROM");
                firstQueryString = ((String)firstQueryString).substring(0, selectIndex) + " * " + ((String)firstQueryString).substring(fromIndex);
                List<List<String>> firstResultSet = ComparatorHelper.getResultSetAllColumnAsString((String)firstQueryString, this.errors, this.state);
                ComparatorHelper.assumeResultSetIsEmpty(firstResultSet, (String)firstQueryString, this.state);
                break;
            }
            case 2: {
                Object firstQueryString;
                if (Randomly.getBoolean()) {
                    this.select.setOrderByClauses(fetchColumns);
                }
                TiDBJoin.JoinType joinType = Randomly.fromOptions(TiDBJoin.JoinType.CROSS, TiDBJoin.JoinType.INNER, TiDBJoin.JoinType.STRAIGHT, TiDBJoin.JoinType.LEFT, TiDBJoin.JoinType.RIGHT, TiDBJoin.JoinType.SEMI, TiDBJoin.JoinType.ANTI);
                List<TiDBJoin> joinList = TiDBJoin.getJoinOppositeCon(tableList, (TiDBProvider.TiDBGlobalState)this.state, joinType);
                this.select.setJoinList(joinList.stream().limit(1L).map(j -> j).collect(Collectors.toList()));
                if (joinType != TiDBJoin.JoinType.SEMI && joinType != TiDBJoin.JoinType.ANTI) {
                    this.select.setWhereClause((TiDBExpression)this.gen.generateExpression());
                    firstQueryString = TiDBVisitor.asString(this.select);
                    int selectIndex = ((String)firstQueryString).indexOf("SELECT") + 6;
                    int fromIndex = ((String)firstQueryString).indexOf("FROM");
                    filter = joinList.get(1).getOnCondition();
                    String filterStr = TiDBVisitor.asString(filter);
                    firstQueryString = ((String)firstQueryString).substring(0, selectIndex) + " COUNT(CASE WHEN " + filterStr + " THEN 1 END) " + ((String)firstQueryString).substring(fromIndex);
                } else {
                    filter = joinList.get(0).getOnCondition();
                    String filterStr = TiDBVisitor.asString(filter);
                    firstQueryString = TiDBVisitor.asString(this.select);
                    int selectIndex = ((String)firstQueryString).indexOf("SELECT") + 6;
                    int fromIndex = ((String)firstQueryString).indexOf("FROM");
                    firstQueryString = joinType == TiDBJoin.JoinType.SEMI ? ((String)firstQueryString).substring(0, selectIndex) + " COUNT(CASE WHEN NOT EXISTS (SELECT 1 FROM " + tableStr + " WHERE " + filterStr + ") THEN 1 END) " + ((String)firstQueryString).substring(fromIndex) : ((String)firstQueryString).substring(0, selectIndex) + " COUNT(CASE WHEN EXISTS (SELECT 1 FROM " + tableStr + " WHERE " + filterStr + ") THEN 1 END) " + ((String)firstQueryString).substring(fromIndex);
                }
                List<List<String>> firstResultSet = ComparatorHelper.getResultSetAllColumnAsString((String)firstQueryString, this.errors, this.state);
                ComparatorHelper.assumeResultIsZero(firstResultSet, (String)firstQueryString, this.state);
                break;
            }
            default: {
                throw new AssertionError();
            }
        }
    }

    private TiDBConstant generateLimit() {
        return TiDBConstant.createIntConstant(((TiDBProvider.TiDBGlobalState)this.state).getRandomly().getintMintoMax(5, 10));
    }
}

