/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.gen;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.cockroachdb.CockroachDBCommon;
import sqlancer.cockroachdb.CockroachDBProvider;
import sqlancer.cockroachdb.CockroachDBSchema;
import sqlancer.cockroachdb.CockroachDBVisitor;
import sqlancer.cockroachdb.ast.CockroachDBExpression;
import sqlancer.cockroachdb.ast.CockroachDBSelect;
import sqlancer.cockroachdb.ast.CockroachDBTableReference;
import sqlancer.cockroachdb.gen.CockroachDBExpressionGenerator;
import sqlancer.cockroachdb.oracle.CockroachDBNoRECOracle;
import sqlancer.common.query.SQLQueryAdapter;

public final class CockroachDBRandomQuerySynthesizer {
    private CockroachDBRandomQuerySynthesizer() {
    }

    public static SQLQueryAdapter generate(CockroachDBProvider.CockroachDBGlobalState globalState, int nrColumns) {
        CockroachDBSelect select = CockroachDBRandomQuerySynthesizer.generateSelect(globalState, nrColumns);
        return new SQLQueryAdapter(CockroachDBVisitor.asString(select));
    }

    public static CockroachDBSelect generateSelect(CockroachDBProvider.CockroachDBGlobalState globalState, int nrColumns) {
        CockroachDBSchema.CockroachDBTables tables = ((CockroachDBSchema)globalState.getSchema()).getRandomTableNonEmptyTables();
        CockroachDBExpressionGenerator gen = (CockroachDBExpressionGenerator)new CockroachDBExpressionGenerator(globalState).setColumns(tables.getColumns());
        CockroachDBSelect select = new CockroachDBSelect();
        select.setDistinct(Randomly.getBoolean());
        boolean allowAggregates = Randomly.getBooleanWithSmallProbability();
        ArrayList<CockroachDBExpression> columns = new ArrayList<CockroachDBExpression>();
        ArrayList<CockroachDBExpression> columnsWithoutAggregates = new ArrayList<CockroachDBExpression>();
        for (int i = 0; i < nrColumns; ++i) {
            if (allowAggregates && Randomly.getBoolean()) {
                CockroachDBExpression expression = gen.generateExpression(CockroachDBSchema.CockroachDBDataType.getRandom().get());
                columns.add(expression);
                columnsWithoutAggregates.add(expression);
                continue;
            }
            columns.add(gen.generateAggregate());
        }
        select.setFetchColumns(columns);
        List<CockroachDBTableReference> tableList = tables.getTables().stream().map(t -> new CockroachDBTableReference((CockroachDBSchema.CockroachDBTable)t)).collect(Collectors.toList());
        List<CockroachDBExpression> updatedTableList = CockroachDBCommon.getTableReferences(tableList);
        if (Randomly.getBoolean()) {
            select.setJoinList(CockroachDBNoRECOracle.getJoins(updatedTableList, globalState));
        }
        select.setFromList(updatedTableList);
        if (Randomly.getBoolean()) {
            select.setWhereClause(gen.generateExpression(CockroachDBSchema.CockroachDBDataType.BOOL.get()));
        }
        if (Randomly.getBoolean()) {
            select.setOrderByClauses(gen.getOrderingTerms());
        }
        if (Randomly.getBoolean()) {
            select.setGroupByExpressions(gen.generateExpressions(Randomly.smallNumber() + 1));
        }
        if (Randomly.getBoolean()) {
            select.setLimitClause(gen.generateConstant(CockroachDBSchema.CockroachDBDataType.INT.get()));
        }
        if (Randomly.getBoolean()) {
            select.setOffsetClause(gen.generateConstant(CockroachDBSchema.CockroachDBDataType.INT.get()));
        }
        if (Randomly.getBoolean()) {
            select.setHavingClause(gen.generateHavingClause());
        }
        return select;
    }
}

