/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.duckdb.oracle.tlp;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.common.ast.newast.ColumnReferenceNode;
import sqlancer.common.ast.newast.Node;
import sqlancer.common.ast.newast.TableReferenceNode;
import sqlancer.common.gen.ExpressionGenerator;
import sqlancer.common.oracle.TernaryLogicPartitioningOracleBase;
import sqlancer.common.oracle.TestOracle;
import sqlancer.duckdb.DuckDBErrors;
import sqlancer.duckdb.DuckDBProvider;
import sqlancer.duckdb.DuckDBSchema;
import sqlancer.duckdb.ast.DuckDBExpression;
import sqlancer.duckdb.ast.DuckDBJoin;
import sqlancer.duckdb.ast.DuckDBSelect;
import sqlancer.duckdb.gen.DuckDBExpressionGenerator;

public class DuckDBQueryPartitioningBase
extends TernaryLogicPartitioningOracleBase<Node<DuckDBExpression>, DuckDBProvider.DuckDBGlobalState>
implements TestOracle<DuckDBProvider.DuckDBGlobalState> {
    DuckDBSchema s;
    DuckDBSchema.DuckDBTables targetTables;
    DuckDBExpressionGenerator gen;
    DuckDBSelect select;

    public DuckDBQueryPartitioningBase(DuckDBProvider.DuckDBGlobalState state) {
        super(state);
        DuckDBErrors.addExpressionErrors(this.errors);
    }

    @Override
    public void check() throws SQLException {
        this.s = (DuckDBSchema)((DuckDBProvider.DuckDBGlobalState)this.state).getSchema();
        this.targetTables = this.s.getRandomTableNonEmptyTables();
        this.gen = (DuckDBExpressionGenerator)new DuckDBExpressionGenerator((DuckDBProvider.DuckDBGlobalState)this.state).setColumns(this.targetTables.getColumns());
        this.initializeTernaryPredicateVariants();
        this.select = new DuckDBSelect();
        this.select.setFetchColumns(this.generateFetchColumns());
        List<DuckDBSchema.DuckDBTable> tables = this.targetTables.getTables();
        List<TableReferenceNode<DuckDBExpression, DuckDBSchema.DuckDBTable>> tableList = tables.stream().map(t -> new TableReferenceNode<DuckDBExpression, DuckDBSchema.DuckDBTable>(t)).collect(Collectors.toList());
        List<Node<DuckDBExpression>> joins = DuckDBJoin.getJoinOrigin(tableList, (DuckDBProvider.DuckDBGlobalState)this.state);
        this.select.setJoinList(joins.stream().collect(Collectors.toList()));
        this.select.setFromList(tableList.stream().collect(Collectors.toList()));
        this.select.setWhereClause(null);
    }

    List<Node<DuckDBExpression>> generateFetchColumns() {
        List<Node<DuckDBExpression>> columns = new ArrayList();
        if (Randomly.getBoolean()) {
            columns.add(new ColumnReferenceNode(new DuckDBSchema.DuckDBColumn("*", null, false, false)));
        } else {
            columns = Randomly.nonEmptySubset(this.targetTables.getColumns()).stream().map(c -> new ColumnReferenceNode<DuckDBExpression, DuckDBSchema.DuckDBColumn>(c)).collect(Collectors.toList());
        }
        return columns;
    }

    @Override
    protected ExpressionGenerator<Node<DuckDBExpression>> getGen() {
        return this.gen;
    }
}

