/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.duckdb.oracle;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.SQLConnection;
import sqlancer.common.ast.newast.ColumnReferenceNode;
import sqlancer.common.ast.newast.NewPostfixTextNode;
import sqlancer.common.ast.newast.Node;
import sqlancer.common.ast.newast.TableReferenceNode;
import sqlancer.common.gen.UntypedExpressionGenerator;
import sqlancer.common.oracle.NoRECBase;
import sqlancer.common.oracle.TestOracle;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.common.query.SQLancerResultSet;
import sqlancer.duckdb.DuckDBErrors;
import sqlancer.duckdb.DuckDBProvider;
import sqlancer.duckdb.DuckDBSchema;
import sqlancer.duckdb.DuckDBToStringVisitor;
import sqlancer.duckdb.ast.DuckDBExpression;
import sqlancer.duckdb.ast.DuckDBJoin;
import sqlancer.duckdb.ast.DuckDBSelect;
import sqlancer.duckdb.gen.DuckDBExpressionGenerator;

public class DuckDBNoRECOracle
extends NoRECBase<DuckDBProvider.DuckDBGlobalState>
implements TestOracle<DuckDBProvider.DuckDBGlobalState> {
    private final DuckDBSchema s;

    public DuckDBNoRECOracle(DuckDBProvider.DuckDBGlobalState globalState) {
        super(globalState);
        this.s = (DuckDBSchema)globalState.getSchema();
        DuckDBErrors.addExpressionErrors(this.errors);
    }

    @Override
    public void check() throws SQLException {
        DuckDBSchema.DuckDBTables randomTables = this.s.getRandomTableNonEmptyTables();
        List<DuckDBSchema.DuckDBColumn> columns = randomTables.getColumns();
        DuckDBExpressionGenerator gen = (DuckDBExpressionGenerator)new DuckDBExpressionGenerator((DuckDBProvider.DuckDBGlobalState)this.state).setColumns(columns);
        Node randomWhereCondition = (Node)gen.generateExpression();
        List<DuckDBSchema.DuckDBTable> tables = randomTables.getTables();
        List<TableReferenceNode<DuckDBExpression, DuckDBSchema.DuckDBTable>> tableList = tables.stream().map(t -> new TableReferenceNode<DuckDBExpression, DuckDBSchema.DuckDBTable>(t)).collect(Collectors.toList());
        List<Node<DuckDBExpression>> joins = DuckDBJoin.getJoinOrigin(tableList, (DuckDBProvider.DuckDBGlobalState)this.state);
        int secondCount = this.getSecondQuery(tableList.stream().collect(Collectors.toList()), randomWhereCondition, joins);
        int firstCount = this.getFirstQueryCount(this.con, tableList.stream().collect(Collectors.toList()), columns, randomWhereCondition, joins);
        if (firstCount == -1 || secondCount == -1) {
            throw new IgnoreMeException();
        }
        if (firstCount != secondCount) {
            throw new AssertionError((Object)(this.optimizedQueryString + "; -- " + firstCount + "\n" + this.unoptimizedQueryString + " -- " + secondCount));
        }
    }

    private int getSecondQuery(List<Node<DuckDBExpression>> tableList, Node<DuckDBExpression> randomWhereCondition, List<Node<DuckDBExpression>> joins) throws SQLException {
        SQLancerResultSet rs;
        DuckDBSelect select = new DuckDBSelect();
        NewPostfixTextNode<DuckDBExpression> asText = new NewPostfixTextNode<DuckDBExpression>(new DuckDBExpressionGenerator.DuckDBCastOperation(new NewPostfixTextNode<DuckDBExpression>(randomWhereCondition, " IS NOT NULL AND " + DuckDBToStringVisitor.asString(randomWhereCondition)), new DuckDBSchema.DuckDBCompositeDataType(DuckDBSchema.DuckDBDataType.INT, 8)), "as count");
        select.setFetchColumns(Arrays.asList(asText));
        select.setFromList(tableList);
        select.setJoinList(joins);
        int secondCount = 0;
        this.unoptimizedQueryString = "SELECT SUM(count) FROM (" + DuckDBToStringVisitor.asString(select) + ") as res";
        this.errors.add("canceling statement due to statement timeout");
        SQLQueryAdapter q = new SQLQueryAdapter(this.unoptimizedQueryString, this.errors);
        try {
            rs = q.executeAndGetLogged((DuckDBProvider.DuckDBGlobalState)this.state);
        }
        catch (Exception e) {
            throw new AssertionError(this.unoptimizedQueryString, e);
        }
        if (rs == null) {
            return -1;
        }
        if (rs.next()) {
            secondCount = (int)((long)secondCount + rs.getLong(1));
        }
        rs.close();
        return secondCount;
    }

    private int getFirstQueryCount(SQLConnection con, List<Node<DuckDBExpression>> tableList, List<DuckDBSchema.DuckDBColumn> columns, Node<DuckDBExpression> randomWhereCondition, List<Node<DuckDBExpression>> joins) throws SQLException {
        DuckDBSelect select = new DuckDBSelect();
        List allColumns = columns.stream().map(c -> new ColumnReferenceNode<DuckDBExpression, DuckDBSchema.DuckDBColumn>(c)).collect(Collectors.toList());
        select.setFetchColumns(allColumns);
        select.setFromList(tableList);
        select.setWhereClause(randomWhereCondition);
        if (Randomly.getBooleanWithSmallProbability()) {
            select.setOrderByClauses(((UntypedExpressionGenerator)new DuckDBExpressionGenerator((DuckDBProvider.DuckDBGlobalState)this.state).setColumns(columns)).generateOrderBys());
        }
        select.setJoinList(joins);
        int firstCount = 0;
        try (Statement stat = con.createStatement();){
            this.optimizedQueryString = DuckDBToStringVisitor.asString(select);
            if (this.options.logEachSelect()) {
                this.logger.writeCurrent(this.optimizedQueryString);
            }
            try (ResultSet rs = stat.executeQuery(this.optimizedQueryString);){
                while (rs.next()) {
                    ++firstCount;
                }
            }
        }
        catch (SQLException e) {
            throw new IgnoreMeException();
        }
        return firstCount;
    }
}

