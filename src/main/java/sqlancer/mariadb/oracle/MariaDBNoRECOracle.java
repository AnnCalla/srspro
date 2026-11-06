/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mariadb.oracle;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import sqlancer.IgnoreMeException;
import sqlancer.common.oracle.NoRECBase;
import sqlancer.common.oracle.TestOracle;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.common.query.SQLancerResultSet;
import sqlancer.mariadb.MariaDBErrors;
import sqlancer.mariadb.MariaDBProvider;
import sqlancer.mariadb.MariaDBSchema;
import sqlancer.mariadb.ast.MariaDBAggregate;
import sqlancer.mariadb.ast.MariaDBColumnName;
import sqlancer.mariadb.ast.MariaDBExpression;
import sqlancer.mariadb.ast.MariaDBPostfixUnaryOperation;
import sqlancer.mariadb.ast.MariaDBSelect;
import sqlancer.mariadb.ast.MariaDBTableReference;
import sqlancer.mariadb.ast.MariaDBText;
import sqlancer.mariadb.ast.MariaDBVisitor;
import sqlancer.mariadb.gen.MariaDBExpressionGenerator;

public class MariaDBNoRECOracle
extends NoRECBase<MariaDBProvider.MariaDBGlobalState>
implements TestOracle<MariaDBProvider.MariaDBGlobalState> {
    private final MariaDBSchema s;
    private static final int NOT_FOUND = -1;

    public MariaDBNoRECOracle(MariaDBProvider.MariaDBGlobalState globalState) {
        super(globalState);
        this.s = (MariaDBSchema)globalState.getSchema();
        MariaDBErrors.addCommonErrors(this.errors);
    }

    @Override
    public void check() throws SQLException {
        MariaDBSchema.MariaDBTable randomTable = (MariaDBSchema.MariaDBTable)this.s.getRandomTable();
        List<MariaDBSchema.MariaDBColumn> columns = randomTable.getColumns();
        MariaDBExpressionGenerator gen = new MariaDBExpressionGenerator(((MariaDBProvider.MariaDBGlobalState)this.state).getRandomly()).setColumns(columns).setCon(this.con).setState(((MariaDBProvider.MariaDBGlobalState)this.state).getState());
        MariaDBExpression randomWhereCondition = gen.getRandomExpression();
        List<MariaDBExpression> groupBys = Collections.emptyList();
        int optimizedCount = this.getOptimizedQuery(randomTable, randomWhereCondition, groupBys);
        int unoptimizedCount = this.getUnoptimizedQuery(randomTable, randomWhereCondition, groupBys);
        if (optimizedCount == -1 || unoptimizedCount == -1) {
            throw new IgnoreMeException();
        }
        if (optimizedCount != unoptimizedCount) {
            ((MariaDBProvider.MariaDBGlobalState)this.state).getState().getLocalState().log(this.optimizedQueryString + ";\n" + this.unoptimizedQueryString + ";");
            throw new AssertionError((Object)(optimizedCount + " " + unoptimizedCount));
        }
    }

    private int getUnoptimizedQuery(MariaDBSchema.MariaDBTable randomTable, MariaDBExpression randomWhereCondition, List<MariaDBExpression> groupBys) throws SQLException {
        MariaDBSelect select = new MariaDBSelect();
        select.setGroupByClause(groupBys);
        MariaDBPostfixUnaryOperation isTrue = new MariaDBPostfixUnaryOperation(MariaDBPostfixUnaryOperation.MariaDBPostfixUnaryOperator.IS_TRUE, randomWhereCondition);
        MariaDBText asText = new MariaDBText(isTrue, " as count", false);
        select.setFetchColumns(Arrays.asList(asText));
        select.setFromList(Arrays.asList(new MariaDBTableReference(randomTable)));
        select.setSelectType(MariaDBSelect.MariaDBSelectType.ALL);
        int secondCount = 0;
        this.unoptimizedQueryString = "SELECT SUM(count) FROM (" + MariaDBVisitor.asString(select) + ") as asdf";
        SQLQueryAdapter q = new SQLQueryAdapter(this.unoptimizedQueryString, this.errors);
        try (SQLancerResultSet rs = q.executeAndGet((MariaDBProvider.MariaDBGlobalState)this.state, new String[0]);){
            if (rs == null) {
                int n = -1;
                return n;
            }
            while (rs.next()) {
                secondCount = rs.getInt(1);
            }
        }
        return secondCount;
    }

    private int getOptimizedQuery(MariaDBSchema.MariaDBTable randomTable, MariaDBExpression randomWhereCondition, List<MariaDBExpression> groupBys) throws SQLException {
        int firstCount;
        MariaDBSelect select = new MariaDBSelect();
        select.setGroupByClause(groupBys);
        MariaDBAggregate aggr = new MariaDBAggregate(new MariaDBColumnName(new MariaDBSchema.MariaDBColumn("*", MariaDBSchema.MariaDBDataType.INT, false, 0)), MariaDBAggregate.MariaDBAggregateFunction.COUNT);
        select.setFetchColumns(Arrays.asList(aggr));
        select.setFromList(Arrays.asList(new MariaDBTableReference(randomTable)));
        select.setWhereClause(randomWhereCondition);
        select.setSelectType(MariaDBSelect.MariaDBSelectType.ALL);
        this.optimizedQueryString = MariaDBVisitor.asString(select);
        SQLQueryAdapter q = new SQLQueryAdapter(this.optimizedQueryString, this.errors);
        try (SQLancerResultSet rs = q.executeAndGet((MariaDBProvider.MariaDBGlobalState)this.state, new String[0]);){
            if (rs == null) {
                firstCount = -1;
            } else {
                rs.next();
                firstCount = rs.getInt(1);
            }
        }
        catch (Exception e) {
            throw new AssertionError(this.optimizedQueryString, e);
        }
        return firstCount;
    }
}

