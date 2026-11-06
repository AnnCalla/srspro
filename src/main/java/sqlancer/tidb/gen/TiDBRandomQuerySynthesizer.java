/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.gen;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.tidb.TiDBExpressionGenerator;
import sqlancer.tidb.TiDBProvider;
import sqlancer.tidb.TiDBSchema;
import sqlancer.tidb.ast.TiDBExpression;
import sqlancer.tidb.ast.TiDBSelect;
import sqlancer.tidb.ast.TiDBTableReference;
import sqlancer.tidb.visitor.TiDBVisitor;

public final class TiDBRandomQuerySynthesizer {
    private TiDBRandomQuerySynthesizer() {
    }

    public static SQLQueryAdapter generate(TiDBProvider.TiDBGlobalState globalState, int nrColumns) {
        TiDBSelect select = TiDBRandomQuerySynthesizer.generateSelect(globalState, nrColumns);
        return new SQLQueryAdapter(TiDBVisitor.asString(select));
    }

    public static TiDBSelect generateSelect(TiDBProvider.TiDBGlobalState globalState, int nrColumns) {
        TiDBSchema.TiDBTables tables = ((TiDBSchema)globalState.getSchema()).getRandomTableNonEmptyTables();
        TiDBExpressionGenerator gen = (TiDBExpressionGenerator)new TiDBExpressionGenerator(globalState).setColumns(tables.getColumns());
        TiDBSelect select = new TiDBSelect();
        ArrayList columns = new ArrayList();
        columns.addAll(gen.generateExpressions(nrColumns));
        select.setFetchColumns(columns);
        List tableList = tables.getTables().stream().map(t -> new TiDBTableReference((TiDBSchema.TiDBTable)t)).collect(Collectors.toList());
        select.setFromList(tableList);
        if (Randomly.getBoolean()) {
            select.setWhereClause((TiDBExpression)gen.generateExpression());
        }
        if (Randomly.getBooleanWithRatherLowProbability()) {
            select.setOrderByClauses(gen.generateOrderBys());
        }
        if (Randomly.getBoolean()) {
            select.setGroupByExpressions(gen.generateExpressions(Randomly.smallNumber() + 1));
            if (Randomly.getBoolean()) {
                select.setHavingClause((TiDBExpression)gen.generateHavingClause());
            }
        }
        if (Randomly.getBoolean()) {
            select.setLimitClause((TiDBExpression)gen.generateExpression());
        }
        if (Randomly.getBoolean()) {
            select.setOffsetClause((TiDBExpression)gen.generateExpression());
        }
        return select;
    }
}

