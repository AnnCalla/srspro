/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mariadb.oracle;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.ComparatorHelper;
import sqlancer.Randomly;
import sqlancer.SQLConnection;
import sqlancer.common.oracle.TestOracle;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.mariadb.MariaDBErrors;
import sqlancer.mariadb.MariaDBProvider;
import sqlancer.mariadb.MariaDBSchema;
import sqlancer.mariadb.ast.MariaDBColumnName;
import sqlancer.mariadb.ast.MariaDBExpression;
import sqlancer.mariadb.ast.MariaDBJoin;
import sqlancer.mariadb.ast.MariaDBSelect;
import sqlancer.mariadb.ast.MariaDBTableReference;
import sqlancer.mariadb.ast.MariaDBVisitor;
import sqlancer.mariadb.gen.MariaDBExpressionGenerator;
import sqlancer.mariadb.gen.MariaDBSetGenerator;

public class MariaDBDQPOracle
implements TestOracle<MariaDBProvider.MariaDBGlobalState> {
    private final MariaDBProvider.MariaDBGlobalState state;
    private final MariaDBSchema s;
    private MariaDBExpressionGenerator gen;
    private MariaDBSelect select;
    private final ExpectedErrors errors = new ExpectedErrors();

    public MariaDBDQPOracle(MariaDBProvider.MariaDBGlobalState globalState) {
        this.state = globalState;
        this.s = (MariaDBSchema)globalState.getSchema();
        MariaDBErrors.addCommonErrors(this.errors);
    }

    @Override
    public void check() throws Exception {
        MariaDBSchema.MariaDBTables tables = this.s.getRandomTableNonEmptyTables();
        this.gen = new MariaDBExpressionGenerator(this.state.getRandomly()).setColumns(tables.getColumns()).setCon((SQLConnection)this.state.getConnection()).setState(this.state.getState());
        ArrayList<MariaDBExpression> fetchColumns = new ArrayList<MariaDBExpression>();
        fetchColumns.addAll(Randomly.nonEmptySubset(tables.getColumns()).stream().map(c -> new MariaDBColumnName((MariaDBSchema.MariaDBColumn)c)).collect(Collectors.toList()));
        this.select = new MariaDBSelect();
        this.select.setFetchColumns((List<MariaDBExpression>)fetchColumns);
        this.select.setSelectType(Randomly.fromOptions(MariaDBSelect.MariaDBSelectType.values()));
        if (Randomly.getBoolean()) {
            this.select.setWhereClause(this.gen.getRandomExpression());
        }
        if (Randomly.getBoolean()) {
            this.select.setGroupByClause(fetchColumns);
        }
        List<MariaDBJoin> joinExpressions = MariaDBJoin.getRandomJoinClauses(tables.getTables(), this.state);
        this.select.setJoinList(joinExpressions.stream().map(j -> j).collect(Collectors.toList()));
        this.select.setFromList(tables.getTables().stream().map(t -> new MariaDBTableReference((MariaDBSchema.MariaDBTable)t)).collect(Collectors.toList()));
        String originalQueryString = MariaDBVisitor.asString(this.select);
        List<String> originalResult = ComparatorHelper.getResultSetFirstColumnAsString(originalQueryString, this.errors, this.state);
        List<SQLQueryAdapter> optimizationList = MariaDBSetGenerator.getAllOptimizer(this.state);
        for (SQLQueryAdapter optimization : optimizationList) {
            optimization.execute(this.state, new String[0]);
            List<String> result = ComparatorHelper.getResultSetFirstColumnAsString(originalQueryString, this.errors, this.state);
            try {
                ComparatorHelper.assumeResultSetsAreEqual(originalResult, result, originalQueryString, List.of(originalQueryString), this.state);
            }
            catch (AssertionError e) {
                Object assertionMessage = String.format("The size of the result sets mismatch (%d and %d)!" + System.lineSeparator() + "First query: \"%s\", whose cardinality is: %d" + System.lineSeparator() + "Second query:\"%s\", whose cardinality is: %d", originalResult.size(), result.size(), originalQueryString, originalResult.size(), String.join((CharSequence)";", originalQueryString), result.size());
                assertionMessage = (String)assertionMessage + System.lineSeparator() + "The setting: " + optimization.getQueryString();
                throw new AssertionError(assertionMessage);
            }
        }
    }
}

