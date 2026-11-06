/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.duckdb.gen;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.common.ast.newast.Node;
import sqlancer.common.ast.newast.TableReferenceNode;
import sqlancer.duckdb.DuckDBProvider;
import sqlancer.duckdb.DuckDBSchema;
import sqlancer.duckdb.ast.DuckDBConstant;
import sqlancer.duckdb.ast.DuckDBExpression;
import sqlancer.duckdb.ast.DuckDBJoin;
import sqlancer.duckdb.ast.DuckDBSelect;
import sqlancer.duckdb.gen.DuckDBExpressionGenerator;

public final class DuckDBRandomQuerySynthesizer {
    private DuckDBRandomQuerySynthesizer() {
    }

    public static DuckDBSelect generateSelect(DuckDBProvider.DuckDBGlobalState globalState, int nrColumns) {
        DuckDBSchema.DuckDBTables targetTables = ((DuckDBSchema)globalState.getSchema()).getRandomTableNonEmptyTables();
        DuckDBExpressionGenerator gen = (DuckDBExpressionGenerator)new DuckDBExpressionGenerator(globalState).setColumns(targetTables.getColumns());
        DuckDBSelect select = new DuckDBSelect();
        List<Node<DuckDBExpression>> columns = new ArrayList<>();
        for (int i = 0; i < nrColumns; ++i) {
            Node<DuckDBExpression> expression = gen.generateExpression();
            columns.add(expression);
        }
        select.setFetchColumns(columns);
        List<DuckDBSchema.DuckDBTable> tables = targetTables.getTables();
        List<TableReferenceNode<DuckDBExpression, DuckDBSchema.DuckDBTable>> tableList = tables.stream().map(t -> new TableReferenceNode<DuckDBExpression, DuckDBSchema.DuckDBTable>(t)).collect(Collectors.toList());
        List<Node<DuckDBExpression>> joins = DuckDBJoin.getJoinOrigin(tableList, globalState);
        select.setJoinList(joins.stream().collect(Collectors.toList()));
        select.setFromList(tableList.stream().collect(Collectors.toList()));
        if (Randomly.getBoolean()) {
            select.setWhereClause((Node)gen.generateExpression());
        }
        if (Randomly.getBoolean()) {
            select.setOrderByClauses(gen.generateOrderBys());
        }
        if (Randomly.getBoolean()) {
            select.setGroupByExpressions(gen.generateExpressions(Randomly.smallNumber() + 1));
        }
        if (Randomly.getBoolean()) {
            select.setLimitClause(DuckDBConstant.createIntConstant(Randomly.getNotCachedInteger(0, Integer.MAX_VALUE)));
        }
        if (Randomly.getBoolean()) {
            select.setOffsetClause(DuckDBConstant.createIntConstant(Randomly.getNotCachedInteger(0, Integer.MAX_VALUE)));
        }
        if (Randomly.getBoolean()) {
            select.setHavingClause((Node)gen.generateHavingClause());
        }
        return select;
    }
}

