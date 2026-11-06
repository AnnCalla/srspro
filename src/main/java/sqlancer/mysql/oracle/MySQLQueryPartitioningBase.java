/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.oracle;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.common.gen.ExpressionGenerator;
import sqlancer.common.oracle.TernaryLogicPartitioningOracleBase;
import sqlancer.common.oracle.TestOracle;
import sqlancer.mysql.MySQLErrors;
import sqlancer.mysql.MySQLGlobalState;
import sqlancer.mysql.MySQLSchema;
import sqlancer.mysql.ast.MySQLColumnReference;
import sqlancer.mysql.ast.MySQLExpression;
import sqlancer.mysql.ast.MySQLSelect;
import sqlancer.mysql.ast.MySQLTableReference;
import sqlancer.mysql.gen.MySQLExpressionGenerator;

public abstract class MySQLQueryPartitioningBase
extends TernaryLogicPartitioningOracleBase<MySQLExpression, MySQLGlobalState>
implements TestOracle<MySQLGlobalState> {
    MySQLSchema s;
    MySQLSchema.MySQLTables targetTables;
    MySQLExpressionGenerator gen;
    MySQLSelect select;

    public MySQLQueryPartitioningBase(MySQLGlobalState state) {
        super(state);
        MySQLErrors.addExpressionErrors(this.errors);
    }

    @Override
    public void check() throws SQLException {
        this.s = (MySQLSchema)((MySQLGlobalState)this.state).getSchema();
        this.targetTables = this.s.getRandomTableNonEmptyTables();
        this.gen = (MySQLExpressionGenerator)new MySQLExpressionGenerator((MySQLGlobalState)this.state).setColumns(this.targetTables.getColumns());
        this.initializeTernaryPredicateVariants();
        this.select = new MySQLSelect();
        this.select.setFetchColumns(this.generateFetchColumns());
        List<MySQLSchema.MySQLTable> tables = this.targetTables.getTables();
        List<MySQLExpression> tableList = tables.stream().map(t -> new MySQLTableReference((MySQLSchema.MySQLTable)t)).collect(Collectors.toList());
        this.select.setFromList(tableList);
        this.select.setWhereClause(null);
    }

    List<MySQLExpression> generateFetchColumns() {
        return Arrays.asList(MySQLColumnReference.create((MySQLSchema.MySQLColumn)this.targetTables.getColumns().get(0), null));
    }

    @Override
    protected ExpressionGenerator<MySQLExpression> getGen() {
        return this.gen;
    }
}

