/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.oracle.tlp;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.cockroachdb.CockroachDBErrors;
import sqlancer.cockroachdb.CockroachDBProvider;
import sqlancer.cockroachdb.CockroachDBSchema;
import sqlancer.cockroachdb.ast.CockroachDBColumnReference;
import sqlancer.cockroachdb.ast.CockroachDBExpression;
import sqlancer.cockroachdb.ast.CockroachDBSelect;
import sqlancer.cockroachdb.ast.CockroachDBTableReference;
import sqlancer.cockroachdb.gen.CockroachDBExpressionGenerator;
import sqlancer.cockroachdb.oracle.CockroachDBNoRECOracle;
import sqlancer.common.gen.ExpressionGenerator;
import sqlancer.common.oracle.TernaryLogicPartitioningOracleBase;
import sqlancer.common.oracle.TestOracle;

public class CockroachDBTLPBase
extends TernaryLogicPartitioningOracleBase<CockroachDBExpression, CockroachDBProvider.CockroachDBGlobalState>
implements TestOracle<CockroachDBProvider.CockroachDBGlobalState> {
    CockroachDBSchema s;
    CockroachDBSchema.CockroachDBTables targetTables;
    CockroachDBExpressionGenerator gen;
    CockroachDBSelect select;

    public CockroachDBTLPBase(CockroachDBProvider.CockroachDBGlobalState state) {
        super(state);
        CockroachDBErrors.addExpressionErrors(this.errors);
    }

    @Override
    public void check() throws SQLException {
        this.s = (CockroachDBSchema)((CockroachDBProvider.CockroachDBGlobalState)this.state).getSchema();
        this.targetTables = this.s.getRandomTableNonEmptyTables();
        this.gen = (CockroachDBExpressionGenerator)new CockroachDBExpressionGenerator((CockroachDBProvider.CockroachDBGlobalState)this.state).setColumns(this.targetTables.getColumns());
        this.initializeTernaryPredicateVariants();
        this.select = new CockroachDBSelect();
        this.select.setFetchColumns(this.generateFetchColumns());
        List<CockroachDBSchema.CockroachDBTable> tables = this.targetTables.getTables();
        List<CockroachDBExpression> tableList = tables.stream().map(t -> new CockroachDBTableReference((CockroachDBSchema.CockroachDBTable)t)).collect(Collectors.toList());
        List<CockroachDBExpression> joins = CockroachDBNoRECOracle.getJoins(tableList, (CockroachDBProvider.CockroachDBGlobalState)this.state);
        this.select.setJoinList(joins);
        this.select.setFromList(tableList);
        this.select.setWhereClause(null);
    }

    List<CockroachDBExpression> generateFetchColumns() {
        ArrayList<CockroachDBExpression> columns = new ArrayList<CockroachDBExpression>();
        if (Randomly.getBoolean() || this.targetTables.getColumns().size() == 0) {
            columns.add(new CockroachDBColumnReference(new CockroachDBSchema.CockroachDBColumn("*", null, false, false)));
        } else {
            columns.addAll(Randomly.nonEmptySubset(this.targetTables.getColumns()).stream().map(c -> new CockroachDBColumnReference((CockroachDBSchema.CockroachDBColumn)c)).collect(Collectors.toList()));
        }
        return columns;
    }

    @Override
    protected ExpressionGenerator<CockroachDBExpression> getGen() {
        return this.gen;
    }
}

