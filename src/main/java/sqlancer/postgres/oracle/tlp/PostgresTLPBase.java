/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.oracle.tlp;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.common.gen.ExpressionGenerator;
import sqlancer.common.oracle.TernaryLogicPartitioningOracleBase;
import sqlancer.common.oracle.TestOracle;
import sqlancer.postgres.PostgresGlobalState;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.ast.PostgresColumnValue;
import sqlancer.postgres.ast.PostgresConstant;
import sqlancer.postgres.ast.PostgresExpression;
import sqlancer.postgres.ast.PostgresJoin;
import sqlancer.postgres.ast.PostgresSelect;
import sqlancer.postgres.gen.PostgresCommon;
import sqlancer.postgres.gen.PostgresExpressionGenerator;
import sqlancer.postgres.oracle.PostgresNoRECOracle;

public class PostgresTLPBase
extends TernaryLogicPartitioningOracleBase<PostgresExpression, PostgresGlobalState>
implements TestOracle<PostgresGlobalState> {
    protected PostgresSchema s;
    protected PostgresSchema.PostgresTables targetTables;
    protected PostgresExpressionGenerator gen;
    protected PostgresSelect select;

    public PostgresTLPBase(PostgresGlobalState state) {
        super(state);
        PostgresCommon.addCommonExpressionErrors(this.errors);
        PostgresCommon.addCommonFetchErrors(this.errors);
    }

    @Override
    public void check() throws SQLException {
        this.s = (PostgresSchema)((PostgresGlobalState)this.state).getSchema();
        this.targetTables = this.s.getRandomTableNonEmptyTables();
        List<PostgresSchema.PostgresTable> tables = this.targetTables.getTables();
        List<PostgresJoin> joins = this.getJoinStatements((PostgresGlobalState)this.state, this.targetTables.getColumns(), tables);
        this.generateSelectBase(tables, joins);
    }

    protected List<PostgresJoin> getJoinStatements(PostgresGlobalState globalState, List<PostgresSchema.PostgresColumn> columns, List<PostgresSchema.PostgresTable> tables) {
        return PostgresNoRECOracle.getJoinStatements((PostgresGlobalState)this.state, columns, tables);
    }

    protected void generateSelectBase(List<PostgresSchema.PostgresTable> tables, List<PostgresJoin> joins) {
        List tableList = tables.stream().map(t -> new PostgresSelect.PostgresFromTable((PostgresSchema.PostgresTable)t, Randomly.getBoolean())).collect(Collectors.toList());
        this.gen = new PostgresExpressionGenerator((PostgresGlobalState)this.state).setColumns(this.targetTables.getColumns());
        this.initializeTernaryPredicateVariants();
        this.select = new PostgresSelect();
        this.select.setFetchColumns(this.generateFetchColumns());
        this.select.setFromList(tableList);
        this.select.setWhereClause(null);
        this.select.setJoinClauses(joins);
        if (Randomly.getBoolean()) {
            this.select.setForClause(PostgresSelect.ForClause.getRandom());
        }
    }

    List<PostgresExpression> generateFetchColumns() {
        if (Randomly.getBooleanWithRatherLowProbability()) {
            return Arrays.asList(new PostgresColumnValue(PostgresSchema.PostgresColumn.createDummy("*"), null));
        }
        ArrayList<PostgresExpression> fetchColumns = new ArrayList<PostgresExpression>();
        List<PostgresSchema.PostgresColumn> targetColumns = Randomly.nonEmptySubset(this.targetTables.getColumns());
        for (PostgresSchema.PostgresColumn c : targetColumns) {
            fetchColumns.add(new PostgresColumnValue(c, null));
        }
        return fetchColumns;
    }

    @Override
    protected ExpressionGenerator<PostgresExpression> getGen() {
        return this.gen;
    }

    public static PostgresSelect.PostgresSubquery createSubquery(PostgresGlobalState globalState, String name, PostgresSchema.PostgresTables tables) {
        ArrayList<PostgresExpression> columns = new ArrayList<PostgresExpression>();
        PostgresExpressionGenerator gen = new PostgresExpressionGenerator(globalState).setColumns(tables.getColumns());
        for (int i = 0; i < Randomly.smallNumber() + 1; ++i) {
            columns.add(gen.generateExpression(0));
        }
        PostgresSelect select = new PostgresSelect();
        select.setFromList(tables.getTables().stream().map(t -> new PostgresSelect.PostgresFromTable((PostgresSchema.PostgresTable)t, Randomly.getBoolean())).collect(Collectors.toList()));
        select.setFetchColumns(columns);
        if (Randomly.getBoolean()) {
            select.setWhereClause(gen.generateExpression(0, PostgresSchema.PostgresDataType.BOOLEAN));
        }
        if (Randomly.getBooleanWithRatherLowProbability()) {
            select.setOrderByClauses(gen.generateOrderBy());
        }
        if (Randomly.getBoolean()) {
            select.setLimitClause(PostgresConstant.createIntConstant(Randomly.getPositiveOrZeroNonCachedInteger()));
            if (Randomly.getBoolean()) {
                select.setOffsetClause(PostgresConstant.createIntConstant(Randomly.getPositiveOrZeroNonCachedInteger()));
            }
        }
        if (Randomly.getBooleanWithRatherLowProbability()) {
            select.setForClause(PostgresSelect.ForClause.getRandom());
        }
        return new PostgresSelect.PostgresSubquery(select, name);
    }
}

