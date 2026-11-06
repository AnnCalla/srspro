/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.oracle;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.common.gen.ExpressionGenerator;
import sqlancer.common.oracle.TernaryLogicPartitioningOracleBase;
import sqlancer.common.oracle.TestOracle;
import sqlancer.tidb.TiDBErrors;
import sqlancer.tidb.TiDBExpressionGenerator;
import sqlancer.tidb.TiDBProvider;
import sqlancer.tidb.TiDBSchema;
import sqlancer.tidb.ast.TiDBColumnReference;
import sqlancer.tidb.ast.TiDBExpression;
import sqlancer.tidb.ast.TiDBJoin;
import sqlancer.tidb.ast.TiDBSelect;
import sqlancer.tidb.ast.TiDBTableReference;
import sqlancer.tidb.gen.TiDBHintGenerator;

public abstract class TiDBTLPBase
extends TernaryLogicPartitioningOracleBase<TiDBExpression, TiDBProvider.TiDBGlobalState>
implements TestOracle<TiDBProvider.TiDBGlobalState> {
    TiDBSchema s;
    TiDBSchema.TiDBTables targetTables;
    TiDBExpressionGenerator gen;
    TiDBSelect select;

    public TiDBTLPBase(TiDBProvider.TiDBGlobalState state) {
        super(state);
        TiDBErrors.addExpressionErrors(this.errors);
    }

    @Override
    public void check() throws SQLException {
        this.s = (TiDBSchema)((TiDBProvider.TiDBGlobalState)this.state).getSchema();
        this.targetTables = this.s.getRandomTableNonEmptyTables();
        this.gen = (TiDBExpressionGenerator)new TiDBExpressionGenerator((TiDBProvider.TiDBGlobalState)this.state).setColumns(this.targetTables.getColumns());
        this.initializeTernaryPredicateVariants();
        this.select = new TiDBSelect();
        this.select.setFetchColumns(this.generateFetchColumns());
        List<TiDBSchema.TiDBTable> tables = this.targetTables.getTables();
        if (Randomly.getBoolean()) {
            TiDBHintGenerator.generateHints(this.select, tables);
        }
        List<TiDBExpression> tableList = tables.stream().map(t -> new TiDBTableReference((TiDBSchema.TiDBTable)t)).collect(Collectors.toList());
        List<TiDBExpression> joins = TiDBJoin.getJoins(tableList, (TiDBProvider.TiDBGlobalState)this.state);
        this.select.setJoinList(joins);
        this.select.setFromList(tableList);
        this.select.setWhereClause(null);
    }

    List<TiDBExpression> generateFetchColumns() {
        return Arrays.asList(new TiDBColumnReference((TiDBSchema.TiDBColumn)this.targetTables.getColumns().get(0)));
    }

    @Override
    protected ExpressionGenerator<TiDBExpression> getGen() {
        return this.gen;
    }
}

