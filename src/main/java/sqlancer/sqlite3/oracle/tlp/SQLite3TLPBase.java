/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.oracle.tlp;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.common.gen.ExpressionGenerator;
import sqlancer.common.oracle.TernaryLogicPartitioningOracleBase;
import sqlancer.common.oracle.TestOracle;
import sqlancer.sqlite3.SQLite3Errors;
import sqlancer.sqlite3.SQLite3GlobalState;
import sqlancer.sqlite3.ast.SQLite3Expression;
import sqlancer.sqlite3.ast.SQLite3Select;
import sqlancer.sqlite3.gen.SQLite3Common;
import sqlancer.sqlite3.gen.SQLite3ExpressionGenerator;
import sqlancer.sqlite3.schema.SQLite3Schema;

public class SQLite3TLPBase
extends TernaryLogicPartitioningOracleBase<SQLite3Expression, SQLite3GlobalState>
implements TestOracle<SQLite3GlobalState> {
    SQLite3Schema s;
    SQLite3Schema.SQLite3Tables targetTables;
    SQLite3ExpressionGenerator gen;
    SQLite3Select select;

    public SQLite3TLPBase(SQLite3GlobalState state) {
        super(state);
        SQLite3Errors.addExpectedExpressionErrors(this.errors);
        SQLite3Errors.addQueryErrors(this.errors);
    }

    @Override
    public void check() throws SQLException {
        this.s = (SQLite3Schema)((SQLite3GlobalState)this.state).getSchema();
        this.targetTables = this.s.getRandomTableNonEmptyTables();
        this.gen = new SQLite3ExpressionGenerator((SQLite3GlobalState)this.state).setColumns(this.targetTables.getColumns());
        this.initializeTernaryPredicateVariants();
        this.select = new SQLite3Select();
        this.select.setFetchColumns(this.generateFetchColumns());
        List<SQLite3Schema.SQLite3Table> tables = this.targetTables.getTables();
        List<SQLite3Expression.Join> joinStatements = this.gen.getRandomJoinClauses(tables);
        List<SQLite3Expression> tableRefs = SQLite3Common.getTableRefs(tables, this.s);
        this.select.setJoinClauses(joinStatements.stream().collect(Collectors.toList()));
        this.select.setFromList(tableRefs);
        this.select.setWhereClause((SQLite3Expression)null);
    }

    List<SQLite3Expression> generateFetchColumns() {
        List<SQLite3Expression> columns = new ArrayList<SQLite3Expression>();
        if (Randomly.getBoolean()) {
            columns.add(new SQLite3Expression.SQLite3ColumnName(SQLite3Schema.SQLite3Column.createDummy("*"), null));
        } else {
            columns = Randomly.nonEmptySubset(this.targetTables.getColumns()).stream().map(c -> new SQLite3Expression.SQLite3ColumnName((SQLite3Schema.SQLite3Column)c, null)).collect(Collectors.toList());
        }
        return columns;
    }

    @Override
    protected ExpressionGenerator<SQLite3Expression> getGen() {
        return this.gen;
    }
}

