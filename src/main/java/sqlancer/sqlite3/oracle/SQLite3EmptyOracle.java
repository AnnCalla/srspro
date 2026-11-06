/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.oracle;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.common.ast.newast.TableReferenceNode;
import sqlancer.common.oracle.TestOracle;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.sqlite3.SQLite3Errors;
import sqlancer.sqlite3.SQLite3GlobalState;
import sqlancer.sqlite3.ast.SQLite3Expression;
import sqlancer.sqlite3.ast.SQLite3Select;
import sqlancer.sqlite3.gen.SQLite3ExpressionGenerator;
import sqlancer.sqlite3.schema.SQLite3Schema;

public class SQLite3EmptyOracle
implements TestOracle<SQLite3GlobalState> {
    private SQLite3ExpressionGenerator gen;
    private final SQLite3Schema schema;
    private final SQLite3GlobalState state;
    private final ExpectedErrors errors = new ExpectedErrors();

    public SQLite3EmptyOracle(SQLite3GlobalState globalState) {
        this.state = globalState;
        this.schema = (SQLite3Schema)globalState.getSchema();
        SQLite3Errors.addExpectedExpressionErrors(this.errors);
        SQLite3Errors.addQueryErrors(this.errors);
    }

    @Override
    public void check() throws SQLException {
        SQLite3Schema.SQLite3Tables tables = this.schema.getRandomTableNonEmptyTables();
        if (tables.getTables().size() < 2) {
            return;
        }
        List tableList = tables.getTables().stream().map(t -> new TableReferenceNode((SQLite3Schema.SQLite3Table)t)).collect(Collectors.toList());
        ArrayList<SQLite3Expression> fetchColumns = new ArrayList<SQLite3Expression>();
        fetchColumns.addAll(Randomly.nonEmptySubset(((SQLite3Schema.SQLite3Table)((TableReferenceNode)tableList.get(0)).getTable()).getColumns().stream().map(c -> new SQLite3Expression.SQLite3ColumnName((SQLite3Schema.SQLite3Column)c, null)).collect(Collectors.toList())));
        List<SQLite3Schema.SQLite3Column> columns = tables.getColumns();
        SQLite3ExpressionGenerator gen = new SQLite3ExpressionGenerator(this.state).setColumns(columns);
        SQLite3Expression randomWhereCondition = gen.generateExpression();
        SQLite3Select select = new SQLite3Select();
        select.setFetchColumns((List<SQLite3Expression>)fetchColumns);
        int strategy = this.state.getRandomly().getintMintoMax(1, 1);
        switch (strategy) {
            case 1: {
                break;
            }
            default: {
                throw new AssertionError();
            }
        }
    }
}

