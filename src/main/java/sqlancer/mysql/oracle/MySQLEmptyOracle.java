/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.oracle;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.ComparatorHelper;
import sqlancer.Randomly;
import sqlancer.common.oracle.TestOracle;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.mysql.MySQLErrors;
import sqlancer.mysql.MySQLGlobalState;
import sqlancer.mysql.MySQLSchema;
import sqlancer.mysql.MySQLVisitor;
import sqlancer.mysql.ast.MySQLColumnReference;
import sqlancer.mysql.ast.MySQLConstant;
import sqlancer.mysql.ast.MySQLExpression;
import sqlancer.mysql.ast.MySQLJoin;
import sqlancer.mysql.ast.MySQLSelect;
import sqlancer.mysql.ast.MySQLTableReference;
import sqlancer.mysql.gen.MySQLExpressionGenerator;

public class MySQLEmptyOracle
implements TestOracle<MySQLGlobalState> {
    private MySQLExpressionGenerator genBasedTwoTables;
    private MySQLExpressionGenerator genBasedLeftTable;
    private final MySQLGlobalState state;
    private MySQLSelect select;
    private final ExpectedErrors errors = new ExpectedErrors();

    public MySQLEmptyOracle(MySQLGlobalState globalState) {
        this.state = globalState;
        MySQLErrors.addExpressionErrors(this.errors);
    }

    @Override
    public void check() throws SQLException {
        MySQLSchema.MySQLTables tables = ((MySQLSchema)this.state.getSchema()).getRandomTableNonEmptyTables(2);
        List<MySQLExpression> tableList = tables.getTables().stream().map(t -> new MySQLTableReference((MySQLSchema.MySQLTable)t)).collect(Collectors.toList());
        this.genBasedTwoTables = (MySQLExpressionGenerator)new MySQLExpressionGenerator(this.state).setColumns(tables.getColumns());
        this.genBasedLeftTable = (MySQLExpressionGenerator)new MySQLExpressionGenerator(this.state).setColumns(((MySQLTableReference)tableList.get(0)).getTable().getColumns());
        this.select = new MySQLSelect();
        List<MySQLExpression> leftTableColumns = new ArrayList();
        List<MySQLExpression> twoTableColumns = new ArrayList();
        leftTableColumns = ((MySQLTableReference)tableList.get(0)).getTable().getColumns().stream().map(c -> new MySQLColumnReference((MySQLSchema.MySQLColumn)c, null)).collect(Collectors.toList());
        twoTableColumns = tables.getColumns().stream().map(c -> new MySQLColumnReference((MySQLSchema.MySQLColumn)c, null)).collect(Collectors.toList());
        this.select.setFetchColumns(twoTableColumns);
        this.select.setFromList(tableList.stream().limit(1L).collect(Collectors.toList()));
        String tableStr = MySQLVisitor.asString((MySQLExpression)tableList.get(1));
        MySQLConstant limitClause = this.generateLimit();
        MySQLJoin.JoinType joinType = Randomly.fromOptions(MySQLJoin.JoinType.CROSS, MySQLJoin.JoinType.INNER, MySQLJoin.JoinType.STRAIGHT, MySQLJoin.JoinType.LEFT, MySQLJoin.JoinType.RIGHT, MySQLJoin.JoinType.SEMI, MySQLJoin.JoinType.ANTI);
        MySQLExpression filter = null;
        int strategy = this.state.getRandomly().getintMintoMax(1, 6);
        switch (strategy) {
            case 1: {
                this.select.setSelectType(MySQLSelect.SelectType.DISTINCT);
                List<MySQLJoin> conditionList = MySQLJoin.getImpossibleConditions(tables.getTables(), this.state);
                filter = conditionList.get(0).getCondition();
                joinType = Randomly.fromOptions(MySQLJoin.JoinType.CROSS, MySQLJoin.JoinType.INNER, MySQLJoin.JoinType.STRAIGHT, MySQLJoin.JoinType.LEFT, MySQLJoin.JoinType.RIGHT);
                List<MySQLJoin> joinList = MySQLJoin.getJoin(tables.getTables(), this.state, joinType);
                this.select.setJoinList(joinList.stream().limit(1L).map(j -> j).collect(Collectors.toList()));
                if (Randomly.getBoolean() && Randomly.getBoolean()) {
                    this.select.setWhereClause(filter);
                    this.select.setGroupByExpressions(twoTableColumns);
                    if (Randomly.getBoolean()) {
                        this.select.setHavingClause((MySQLExpression)this.genBasedTwoTables.generateExpression());
                    }
                } else {
                    if (Randomly.getBoolean() && Randomly.getBoolean()) {
                        this.select.setWhereClause((MySQLExpression)this.genBasedTwoTables.generateExpression());
                    }
                    this.select.setGroupByExpressions(twoTableColumns);
                    this.select.setHavingClause(filter);
                }
                String firstQueryString = MySQLVisitor.asString(this.select);
                List<List<String>> firstResultSet = ComparatorHelper.getResultSetAllColumnAsString(firstQueryString, this.errors, this.state);
                ComparatorHelper.assumeResultSetIsEmpty(firstResultSet, firstQueryString, this.state);
                break;
            }
            case 2: {
                List<MySQLJoin> conditionList = MySQLJoin.getImpossibleConditions(tables.getTables(), this.state);
                filter = conditionList.get(0).getCondition();
                String filterStr = MySQLVisitor.asString(filter);
                List<MySQLJoin> joinList = MySQLJoin.getJoin(tables.getTables(), this.state, joinType);
                this.select.setJoinList(joinList.stream().limit(1L).map(j -> j).collect(Collectors.toList()));
                Object firstQueryString = MySQLVisitor.asString(this.select);
                int selectIndex = ((String)firstQueryString).indexOf("SELECT") + 6;
                int fromIndex = ((String)firstQueryString).indexOf("FROM");
                if (joinType == MySQLJoin.JoinType.SEMI || joinType == MySQLJoin.JoinType.ANTI) {
                    firstQueryString = ((String)firstQueryString).substring(0, selectIndex) + " COUNT(CASE WHEN EXISTS (SELECT 1 FROM " + tableStr + " WHERE " + filterStr + ") THEN 1 END) " + ((String)firstQueryString).substring(fromIndex);
                } else {
                    if (Randomly.getBoolean()) {
                        this.select.setOrderByClauses(twoTableColumns);
                    }
                    firstQueryString = ((String)firstQueryString).substring(0, selectIndex) + " COUNT(CASE WHEN " + filterStr + " THEN 1 END) " + ((String)firstQueryString).substring(fromIndex);
                }
                List<List<String>> firstResultSet = ComparatorHelper.getResultSetAllColumnAsString((String)firstQueryString, this.errors, this.state);
                ComparatorHelper.assumeResultIsZero(firstResultSet, (String)firstQueryString, this.state);
                break;
            }
            case 3: {
                Object firstQueryString;
                joinType = Randomly.fromOptions(MySQLJoin.JoinType.CROSS, MySQLJoin.JoinType.INNER, MySQLJoin.JoinType.STRAIGHT, MySQLJoin.JoinType.LEFT, MySQLJoin.JoinType.RIGHT);
                List<MySQLJoin> conditionList = MySQLJoin.getOppositeConditions(tables.getTables(), this.state, joinType);
                filter = conditionList.get(0).getCondition();
                List<MySQLJoin> joinList = MySQLJoin.getJoin(tables.getTables(), this.state, joinType);
                joinList.get(0).setOnClause(filter);
                this.select.setJoinList(joinList.stream().limit(1L).map(j -> j).collect(Collectors.toList()));
                if (joinType == MySQLJoin.JoinType.SEMI || joinType == MySQLJoin.JoinType.ANTI) {
                    firstQueryString = MySQLVisitor.asString(this.select);
                    String filterStr = MySQLVisitor.asString(filter);
                    firstQueryString = joinType == MySQLJoin.JoinType.SEMI ? (String)firstQueryString + " HAVING NOT EXISTS (SELECT 1 FROM " + tableStr + " WHERE " + filterStr + ")" : (String)firstQueryString + " HAVING EXISTS (SELECT 1 FROM " + tableStr + " WHERE " + filterStr + ")";
                } else {
                    filter = conditionList.get(1).getCondition();
                    if (Randomly.getBoolean()) {
                        if (Randomly.getBoolean() && Randomly.getBoolean()) {
                            this.select.setWhereClause((MySQLExpression)this.genBasedTwoTables.generateExpression());
                        }
                        this.select.setHavingClause(filter);
                    } else {
                        this.select.setWhereClause(filter);
                        this.select.setGroupByExpressions(twoTableColumns);
                        if (Randomly.getBoolean() && Randomly.getBoolean()) {
                            this.select.setHavingClause((MySQLExpression)this.genBasedTwoTables.generateExpression());
                        }
                    }
                    firstQueryString = MySQLVisitor.asString(this.select);
                }
                int selectIndex = ((String)firstQueryString).indexOf("SELECT") + 6;
                int fromIndex = ((String)firstQueryString).indexOf("FROM");
                firstQueryString = ((String)firstQueryString).substring(0, selectIndex) + " * " + ((String)firstQueryString).substring(fromIndex);
                List<List<String>> firstResultSet = ComparatorHelper.getResultSetAllColumnAsString((String)firstQueryString, this.errors, this.state);
                ComparatorHelper.assumeResultSetIsEmpty(firstResultSet, (String)firstQueryString, this.state);
                break;
            }
            case 4: {
                Object firstQueryString;
                List<MySQLJoin> conditionList = MySQLJoin.getOppositeConditions(tables.getTables(), this.state, joinType);
                filter = conditionList.get(0).getCondition();
                List<MySQLJoin> joinList = MySQLJoin.getJoin(tables.getTables(), this.state, joinType);
                joinList.get(0).setOnClause(filter);
                this.select.setJoinList(joinList.stream().limit(1L).map(j -> j).collect(Collectors.toList()));
                if (joinType == MySQLJoin.JoinType.SEMI || joinType == MySQLJoin.JoinType.ANTI) {
                    String filterStr = MySQLVisitor.asString(filter);
                    firstQueryString = MySQLVisitor.asString(this.select);
                    int selectIndex = ((String)firstQueryString).indexOf("SELECT") + 6;
                    int fromIndex = ((String)firstQueryString).indexOf("FROM");
                    firstQueryString = joinType == MySQLJoin.JoinType.SEMI ? ((String)firstQueryString).substring(0, selectIndex) + " COUNT(CASE WHEN NOT EXISTS (SELECT 1 FROM " + tableStr + " WHERE " + filterStr + ") THEN 1 END) " + ((String)firstQueryString).substring(fromIndex) : ((String)firstQueryString).substring(0, selectIndex) + " COUNT(CASE WHEN EXISTS (SELECT 1 FROM " + tableStr + " WHERE " + filterStr + ") THEN 1 END) " + ((String)firstQueryString).substring(fromIndex);
                } else {
                    if (Randomly.getBoolean() && Randomly.getBoolean()) {
                        this.select.setWhereClause((MySQLExpression)this.genBasedTwoTables.generateExpression());
                    }
                    firstQueryString = MySQLVisitor.asString(this.select);
                    int selectIndex = ((String)firstQueryString).indexOf("SELECT") + 6;
                    int fromIndex = ((String)firstQueryString).indexOf("FROM");
                    filter = conditionList.get(1).getCondition();
                    String filterStr = MySQLVisitor.asString(filter);
                    firstQueryString = ((String)firstQueryString).substring(0, selectIndex) + " COUNT(CASE WHEN " + filterStr + " THEN 1 END) " + ((String)firstQueryString).substring(fromIndex);
                }
                List<List<String>> firstResultSet = ComparatorHelper.getResultSetAllColumnAsString((String)firstQueryString, this.errors, this.state);
                ComparatorHelper.assumeResultIsZero(firstResultSet, (String)firstQueryString, this.state);
                break;
            }
            case 5: {
                if (Randomly.getBoolean()) {
                    this.select.setOrderByClauses(twoTableColumns);
                }
                joinType = Randomly.fromOptions(MySQLJoin.JoinType.CROSS, MySQLJoin.JoinType.INNER, MySQLJoin.JoinType.STRAIGHT, MySQLJoin.JoinType.LEFT, MySQLJoin.JoinType.RIGHT);
                List<MySQLJoin> joinList = MySQLJoin.getJoin(tables.getTables(), this.state, joinType);
                this.select.setJoinList(joinList.stream().limit(1L).map(j -> j).collect(Collectors.toList()));
                List<MySQLJoin> conditionList = MySQLJoin.getOppositeConditions(tables.getTables(), this.state, joinType);
                filter = conditionList.get(0).getCondition();
                this.select.setWhereClause(filter);
                filter = conditionList.get(1).getCondition();
                String filterStr = MySQLVisitor.asString(filter);
                if (Randomly.getBoolean()) {
                    this.select.setGroupByExpressions(twoTableColumns);
                    this.select.setHavingClause(filter);
                    String firstQueryString = MySQLVisitor.asString(this.select);
                    List<List<String>> firstResultSet = ComparatorHelper.getResultSetAllColumnAsString(firstQueryString, this.errors, this.state);
                    ComparatorHelper.assumeResultSetIsEmpty(firstResultSet, firstQueryString, this.state);
                    break;
                }
                Object firstQueryString = MySQLVisitor.asString(this.select);
                int selectIndex = ((String)firstQueryString).indexOf("SELECT") + 6;
                int fromIndex = ((String)firstQueryString).indexOf("FROM");
                firstQueryString = ((String)firstQueryString).substring(0, selectIndex) + " COUNT(CASE WHEN " + filterStr + " THEN 1 END) " + ((String)firstQueryString).substring(fromIndex);
                List<List<String>> firstResultSet = ComparatorHelper.getResultSetAllColumnAsString((String)firstQueryString, this.errors, this.state);
                ComparatorHelper.assumeResultIsZero(firstResultSet, (String)firstQueryString, this.state);
                break;
            }
            case 6: {
                List<MySQLJoin> conditionList = MySQLJoin.getOppositeConditions(tables.getTables(), this.state, joinType);
                filter = conditionList.get(0).getCondition();
                List<MySQLJoin> joinList = MySQLJoin.getJoin(tables.getTables(), this.state, joinType);
                joinList.get(0).setOnClause(filter);
                this.select.setJoinList(joinList.stream().limit(1L).map(j -> j).collect(Collectors.toList()));
                if (joinType == MySQLJoin.JoinType.SEMI || joinType == MySQLJoin.JoinType.ANTI) {
                    this.select.setFetchColumns(leftTableColumns);
                    this.select.setWhereClause(null);
                    this.select.setGroupByExpressions(leftTableColumns);
                    if (Randomly.getBoolean() && Randomly.getBoolean()) {
                        this.select.setHavingClause((MySQLExpression)this.genBasedLeftTable.generateExpression());
                    }
                } else {
                    if (Randomly.getBoolean() && Randomly.getBoolean()) {
                        this.select.setWhereClause((MySQLExpression)this.genBasedTwoTables.generateExpression());
                    }
                    this.select.setGroupByExpressions(twoTableColumns);
                    this.select.setHavingClause((MySQLExpression)this.genBasedTwoTables.generateExpression());
                }
                Object firstQueryString = MySQLVisitor.asString(this.select);
                filter = conditionList.get(1).getCondition();
                int choice = 0;
                if (joinType == MySQLJoin.JoinType.SEMI) {
                    joinList.get(0).setType(MySQLJoin.JoinType.ANTI);
                    choice = 1;
                }
                if (joinType == MySQLJoin.JoinType.ANTI) {
                    joinList.get(0).setType(MySQLJoin.JoinType.SEMI);
                    choice = 1;
                }
                if (joinType == MySQLJoin.JoinType.LEFT || joinType == MySQLJoin.JoinType.RIGHT) {
                    choice = this.state.getRandomly().getintMintoMax(3, 4);
                }
                if (joinType == MySQLJoin.JoinType.INNER || joinType == MySQLJoin.JoinType.STRAIGHT || joinType == MySQLJoin.JoinType.CROSS) {
                    choice = this.state.getRandomly().getintMintoMax(2, 4);
                }
                String secondQueryString = "";
                switch (choice) {
                    case 1: {
                        this.select.setJoinList(joinList.stream().limit(1L).map(j -> j).collect(Collectors.toList()));
                        this.select.setGroupByExpressions(leftTableColumns);
                        if (Randomly.getBoolean() && Randomly.getBoolean()) {
                            this.select.setHavingClause((MySQLExpression)this.genBasedLeftTable.generateExpression());
                        }
                        secondQueryString = MySQLVisitor.asString(this.select);
                        break;
                    }
                    case 2: {
                        joinList.get(0).setOnClause(filter);
                        this.select.setJoinList(joinList.stream().limit(1L).map(j -> j).collect(Collectors.toList()));
                        if (Randomly.getBoolean() && Randomly.getBoolean()) {
                            this.select.setWhereClause((MySQLExpression)this.genBasedTwoTables.generateExpression());
                        }
                        this.select.setGroupByExpressions(twoTableColumns);
                        if (Randomly.getBoolean() && Randomly.getBoolean()) {
                            this.select.setHavingClause((MySQLExpression)this.genBasedTwoTables.generateExpression());
                        }
                        secondQueryString = MySQLVisitor.asString(this.select);
                        break;
                    }
                    case 3: {
                        this.select.setWhereClause(filter);
                        this.select.setGroupByExpressions(twoTableColumns);
                        if (Randomly.getBoolean() && Randomly.getBoolean()) {
                            this.select.setHavingClause((MySQLExpression)this.genBasedTwoTables.generateExpression());
                        }
                        secondQueryString = MySQLVisitor.asString(this.select);
                        break;
                    }
                    case 4: {
                        if (Randomly.getBoolean() && Randomly.getBoolean()) {
                            this.select.setWhereClause((MySQLExpression)this.genBasedTwoTables.generateExpression());
                        }
                        this.select.setGroupByExpressions(twoTableColumns);
                        this.select.setHavingClause(filter);
                        secondQueryString = MySQLVisitor.asString(this.select);
                    }
                }
                firstQueryString = (String)firstQueryString + " INTERSECT " + secondQueryString;
                List<List<String>> firstResultSet = ComparatorHelper.getResultSetAllColumnAsString((String)firstQueryString, this.errors, this.state);
                ComparatorHelper.assumeResultSetIsEmpty(firstResultSet, (String)firstQueryString, this.state);
                break;
            }
            default: {
                throw new AssertionError();
            }
        }
    }

    private MySQLConstant generateLimit() {
        return MySQLConstant.createIntConstant(this.state.getRandomly().getintMintoMax(5, 10));
    }
}

