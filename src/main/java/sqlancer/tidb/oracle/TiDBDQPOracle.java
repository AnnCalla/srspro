/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.oracle;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.ComparatorHelper;
import sqlancer.Randomly;
import sqlancer.common.oracle.TestOracle;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.tidb.TiDBErrors;
import sqlancer.tidb.TiDBExpressionGenerator;
import sqlancer.tidb.TiDBProvider;
import sqlancer.tidb.TiDBSchema;
import sqlancer.tidb.ast.TiDBColumnReference;
import sqlancer.tidb.ast.TiDBExpression;
import sqlancer.tidb.ast.TiDBJoin;
import sqlancer.tidb.ast.TiDBSelect;
import sqlancer.tidb.ast.TiDBTableReference;
import sqlancer.tidb.ast.TiDBText;
import sqlancer.tidb.gen.TiDBHintGenerator;
import sqlancer.tidb.visitor.TiDBVisitor;

public class TiDBDQPOracle
implements TestOracle<TiDBProvider.TiDBGlobalState> {
    private TiDBExpressionGenerator gen;
    private final TiDBProvider.TiDBGlobalState state;
    private TiDBSelect select;
    private final ExpectedErrors errors = new ExpectedErrors();

    public TiDBDQPOracle(TiDBProvider.TiDBGlobalState globalState) {
        this.state = globalState;
        TiDBErrors.addExpressionErrors(this.errors);
    }

    @Override
    public void check() throws SQLException {
        TiDBSchema.TiDBTables tables = ((TiDBSchema)this.state.getSchema()).getRandomTableNonEmptyTables();
        this.gen = (TiDBExpressionGenerator)new TiDBExpressionGenerator(this.state).setColumns(tables.getColumns());
        this.select = new TiDBSelect();
        ArrayList fetchColumns = new ArrayList();
        fetchColumns.addAll(Randomly.nonEmptySubset(tables.getColumns()).stream().map(c -> new TiDBColumnReference((TiDBSchema.TiDBColumn)c)).collect(Collectors.toList()));
        this.select.setFetchColumns(fetchColumns);
        List<TiDBExpression> tableList = tables.getTables().stream().map(t -> new TiDBTableReference((TiDBSchema.TiDBTable)t)).collect(Collectors.toList());
        List<TiDBExpression> joins = TiDBJoin.getJoins(tableList, this.state);
        this.select.setJoinList(joins);
        this.select.setFromList(tableList);
        if (Randomly.getBoolean()) {
            this.select.setWhereClause((TiDBExpression)this.gen.generateExpression());
        }
        if (Randomly.getBooleanWithRatherLowProbability()) {
            this.select.setOrderByClauses(this.gen.generateOrderBys());
        }
        if (Randomly.getBoolean()) {
            this.select.setLimitClause((TiDBExpression)this.gen.generateExpression());
        }
        if (Randomly.getBoolean()) {
            this.select.setOffsetClause((TiDBExpression)this.gen.generateExpression());
        }
        String originalQueryString = TiDBVisitor.asString(this.select);
        List<String> originalResult = ComparatorHelper.getResultSetFirstColumnAsString(originalQueryString, this.errors, this.state);
        List<TiDBText> hintList = TiDBHintGenerator.generateAllHints(this.select, tables.getTables());
        for (TiDBText hint : hintList) {
            this.select.setHint(hint);
            String queryString = TiDBVisitor.asString(this.select);
            List<String> result = ComparatorHelper.getResultSetFirstColumnAsString(queryString, this.errors, this.state);
            ComparatorHelper.assumeResultSetsAreEqual(originalResult, result, originalQueryString, List.of(queryString), this.state);
        }
    }
}

