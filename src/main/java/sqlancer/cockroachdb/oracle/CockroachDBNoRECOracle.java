/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.oracle;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.SQLGlobalState;
import sqlancer.cockroachdb.CockroachDBCommon;
import sqlancer.cockroachdb.CockroachDBErrors;
import sqlancer.cockroachdb.CockroachDBProvider;
import sqlancer.cockroachdb.CockroachDBSchema;
import sqlancer.cockroachdb.CockroachDBVisitor;
import sqlancer.cockroachdb.ast.CockroachDBColumnReference;
import sqlancer.cockroachdb.ast.CockroachDBExpression;
import sqlancer.cockroachdb.ast.CockroachDBJoin;
import sqlancer.cockroachdb.ast.CockroachDBSelect;
import sqlancer.cockroachdb.ast.CockroachDBTableReference;
import sqlancer.cockroachdb.gen.CockroachDBExpressionGenerator;
import sqlancer.common.oracle.NoRECBase;
import sqlancer.common.oracle.TestOracle;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.common.query.SQLancerResultSet;

public class CockroachDBNoRECOracle
extends NoRECBase<CockroachDBProvider.CockroachDBGlobalState>
implements TestOracle<CockroachDBProvider.CockroachDBGlobalState> {
    private CockroachDBExpressionGenerator gen;

    public CockroachDBNoRECOracle(CockroachDBProvider.CockroachDBGlobalState globalState) {
        super(globalState);
        CockroachDBErrors.addExpressionErrors(this.errors);
        CockroachDBErrors.addTransactionErrors(this.errors);
        this.errors.add("unable to vectorize execution plan");
        this.errors.add(" mismatched physical types at index");
    }

    @Override
    public void check() throws SQLException {
        CockroachDBSchema.CockroachDBTables tables = ((CockroachDBSchema)((CockroachDBProvider.CockroachDBGlobalState)this.state).getSchema()).getRandomTableNonEmptyTables();
        List<CockroachDBTableReference> tableL = tables.getTables().stream().map(t -> new CockroachDBTableReference((CockroachDBSchema.CockroachDBTable)t)).collect(Collectors.toList());
        List<CockroachDBExpression> tableList = CockroachDBCommon.getTableReferences(tableL);
        this.gen = (CockroachDBExpressionGenerator)new CockroachDBExpressionGenerator((CockroachDBProvider.CockroachDBGlobalState)this.state).setColumns(tables.getColumns());
        List<CockroachDBExpression> joinExpressions = CockroachDBNoRECOracle.getJoins(tableList, (CockroachDBProvider.CockroachDBGlobalState)this.state);
        CockroachDBExpression whereCondition = this.gen.generateExpression(CockroachDBSchema.CockroachDBDataType.BOOL.get());
        int optimizableCount = this.getOptimizedResult(whereCondition, tableList, this.errors, joinExpressions);
        if (optimizableCount == -1) {
            throw new IgnoreMeException();
        }
        int nonOptimizableCount = this.getNonOptimizedResult(whereCondition, tableList, this.errors, joinExpressions);
        if (nonOptimizableCount == -1) {
            throw new IgnoreMeException();
        }
        if (optimizableCount != nonOptimizableCount) {
            ((CockroachDBProvider.CockroachDBGlobalState)this.state).getState().getLocalState().log(this.optimizedQueryString + ";\n" + this.unoptimizedQueryString + ";");
            throw new AssertionError((Object)CockroachDBVisitor.asString(whereCondition));
        }
    }

    public static List<CockroachDBExpression> getJoins(List<CockroachDBExpression> tableList, CockroachDBProvider.CockroachDBGlobalState globalState) throws AssertionError {
        ArrayList<CockroachDBExpression> joinExpressions = new ArrayList<CockroachDBExpression>();
        while (tableList.size() >= 2 && Randomly.getBoolean()) {
            CockroachDBTableReference leftTable = (CockroachDBTableReference)tableList.remove(0);
            CockroachDBTableReference rightTable = (CockroachDBTableReference)tableList.remove(0);
            ArrayList columns = new ArrayList(leftTable.getTable().getColumns());
            columns.addAll(rightTable.getTable().getColumns());
            CockroachDBExpressionGenerator joinGen = (CockroachDBExpressionGenerator)new CockroachDBExpressionGenerator(globalState).setColumns(columns);
            joinExpressions.add(CockroachDBJoin.createJoin(leftTable, rightTable, CockroachDBJoin.JoinType.getRandomExcept(CockroachDBJoin.JoinType.ANTI, CockroachDBJoin.JoinType.SEMI), joinGen.generateExpression(CockroachDBSchema.CockroachDBDataType.BOOL.get())));
        }
        return joinExpressions;
    }

    private int getOptimizedResult(CockroachDBExpression whereCondition, List<CockroachDBExpression> tableList, ExpectedErrors errors, List<CockroachDBExpression> joinExpressions) throws SQLException {
        CockroachDBSelect select = new CockroachDBSelect();
        CockroachDBSchema.CockroachDBColumn c = new CockroachDBSchema.CockroachDBColumn("COUNT(*)", null, false, false);
        select.setFetchColumns(Arrays.asList(new CockroachDBColumnReference(c)));
        select.setFromList(tableList);
        select.setWhereClause(whereCondition);
        select.setJoinList(joinExpressions);
        if (Randomly.getBooleanWithRatherLowProbability()) {
            select.setOrderByClauses(this.gen.getOrderingTerms());
        }
        String s = CockroachDBVisitor.asString(select);
        if (((CockroachDBProvider.CockroachDBGlobalState)this.state).getOptions().logEachSelect()) {
            ((CockroachDBProvider.CockroachDBGlobalState)this.state).getLogger().writeCurrent(s);
        }
        this.optimizedQueryString = s;
        SQLQueryAdapter q = new SQLQueryAdapter(s, errors);
        return this.getCount(this.state, q);
    }

    private int getNonOptimizedResult(CockroachDBExpression whereCondition, List<CockroachDBExpression> tableList, ExpectedErrors errors, List<CockroachDBExpression> joinList) throws SQLException {
        Object fromString = tableList.stream().map(t -> ((CockroachDBTableReference)t).getTable().getName()).collect(Collectors.joining(", "));
        if (!tableList.isEmpty() && !joinList.isEmpty()) {
            fromString = (String)fromString + ", ";
        }
        String s = "SELECT SUM(count) FROM (SELECT CAST(" + CockroachDBVisitor.asString(whereCondition) + " IS TRUE AS INT) as count FROM " + (String)fromString + " " + joinList.stream().map(j -> CockroachDBVisitor.asString(j)).collect(Collectors.joining(", ")) + ")";
        if (((CockroachDBProvider.CockroachDBGlobalState)this.state).getOptions().logEachSelect()) {
            ((CockroachDBProvider.CockroachDBGlobalState)this.state).getLogger().writeCurrent(s);
        }
        this.unoptimizedQueryString = s;
        SQLQueryAdapter q = new SQLQueryAdapter(s, errors);
        return this.getCount(this.state, q);
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    private int getCount(SQLGlobalState<?, ?> globalState, SQLQueryAdapter q) throws AssertionError {
        int count = 0;
        try (SQLancerResultSet rs = q.executeAndGet(globalState, new String[0]);){
            if (rs == null) {
                int n = -1;
                return n;
            }
            if (!rs.next()) return count;
            count = rs.getInt(1);
            return count;
        }
        catch (Exception e) {
            throw new AssertionError(q.getQueryString(), e);
        }
    }

    @Override
    public String getLastQueryString() {
        return this.optimizedQueryString;
    }
}

