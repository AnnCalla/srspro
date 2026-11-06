/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.duckdb.oracle;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.ComparatorHelper;
import sqlancer.Randomly;
import sqlancer.common.ast.newast.ColumnReferenceNode;
import sqlancer.common.ast.newast.Node;
import sqlancer.common.ast.newast.TableReferenceNode;
import sqlancer.common.oracle.TestOracle;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.duckdb.DuckDBErrors;
import sqlancer.duckdb.DuckDBProvider;
import sqlancer.duckdb.DuckDBSchema;
import sqlancer.duckdb.DuckDBToStringVisitor;
import sqlancer.duckdb.ast.DuckDBExpression;
import sqlancer.duckdb.ast.DuckDBJoin;
import sqlancer.duckdb.ast.DuckDBSelect;
import sqlancer.duckdb.ast.DuckDBText;
import sqlancer.duckdb.gen.DuckDBExpressionGenerator;

public class DuckDBEmptyOracle
implements TestOracle<DuckDBProvider.DuckDBGlobalState> {
    private DuckDBExpressionGenerator gen;
    private final DuckDBSchema schema;
    private final DuckDBProvider.DuckDBGlobalState state;
    private final ExpectedErrors errors = new ExpectedErrors();

    public DuckDBEmptyOracle(DuckDBProvider.DuckDBGlobalState globalState) {
        this.state = globalState;
        this.schema = (DuckDBSchema)globalState.getSchema();
        DuckDBErrors.addExpressionErrors(this.errors);
    }

    @Override
    public void check() throws SQLException {
        DuckDBSchema.DuckDBTables tables = this.schema.getRandomTableNonEmptyTables(2);
        List<TableReferenceNode<DuckDBExpression, DuckDBSchema.DuckDBTable>> tableList = tables.getTables().stream().map(t -> new TableReferenceNode<DuckDBExpression, DuckDBSchema.DuckDBTable>(t)).collect(Collectors.toList());
        List fetchColumns1 = tableList.stream().flatMap(t -> ((DuckDBSchema.DuckDBTable)t.getTable()).getColumns().stream()).map(c -> new ColumnReferenceNode<DuckDBExpression, DuckDBSchema.DuckDBColumn>(c)).collect(Collectors.toList());
        ArrayList fetchColumns2 = new ArrayList();
        fetchColumns2.addAll(((DuckDBSchema.DuckDBTable)((TableReferenceNode)tableList.get(0)).getTable()).getColumns().stream().map(c -> new ColumnReferenceNode<DuckDBExpression, DuckDBSchema.DuckDBColumn>(c)).collect(Collectors.toList()));
        List columns = tables.getColumns();
        DuckDBExpressionGenerator gen = (DuckDBExpressionGenerator)new DuckDBExpressionGenerator(this.state).setColumns(columns);
        DuckDBSelect select = new DuckDBSelect();
        select.setFetchColumns(fetchColumns2);
        select.setFromList(tableList.stream().limit(1L).collect(Collectors.toList()));
        String tableStr = DuckDBToStringVisitor.asString((Node)tableList.get(1));
        Node<DuckDBExpression> filter = null;
        int strategy = this.state.getRandomly().getintMintoMax(1, 2);
        switch (strategy) {
            case 1: {
                Object firstQueryString;
                DuckDBJoin.JoinType joinType = Randomly.fromOptions(DuckDBJoin.JoinType.INNER, DuckDBJoin.JoinType.LEFT, DuckDBJoin.JoinType.RIGHT, DuckDBJoin.JoinType.SEMI, DuckDBJoin.JoinType.ANTI);
                List<Node<DuckDBExpression>> joinList = DuckDBJoin.getJoinOppositeCon(tableList, this.state, joinType);
                select.setJoinList(joinList.stream().limit(1L).collect(Collectors.toList()));
                if (joinType != DuckDBJoin.JoinType.SEMI && joinType != DuckDBJoin.JoinType.ANTI) {
                    filter = ((DuckDBJoin)joinList.get(1)).getOnClause();
                    String paddingGuard = DuckDBEmptyOracle.getNonPaddingGuard(joinType, tableList);
                    if (paddingGuard != null) {
                        filter = new DuckDBText("(" + DuckDBToStringVisitor.asString(filter) + ") AND (" + paddingGuard + ")");
                    }
                    select.setWhereClause(filter);
                    if (Randomly.getBoolean()) {
                        select.setGroupByExpressions(fetchColumns1);
                        select.setHavingClause((Node)gen.generateExpression());
                    }
                    if (Randomly.getBoolean()) {
                        select.setOrderByClauses(fetchColumns1);
                    }
                    firstQueryString = DuckDBToStringVisitor.asString(select);
                } else {
                    firstQueryString = DuckDBToStringVisitor.asString(select);
                    filter = ((DuckDBJoin)joinList.get(0)).getOnClause();
                    String filterStr = DuckDBToStringVisitor.asString(filter);
                    if (joinType == DuckDBJoin.JoinType.SEMI) {
                        firstQueryString = (String)firstQueryString + " WHERE NOT EXISTS (SELECT 1 FROM " + tableStr + " WHERE " + filterStr + ")";
                    } else if (joinType == DuckDBJoin.JoinType.ANTI) {
                        firstQueryString = (String)firstQueryString + " WHERE EXISTS (SELECT 1 FROM " + tableStr + " WHERE " + filterStr + ")";
                    }
                }
                List<List<String>> firstResultSet = ComparatorHelper.getResultSetAllColumnAsString((String)firstQueryString, this.errors, this.state);
                ComparatorHelper.assumeResultSetIsEmpty(firstResultSet, (String)firstQueryString, this.state);
                break;
            }
            case 2: {
                Object firstQueryString;
                DuckDBJoin.JoinType joinType = Randomly.fromOptions(DuckDBJoin.JoinType.INNER, DuckDBJoin.JoinType.LEFT, DuckDBJoin.JoinType.RIGHT, DuckDBJoin.JoinType.SEMI, DuckDBJoin.JoinType.ANTI);
                List<Node<DuckDBExpression>> joinList = DuckDBJoin.getJoinOppositeCon(tableList, this.state, joinType);
                select.setJoinList(joinList.stream().limit(1L).collect(Collectors.toList()));
                if (joinType != DuckDBJoin.JoinType.SEMI && joinType != DuckDBJoin.JoinType.ANTI) {
                    select.setWhereClause((Node)gen.generateExpression());
                    firstQueryString = DuckDBToStringVisitor.asString(select);
                    int selectIndex = ((String)firstQueryString).indexOf("SELECT") + 6;
                    int fromIndex = ((String)firstQueryString).indexOf("FROM");
                    filter = ((DuckDBJoin)joinList.get(1)).getOnClause();
                    Object filterStr = DuckDBToStringVisitor.asString(filter);
                    String paddingGuard = DuckDBEmptyOracle.getNonPaddingGuard(joinType, tableList);
                    if (paddingGuard != null) {
                        filterStr = "(" + (String)filterStr + ") AND (" + paddingGuard + ")";
                    }
                    firstQueryString = Randomly.getBoolean() ? ((String)firstQueryString).substring(0, selectIndex) + " COUNT(CASE WHEN " + (String)filterStr + " THEN 1 END) " + ((String)firstQueryString).substring(fromIndex) : ((String)firstQueryString).substring(0, selectIndex) + " COUNT(*) FILTER (WHERE " + (String)filterStr + ") " + ((String)firstQueryString).substring(fromIndex);
                } else {
                    filter = ((DuckDBJoin)joinList.get(0)).getOnClause();
                    String filterStr = DuckDBToStringVisitor.asString(filter);
                    firstQueryString = DuckDBToStringVisitor.asString(select);
                    int selectIndex = ((String)firstQueryString).indexOf("SELECT") + 6;
                    int fromIndex = ((String)firstQueryString).indexOf("FROM");
                    firstQueryString = joinType == DuckDBJoin.JoinType.SEMI ? (Randomly.getBoolean() ? ((String)firstQueryString).substring(0, selectIndex) + " COUNT(CASE WHEN NOT EXISTS (SELECT 1 FROM " + tableStr + " WHERE " + filterStr + ") THEN 1 END) " + ((String)firstQueryString).substring(fromIndex) : ((String)firstQueryString).substring(0, selectIndex) + " COUNT(*) FILTER (WHERE NOT EXISTS (SELECT 1 FROM " + tableStr + " WHERE " + filterStr + ")) " + ((String)firstQueryString).substring(fromIndex)) : (Randomly.getBoolean() ? ((String)firstQueryString).substring(0, selectIndex) + " COUNT(CASE WHEN EXISTS (SELECT 1 FROM " + tableStr + " WHERE " + filterStr + ") THEN 1 END) " + ((String)firstQueryString).substring(fromIndex) : ((String)firstQueryString).substring(0, selectIndex) + " COUNT(*) FILTER (WHERE EXISTS (SELECT 1 FROM " + tableStr + " WHERE " + filterStr + ")) " + ((String)firstQueryString).substring(fromIndex));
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

    private static String getNonPaddingGuard(DuckDBJoin.JoinType joinType, List<TableReferenceNode<DuckDBExpression, DuckDBSchema.DuckDBTable>> tableList) {
        if (joinType == DuckDBJoin.JoinType.LEFT) {
            return tableList.get(1).getTable().getName() + ".rowid IS NOT NULL";
        }
        if (joinType == DuckDBJoin.JoinType.RIGHT) {
            return tableList.get(0).getTable().getName() + ".rowid IS NOT NULL";
        }
        return null;
    }
}

