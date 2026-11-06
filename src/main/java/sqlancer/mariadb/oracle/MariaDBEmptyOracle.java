/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mariadb.oracle;

import java.sql.SQLException;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.ComparatorHelper;
import sqlancer.Randomly;
import sqlancer.SQLConnection;
import sqlancer.common.oracle.TestOracle;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.mariadb.MariaDBErrors;
import sqlancer.mariadb.MariaDBProvider;
import sqlancer.mariadb.MariaDBSchema;
import sqlancer.mariadb.ast.MariaDBColumnName;
import sqlancer.mariadb.ast.MariaDBConstant;
import sqlancer.mariadb.ast.MariaDBExpression;
import sqlancer.mariadb.ast.MariaDBJoin;
import sqlancer.mariadb.ast.MariaDBSelect;
import sqlancer.mariadb.ast.MariaDBTableReference;
import sqlancer.mariadb.ast.MariaDBVisitor;
import sqlancer.mariadb.gen.MariaDBExpressionGenerator;

public class MariaDBEmptyOracle
implements TestOracle<MariaDBProvider.MariaDBGlobalState> {
    private final MariaDBProvider.MariaDBGlobalState state;
    private MariaDBExpressionGenerator gen;
    private MariaDBSelect select;
    private final ExpectedErrors errors = new ExpectedErrors();

    public MariaDBEmptyOracle(MariaDBProvider.MariaDBGlobalState globalState) {
        this.state = globalState;
        MariaDBErrors.addCommonErrors(this.errors);
    }

    @Override
    public void check() throws SQLException {
        MariaDBSchema.MariaDBTables tables = ((MariaDBSchema)this.state.getSchema()).getRandomTableNonEmptyTables(2);
        List<MariaDBExpression> tableList = tables.getTables().stream().map(t -> new MariaDBTableReference((MariaDBSchema.MariaDBTable)t)).collect(Collectors.toList());
        this.gen = new MariaDBExpressionGenerator(this.state.getRandomly()).setColumns(tables.getColumns()).setCon((SQLConnection)this.state.getConnection()).setState(this.state.getState());
        this.select = new MariaDBSelect();
        List<MariaDBExpression> fetchColumns = ((MariaDBTableReference)tableList.get(0)).getTable().getColumns().stream().map(c -> new MariaDBColumnName((MariaDBSchema.MariaDBColumn)c)).collect(Collectors.toList());
        this.select.setFetchColumns(fetchColumns);
        this.select.setFromList(tableList.stream().limit(1L).collect(Collectors.toList()));
        String tableStr = MariaDBVisitor.asString((MariaDBExpression)tableList.get(1));
        MariaDBConstant limitClause = this.generateLimit();
        MariaDBExpression filter = null;
        int strategy = this.state.getRandomly().getintMintoMax(1, 2);
        switch (strategy) {
            case 1: {
                Object firstQueryString;
                MariaDBJoin.JoinType joinType = Randomly.fromOptions(MariaDBJoin.JoinType.CROSS, MariaDBJoin.JoinType.INNER, MariaDBJoin.JoinType.STRAIGHT, MariaDBJoin.JoinType.LEFT, MariaDBJoin.JoinType.RIGHT, MariaDBJoin.JoinType.SEMI, MariaDBJoin.JoinType.ANTI);
                List<MariaDBJoin> joinList = MariaDBJoin.getJoinOppositeCon(tables.getTables(), this.state, joinType);
                this.select.setJoinList(joinList.stream().limit(1L).map(j -> j).collect(Collectors.toList()));
                if (joinType != MariaDBJoin.JoinType.SEMI && joinType != MariaDBJoin.JoinType.ANTI) {
                    filter = joinList.get(1).getOnClause();
                    if (Randomly.getBoolean()) {
                        this.select.setWhereClause(this.gen.getRandomExpression());
                        this.select.setHavingClause(filter);
                    } else {
                        this.select.setWhereClause(filter);
                        this.select.setHavingClause(this.gen.getRandomExpression());
                    }
                    firstQueryString = MariaDBVisitor.asString(this.select);
                } else {
                    firstQueryString = MariaDBVisitor.asString(this.select);
                    filter = joinList.get(0).getOnClause();
                    String filterStr = MariaDBVisitor.asString(filter);
                    firstQueryString = joinType == MariaDBJoin.JoinType.SEMI ? (String)firstQueryString + " HAVING NOT EXISTS (SELECT 1 FROM " + tableStr + " WHERE " + filterStr + ")" : (String)firstQueryString + " HAVING EXISTS (SELECT 1 FROM " + tableStr + " WHERE " + filterStr + ")";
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
                MariaDBJoin.JoinType joinType = Randomly.fromOptions(MariaDBJoin.JoinType.CROSS, MariaDBJoin.JoinType.INNER, MariaDBJoin.JoinType.STRAIGHT, MariaDBJoin.JoinType.LEFT, MariaDBJoin.JoinType.RIGHT, MariaDBJoin.JoinType.SEMI, MariaDBJoin.JoinType.ANTI);
                List<MariaDBJoin> joinList = MariaDBJoin.getJoinOppositeCon(tables.getTables(), this.state, joinType);
                this.select.setJoinList(joinList.stream().limit(1L).map(j -> j).collect(Collectors.toList()));
                if (joinType != MariaDBJoin.JoinType.SEMI && joinType != MariaDBJoin.JoinType.ANTI) {
                    this.select.setWhereClause(this.gen.getRandomExpression());
                    firstQueryString = MariaDBVisitor.asString(this.select);
                    int selectIndex = ((String)firstQueryString).indexOf("SELECT") + 6;
                    int fromIndex = ((String)firstQueryString).indexOf("FROM");
                    filter = joinList.get(1).getOnClause();
                    String filterStr = MariaDBVisitor.asString(filter);
                    firstQueryString = ((String)firstQueryString).substring(0, selectIndex) + " COUNT(CASE WHEN " + filterStr + " THEN 1 END) " + ((String)firstQueryString).substring(fromIndex);
                } else {
                    filter = joinList.get(0).getOnClause();
                    String filterStr = MariaDBVisitor.asString(filter);
                    firstQueryString = MariaDBVisitor.asString(this.select);
                    int selectIndex = ((String)firstQueryString).indexOf("SELECT") + 6;
                    int fromIndex = ((String)firstQueryString).indexOf("FROM");
                    firstQueryString = joinType == MariaDBJoin.JoinType.SEMI ? ((String)firstQueryString).substring(0, selectIndex) + " COUNT(CASE WHEN NOT EXISTS (SELECT 1 FROM " + tableStr + " WHERE " + filterStr + ") THEN 1 END) " + ((String)firstQueryString).substring(fromIndex) : ((String)firstQueryString).substring(0, selectIndex) + " COUNT(CASE WHEN EXISTS (SELECT 1 FROM " + tableStr + " WHERE " + filterStr + ") THEN 1 END) " + ((String)firstQueryString).substring(fromIndex);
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

    private MariaDBConstant generateLimit() {
        return MariaDBConstant.createIntConstant(this.state.getRandomly().getintMintoMax(5, 10));
    }
}

