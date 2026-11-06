/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.oracle;

import java.util.ArrayList;
import java.util.List;
import sqlancer.Randomly;
import sqlancer.sqlite3.SQLite3GlobalState;
import sqlancer.sqlite3.ast.SQLite3Constant;
import sqlancer.sqlite3.ast.SQLite3Expression;
import sqlancer.sqlite3.ast.SQLite3Select;
import sqlancer.sqlite3.ast.SQLite3SetClause;
import sqlancer.sqlite3.ast.SQLite3WindowFunction;
import sqlancer.sqlite3.ast.SQLite3WindowFunctionExpression;
import sqlancer.sqlite3.gen.SQLite3Common;
import sqlancer.sqlite3.gen.SQLite3ExpressionGenerator;
import sqlancer.sqlite3.schema.SQLite3Schema;

public final class SQLite3RandomQuerySynthesizer {
    private SQLite3RandomQuerySynthesizer() {
    }

    public static SQLite3Expression generate(SQLite3GlobalState globalState, int size) {
        boolean orderBy;
        boolean groupBy;
        Randomly r = globalState.getRandomly();
        SQLite3Schema s = (SQLite3Schema)globalState.getSchema();
        SQLite3Schema.SQLite3Tables targetTables = s.getRandomTableNonEmptyTables();
        ArrayList<SQLite3Expression> expressions = new ArrayList<SQLite3Expression>();
        SQLite3ExpressionGenerator gen = new SQLite3ExpressionGenerator(globalState).setColumns(targetTables.getColumns());
        SQLite3ExpressionGenerator whereClauseGen = new SQLite3ExpressionGenerator(globalState).setColumns(targetTables.getColumns());
        SQLite3ExpressionGenerator aggregateGen = new SQLite3ExpressionGenerator(globalState).setColumns(targetTables.getColumns()).allowAggregateFunctions();
        SQLite3Select select = new SQLite3Select();
        select.setSelectType(Randomly.fromOptions(SQLite3Select.SelectType.values()));
        for (int i = 0; i < size; ++i) {
            if (Randomly.getBooleanWithRatherLowProbability()) {
                SQLite3Expression baseWindowFunction;
                boolean normalAggregateFunction = Randomly.getBoolean();
                if (!normalAggregateFunction) {
                    baseWindowFunction = SQLite3WindowFunction.getRandom(targetTables.getColumns(), globalState);
                } else {
                    baseWindowFunction = gen.getAggregateFunction(true);
                    assert (baseWindowFunction != null);
                }
                SQLite3WindowFunctionExpression windowFunction = new SQLite3WindowFunctionExpression(baseWindowFunction);
                if (Randomly.getBooleanWithRatherLowProbability() && normalAggregateFunction) {
                    windowFunction.setFilterClause(gen.generateExpression());
                }
                if (Randomly.getBooleanWithRatherLowProbability()) {
                    windowFunction.setOrderBy(gen.generateOrderBys());
                }
                if (Randomly.getBooleanWithRatherLowProbability()) {
                    windowFunction.setPartitionBy(gen.getRandomExpressions(Randomly.smallNumber()));
                }
                if (Randomly.getBooleanWithRatherLowProbability()) {
                    SQLite3Expression windowFunctionTerm;
                    windowFunction.setFrameSpecKind(SQLite3WindowFunctionExpression.SQLite3FrameSpecKind.getRandom());
                    if (Randomly.getBoolean()) {
                        windowFunctionTerm = new SQLite3WindowFunctionExpression.SQLite3WindowFunctionFrameSpecTerm(Randomly.fromOptions(SQLite3WindowFunctionExpression.SQLite3WindowFunctionFrameSpecTerm.SQLite3WindowFunctionFrameSpecTermKind.UNBOUNDED_PRECEDING, SQLite3WindowFunctionExpression.SQLite3WindowFunctionFrameSpecTerm.SQLite3WindowFunctionFrameSpecTermKind.CURRENT_ROW));
                    } else if (Randomly.getBoolean()) {
                        windowFunctionTerm = new SQLite3WindowFunctionExpression.SQLite3WindowFunctionFrameSpecTerm(gen.generateExpression(), SQLite3WindowFunctionExpression.SQLite3WindowFunctionFrameSpecTerm.SQLite3WindowFunctionFrameSpecTermKind.EXPR_PRECEDING);
                    } else {
                        SQLite3WindowFunctionExpression.SQLite3WindowFunctionFrameSpecTerm left = SQLite3RandomQuerySynthesizer.getTerm(true, gen);
                        SQLite3WindowFunctionExpression.SQLite3WindowFunctionFrameSpecTerm right = SQLite3RandomQuerySynthesizer.getTerm(false, gen);
                        windowFunctionTerm = new SQLite3WindowFunctionExpression.SQLite3WindowFunctionFrameSpecBetween(left, right);
                    }
                    windowFunction.setFrameSpec(windowFunctionTerm);
                    if (Randomly.getBoolean()) {
                        windowFunction.setExclude(SQLite3WindowFunctionExpression.SQLite3FrameSpecExclude.getRandom());
                    }
                }
                expressions.add(windowFunction);
                continue;
            }
            expressions.add(aggregateGen.generateExpression());
        }
        select.setFetchColumns((List<SQLite3Expression>)expressions);
        List<SQLite3Schema.SQLite3Table> tables = targetTables.getTables();
        if (Randomly.getBooleanWithRatherLowProbability()) {
            select.setJoinClauses(gen.getRandomJoinClauses(tables));
        }
        select.setFromList(SQLite3Common.getTableRefs(tables, s));
        if (Randomly.getBoolean()) {
            select.setWhereClause(whereClauseGen.generateExpression());
        }
        if (groupBy = Randomly.getBooleanWithRatherLowProbability()) {
            select.setGroupByClause(gen.getRandomExpressions(Randomly.smallNumber() + 1));
            if (Randomly.getBoolean()) {
                select.setHavingClause(aggregateGen.generateExpression());
            }
        }
        if (orderBy = Randomly.getBooleanWithRatherLowProbability()) {
            select.setOrderByClauses(gen.generateOrderBys());
        }
        if (Randomly.getBooleanWithRatherLowProbability()) {
            select.setLimitClause(SQLite3Constant.createIntConstant(r.getInteger()));
            if (Randomly.getBoolean()) {
                select.setOffsetClause(SQLite3Constant.createIntConstant(r.getInteger()));
            }
        }
        if (!orderBy && !groupBy && Randomly.getBooleanWithSmallProbability()) {
            return new SQLite3SetClause(select, SQLite3RandomQuerySynthesizer.generate(globalState, size), SQLite3SetClause.SQLite3ClauseType.getRandom());
        }
        return select;
    }

    private static SQLite3WindowFunctionExpression.SQLite3WindowFunctionFrameSpecTerm getTerm(boolean isLeftTerm, SQLite3ExpressionGenerator gen) {
        if (Randomly.getBoolean()) {
            SQLite3Expression expr = gen.generateExpression();
            SQLite3WindowFunctionExpression.SQLite3WindowFunctionFrameSpecTerm.SQLite3WindowFunctionFrameSpecTermKind kind = Randomly.fromOptions(SQLite3WindowFunctionExpression.SQLite3WindowFunctionFrameSpecTerm.SQLite3WindowFunctionFrameSpecTermKind.EXPR_FOLLOWING, SQLite3WindowFunctionExpression.SQLite3WindowFunctionFrameSpecTerm.SQLite3WindowFunctionFrameSpecTermKind.EXPR_PRECEDING);
            return new SQLite3WindowFunctionExpression.SQLite3WindowFunctionFrameSpecTerm(expr, kind);
        }
        if (Randomly.getBoolean()) {
            return new SQLite3WindowFunctionExpression.SQLite3WindowFunctionFrameSpecTerm(SQLite3WindowFunctionExpression.SQLite3WindowFunctionFrameSpecTerm.SQLite3WindowFunctionFrameSpecTermKind.CURRENT_ROW);
        }
        if (isLeftTerm) {
            return new SQLite3WindowFunctionExpression.SQLite3WindowFunctionFrameSpecTerm(SQLite3WindowFunctionExpression.SQLite3WindowFunctionFrameSpecTerm.SQLite3WindowFunctionFrameSpecTermKind.UNBOUNDED_PRECEDING);
        }
        return new SQLite3WindowFunctionExpression.SQLite3WindowFunctionFrameSpecTerm(SQLite3WindowFunctionExpression.SQLite3WindowFunctionFrameSpecTerm.SQLite3WindowFunctionFrameSpecTermKind.UNBOUNDED_FOLLOWING);
    }
}

