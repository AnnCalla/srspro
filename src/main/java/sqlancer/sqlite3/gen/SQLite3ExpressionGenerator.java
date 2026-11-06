/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.gen;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.common.gen.ExpressionGenerator;
import sqlancer.common.gen.NoRECGenerator;
import sqlancer.common.gen.TLPWhereGenerator;
import sqlancer.common.schema.AbstractTables;
import sqlancer.sqlite3.SQLite3GlobalState;
import sqlancer.sqlite3.SQLite3Options;
import sqlancer.sqlite3.ast.SQLite3Aggregate;
import sqlancer.sqlite3.ast.SQLite3Case;
import sqlancer.sqlite3.ast.SQLite3Constant;
import sqlancer.sqlite3.ast.SQLite3Expression;
import sqlancer.sqlite3.ast.SQLite3Function;
import sqlancer.sqlite3.ast.SQLite3RowValueExpression;
import sqlancer.sqlite3.ast.SQLite3Select;
import sqlancer.sqlite3.ast.SQLite3UnaryOperation;
import sqlancer.sqlite3.gen.SQLite3MatchStringGenerator;
import sqlancer.sqlite3.oracle.SQLite3RandomQuerySynthesizer;
import sqlancer.sqlite3.schema.SQLite3Schema;

public class SQLite3ExpressionGenerator
implements ExpressionGenerator<SQLite3Expression>,
NoRECGenerator<SQLite3Select, SQLite3Expression.Join, SQLite3Expression, SQLite3Schema.SQLite3Table, SQLite3Schema.SQLite3Column>,
TLPWhereGenerator<SQLite3Select, SQLite3Expression.Join, SQLite3Expression, SQLite3Schema.SQLite3Table, SQLite3Schema.SQLite3Column> {
    private SQLite3Schema.SQLite3RowValue rw;
    private final SQLite3GlobalState globalState;
    private boolean tryToGenerateKnownResult;
    private List<SQLite3Schema.SQLite3Column> columns = Collections.emptyList();
    private List<SQLite3Schema.SQLite3Table> targetTables;
    private final Randomly r;
    private boolean deterministicOnly;
    private boolean allowMatchClause;
    private boolean allowAggregateFunctions;
    private boolean allowSubqueries;
    private boolean allowAggreates;

    public SQLite3ExpressionGenerator(SQLite3ExpressionGenerator other) {
        this.rw = other.rw;
        this.globalState = other.globalState;
        this.tryToGenerateKnownResult = other.tryToGenerateKnownResult;
        this.columns = new ArrayList<SQLite3Schema.SQLite3Column>(other.columns);
        this.targetTables = other.targetTables;
        this.r = other.r;
        this.deterministicOnly = other.deterministicOnly;
        this.allowMatchClause = other.allowMatchClause;
        this.allowAggregateFunctions = other.allowAggregateFunctions;
        this.allowSubqueries = other.allowSubqueries;
        this.allowAggreates = other.allowAggreates;
    }

    public SQLite3ExpressionGenerator(SQLite3GlobalState globalState) {
        this.globalState = globalState;
        this.r = globalState.getRandomly();
    }

    public SQLite3ExpressionGenerator deterministicOnly() {
        SQLite3ExpressionGenerator gen = new SQLite3ExpressionGenerator(this);
        gen.deterministicOnly = true;
        return gen;
    }

    public SQLite3ExpressionGenerator allowAggregateFunctions() {
        SQLite3ExpressionGenerator gen = new SQLite3ExpressionGenerator(this);
        gen.allowAggregateFunctions = true;
        return gen;
    }

    public SQLite3ExpressionGenerator setColumns(List<SQLite3Schema.SQLite3Column> columns) {
        SQLite3ExpressionGenerator gen = new SQLite3ExpressionGenerator(this);
        gen.columns = new ArrayList<SQLite3Schema.SQLite3Column>(columns);
        return gen;
    }

    public SQLite3ExpressionGenerator setRowValue(SQLite3Schema.SQLite3RowValue rw) {
        SQLite3ExpressionGenerator gen = new SQLite3ExpressionGenerator(this);
        gen.rw = rw;
        return gen;
    }

    public SQLite3ExpressionGenerator allowMatchClause() {
        SQLite3ExpressionGenerator gen = new SQLite3ExpressionGenerator(this);
        gen.allowMatchClause = true;
        return gen;
    }

    public SQLite3ExpressionGenerator allowSubqueries() {
        SQLite3ExpressionGenerator gen = new SQLite3ExpressionGenerator(this);
        gen.allowSubqueries = true;
        return gen;
    }

    public SQLite3ExpressionGenerator tryToGenerateKnownResult() {
        SQLite3ExpressionGenerator gen = new SQLite3ExpressionGenerator(this);
        gen.tryToGenerateKnownResult = true;
        return gen;
    }

    public static SQLite3Expression getRandomLiteralValue(SQLite3GlobalState globalState) {
        return new SQLite3ExpressionGenerator(globalState).getRandomLiteralValueInternal(globalState.getRandomly());
    }

    @Override
    public List<SQLite3Expression> generateOrderBys() {
        ArrayList<SQLite3Expression> expressions = new ArrayList<SQLite3Expression>();
        for (int i = 0; i < Randomly.smallNumber() + 1; ++i) {
            expressions.add(this.generateOrderingTerm());
        }
        return expressions;
    }

    public List<SQLite3Expression.Join> getRandomJoinClauses(List<SQLite3Schema.SQLite3Table> tables) {
        ArrayList<SQLite3Expression.Join> joinStatements = new ArrayList<SQLite3Expression.Join>();
        if (!((SQLite3Options)this.globalState.getDbmsSpecificOptions()).testJoins) {
            return joinStatements;
        }
        ArrayList<SQLite3Expression.Join.JoinType> options = new ArrayList<SQLite3Expression.Join.JoinType>(Arrays.asList(SQLite3Expression.Join.JoinType.values()));
        if (Randomly.getBoolean() && tables.size() > 1) {
            int nrJoinClauses = (int)Randomly.getNotCachedInteger(0, tables.size());
            if (nrJoinClauses > 1) {
                options.remove((Object)SQLite3Expression.Join.JoinType.NATURAL);
            }
            for (int i = 0; i < nrJoinClauses; ++i) {
                SQLite3Expression joinClause = this.generateExpression();
                SQLite3Schema.SQLite3Table table = Randomly.fromList(tables);
                tables.remove(table);
                SQLite3Expression.Join.JoinType joinType = Randomly.fromList(options);
                if (joinType == SQLite3Expression.Join.JoinType.NATURAL) {
                    joinClause = null;
                }
                SQLite3Expression.Join j = new SQLite3Expression.Join(table, joinClause, joinType);
                joinStatements.add(j);
            }
        }
        return joinStatements;
    }

    public SQLite3Expression generateOrderingTerm() {
        SQLite3Expression expr = this.generateExpression();
        if (Randomly.getBoolean()) {
            expr = new SQLite3Expression.SQLite3OrderingTerm(expr, SQLite3Expression.SQLite3OrderingTerm.Ordering.getRandomValue());
        }
        if (((SQLite3Options)this.globalState.getDbmsSpecificOptions()).testNullsFirstLast && Randomly.getBoolean()) {
            expr = new SQLite3Expression.SQLite3PostfixText(expr, Randomly.fromOptions(" NULLS FIRST", " NULLS LAST"), null){

                @Override
                public boolean omitBracketsWhenPrinting() {
                    return true;
                }
            };
        }
        return expr;
    }

    private SQLite3Expression getRandomLiteralValueInternal(Randomly r) {
        LiteralValueType randomLiteral = Randomly.fromOptions(LiteralValueType.values());
        switch (randomLiteral) {
            case INTEGER: {
                if (Randomly.getBoolean()) {
                    return SQLite3Constant.createIntConstant(r.getInteger(), Randomly.getBoolean());
                }
                return SQLite3Constant.createTextConstant(String.valueOf(r.getInteger()));
            }
            case NUMERIC: {
                return SQLite3Constant.createRealConstant(r.getDouble());
            }
            case STRING: {
                return SQLite3Constant.createTextConstant(r.getString());
            }
            case BLOB_LITERAL: {
                return SQLite3Constant.getRandomBinaryConstant(r);
            }
            case NULL: {
                return SQLite3Constant.createNullConstant();
            }
        }
        throw new AssertionError((Object)randomLiteral);
    }

    public SQLite3Expression generateExpression() {
        return this.getRandomExpression(0);
    }

    public List<SQLite3Expression> getRandomExpressions(int size) {
        ArrayList<SQLite3Expression> expressions = new ArrayList<SQLite3Expression>();
        for (int i = 0; i < size; ++i) {
            expressions.add(this.generateExpression());
        }
        return expressions;
    }

    public List<SQLite3Expression> getRandomExpressions(int size, int depth) {
        ArrayList<SQLite3Expression> expressions = new ArrayList<SQLite3Expression>();
        for (int i = 0; i < size; ++i) {
            expressions.add(this.getRandomExpression(depth));
        }
        return expressions;
    }

    public SQLite3Expression getRandomExpression(int depth) {
        if (this.allowAggreates && Randomly.getBoolean()) {
            return this.getAggregateFunction(depth + 1);
        }
        if (depth >= this.globalState.getOptions().getMaxExpressionDepth()) {
            if (Randomly.getBooleanWithRatherLowProbability() || this.columns.isEmpty()) {
                return SQLite3ExpressionGenerator.getRandomLiteralValue(this.globalState);
            }
            return this.getRandomColumn();
        }
        ArrayList<ExpressionType> list = new ArrayList<ExpressionType>(Arrays.asList(ExpressionType.values()));
        if (this.columns.isEmpty()) {
            list.remove((Object)ExpressionType.COLUMN_NAME);
        }
        if (!this.allowMatchClause) {
            list.remove((Object)ExpressionType.MATCH);
        }
        if (!this.allowAggregateFunctions) {
            list.remove((Object)ExpressionType.AGGREGATE_FUNCTION);
        }
        if (!this.allowSubqueries) {
            list.remove((Object)ExpressionType.RANDOM_QUERY);
        }
        if (!((SQLite3Options)this.globalState.getDbmsSpecificOptions()).testFunctions) {
            list.remove((Object)ExpressionType.FUNCTION);
        }
        if (!((SQLite3Options)this.globalState.getDbmsSpecificOptions()).testMatch) {
            list.remove((Object)ExpressionType.MATCH);
        }
        if (!((SQLite3Options)this.globalState.getDbmsSpecificOptions()).testIn) {
            list.remove((Object)ExpressionType.IN_OPERATOR);
        }
        ExpressionType randomExpressionType = Randomly.fromList(list);
        switch (randomExpressionType) {
            case AND_OR_CHAIN: {
                return this.getAndOrChain(depth + 1);
            }
            case LITERAL_VALUE: {
                return SQLite3ExpressionGenerator.getRandomLiteralValue(this.globalState);
            }
            case COLUMN_NAME: {
                return this.getRandomColumn();
            }
            case UNARY_OPERATOR: {
                return this.getRandomUnaryOperator(depth + 1);
            }
            case POSTFIX_UNARY_OPERATOR: {
                return this.getRandomPostfixUnaryOperator(depth + 1);
            }
            case BINARY_OPERATOR: {
                return this.getBinaryOperator(depth + 1);
            }
            case BINARY_COMPARISON_OPERATOR: {
                return this.getBinaryComparisonOperator(depth + 1);
            }
            case BETWEEN_OPERATOR: {
                return this.getBetweenOperator(depth + 1);
            }
            case CAST_EXPRESSION: {
                return this.getCastOperator(depth + 1);
            }
            case FUNCTION: {
                return this.getFunction(this.globalState, depth);
            }
            case IN_OPERATOR: {
                return this.getInOperator(depth + 1);
            }
            case COLLATE: {
                return new SQLite3Expression.CollateOperation(this.getRandomExpression(depth + 1), SQLite3Schema.SQLite3Column.SQLite3CollateSequence.random());
            }
            case CASE_OPERATOR: {
                return this.getCaseOperator(depth + 1);
            }
            case MATCH: {
                return this.getMatchClause(depth);
            }
            case AGGREGATE_FUNCTION: {
                return this.getAggregateFunction(depth);
            }
            case ROW_VALUE_COMPARISON: {
                return this.getRowValueComparison(depth + 1);
            }
            case RANDOM_QUERY: {
                return SQLite3RandomQuerySynthesizer.generate(this.globalState, 1);
            }
        }
        throw new AssertionError((Object)randomExpressionType);
    }

    private SQLite3Expression getAndOrChain(int depth) {
        int num = Randomly.smallNumber() + 2;
        SQLite3Expression expr = this.getRandomExpression(depth + 1);
        for (int i = 0; i < num; ++i) {
            SQLite3Expression.Sqlite3BinaryOperation.BinaryOperator operator = Randomly.fromOptions(SQLite3Expression.Sqlite3BinaryOperation.BinaryOperator.AND, SQLite3Expression.Sqlite3BinaryOperation.BinaryOperator.OR);
            expr = new SQLite3Expression.Sqlite3BinaryOperation(expr, this.getRandomExpression(depth + 1), operator);
        }
        return expr;
    }

    public SQLite3Expression getAggregateFunction(boolean asWindowFunction) {
        SQLite3Aggregate.SQLite3AggregateFunction random = SQLite3Aggregate.SQLite3AggregateFunction.getRandom();
        if (asWindowFunction) {
            while (random == SQLite3Aggregate.SQLite3AggregateFunction.MAX || random == SQLite3Aggregate.SQLite3AggregateFunction.MIN) {
                random = SQLite3Aggregate.SQLite3AggregateFunction.getRandom();
            }
        }
        return this.getAggregate(0, random);
    }

    private SQLite3Expression getAggregateFunction(int depth) {
        SQLite3Aggregate.SQLite3AggregateFunction random = SQLite3Aggregate.SQLite3AggregateFunction.getRandom();
        return this.getAggregate(depth, random);
    }

    private SQLite3Expression getAggregate(int depth, SQLite3Aggregate.SQLite3AggregateFunction random) {
        int nrArgs = 1;
        return new SQLite3Aggregate(this.getRandomExpressions(nrArgs, depth + 1), random);
    }

    private SQLite3Expression getRowValueComparison(int depth) {
        int size = Randomly.smallNumber() + 1;
        List<SQLite3Expression> left = this.getRandomExpressions(size, depth + 1);
        List<SQLite3Expression> right = this.getRandomExpressions(size, depth + 1);
        RowValueComparison randomOption = Randomly.fromOptions(RowValueComparison.STANDARD_COMPARISON, RowValueComparison.BETWEEN);
        switch (randomOption) {
            case STANDARD_COMPARISON: {
                return new SQLite3Expression.BinaryComparisonOperation(new SQLite3RowValueExpression(left), new SQLite3RowValueExpression(right), SQLite3Expression.BinaryComparisonOperation.BinaryComparisonOperator.getRandomRowValueOperator());
            }
            case BETWEEN: {
                return new SQLite3Expression.BetweenOperation(this.getRandomRowValue(depth + 1, size), Randomly.getBoolean(), new SQLite3RowValueExpression(left), new SQLite3RowValueExpression(right));
            }
        }
        throw new AssertionError((Object)randomOption);
    }

    private SQLite3RowValueExpression getRandomRowValue(int depth, int size) {
        return new SQLite3RowValueExpression(this.getRandomExpressions(size, depth + 1));
    }

    private SQLite3Expression getMatchClause(int depth) {
        SQLite3Expression left = this.getRandomExpression(depth + 1);
        SQLite3Expression right = Randomly.getBoolean() ? this.getRandomExpression(depth + 1) : SQLite3Constant.createTextConstant(SQLite3MatchStringGenerator.generateMatchString(this.r));
        return new SQLite3Expression.MatchOperation(left, right);
    }

    private SQLite3Expression getRandomColumn() {
        SQLite3Schema.SQLite3Column c = Randomly.fromList(this.columns);
        return new SQLite3Expression.SQLite3ColumnName(c, this.rw == null ? null : (SQLite3Constant)this.rw.getValues().get(c));
    }

    private SQLite3Expression getFunction(SQLite3GlobalState globalState, int depth) {
        if (this.tryToGenerateKnownResult || Randomly.getBoolean()) {
            return this.getComputableFunction(depth + 1);
        }
        AnyFunction randomFunction = this.deterministicOnly ? AnyFunction.getRandomDeterministic(globalState) : AnyFunction.getRandom(globalState);
        int nrArgs = randomFunction.getMinNrArgs();
        if (randomFunction.isVariadic()) {
            nrArgs += Randomly.smallNumber();
        }
        List<SQLite3Expression> expressions = randomFunction.generateArguments(nrArgs, depth + 1, this);
        if (randomFunction == AnyFunction.LIKELIHOOD) {
            SQLite3Constant lastArg = SQLite3Constant.createRealConstant(Randomly.getPercentage());
            expressions.remove(expressions.size() - 1);
            expressions.add(lastArg);
        }
        return new SQLite3Expression.Function(randomFunction.toString(), expressions.toArray(new SQLite3Expression[0]));
    }

    protected SQLite3Expression getRandomSingleCharString() {
        String s;
        while ((s = this.r.getString()).isEmpty()) {
        }
        return new SQLite3Constant.SQLite3TextConstant(String.valueOf(s.charAt(0)));
    }

    private SQLite3Expression getCaseOperator(int depth) {
        int nrCaseExpressions = 1 + Randomly.smallNumber();
        SQLite3Case.CasePair[] pairs = new SQLite3Case.CasePair[nrCaseExpressions];
        for (int i = 0; i < pairs.length; ++i) {
            SQLite3Case.CasePair pair;
            SQLite3Expression whenExpr = this.getRandomExpression(depth + 1);
            SQLite3Expression thenExpr = this.getRandomExpression(depth + 1);
            pairs[i] = pair = new SQLite3Case.CasePair(whenExpr, thenExpr);
        }
        SQLite3Expression elseExpr = Randomly.getBoolean() ? this.getRandomExpression(depth + 1) : null;
        if (Randomly.getBoolean()) {
            return new SQLite3Case.SQLite3CaseWithoutBaseExpression(pairs, elseExpr);
        }
        SQLite3Expression baseExpr = this.getRandomExpression(depth + 1);
        return new SQLite3Case.SQLite3CaseWithBaseExpression(baseExpr, pairs, elseExpr);
    }

    private SQLite3Expression getCastOperator(int depth) {
        SQLite3Expression expr = this.getRandomExpression(depth + 1);
        SQLite3Expression.TypeLiteral type = new SQLite3Expression.TypeLiteral(Randomly.fromOptions(SQLite3Expression.TypeLiteral.Type.values()));
        return new SQLite3Expression.Cast(type, expr);
    }

    private SQLite3Expression getComputableFunction(int depth) {
        SQLite3Function.ComputableFunction func = SQLite3Function.ComputableFunction.getRandomFunction();
        int nrArgs = func.getNrArgs();
        if (func.isVariadic()) {
            nrArgs += Randomly.smallNumber();
        }
        SQLite3Expression[] args = new SQLite3Expression[nrArgs];
        for (int i = 0; i < args.length; ++i) {
            args[i] = this.getRandomExpression(depth + 1);
            if (i != 0 || !Randomly.getBoolean()) continue;
            args[i] = new SQLite3Expression.SQLite3Distinct(args[i]);
        }
        if (func == SQLite3Function.ComputableFunction.LIKELIHOOD) {
            SQLite3Constant lastArg = SQLite3Constant.createRealConstant(Randomly.getPercentage());
            args[args.length - 1] = lastArg;
        }
        return new SQLite3Function(func, args);
    }

    private SQLite3Expression getBetweenOperator(int depth) {
        boolean tr = Randomly.getBoolean();
        SQLite3Expression expr = this.getRandomExpression(depth + 1);
        SQLite3Expression left = this.getRandomExpression(depth + 1);
        SQLite3Expression right = this.getRandomExpression(depth + 1);
        return new SQLite3Expression.BetweenOperation(expr, tr, left, right);
    }

    private SQLite3Expression getBinaryOperator(int depth) {
        SQLite3Expression leftExpression = this.getRandomExpression(depth + 1);
        SQLite3Expression.Sqlite3BinaryOperation.BinaryOperator operator = SQLite3Expression.Sqlite3BinaryOperation.BinaryOperator.getRandomOperator();
        SQLite3Expression rightExpression = this.getRandomExpression(depth + 1);
        return new SQLite3Expression.Sqlite3BinaryOperation(leftExpression, rightExpression, operator);
    }

    private SQLite3Expression getInOperator(int depth) {
        SQLite3Expression leftExpression = this.getRandomExpression(depth + 1);
        ArrayList<SQLite3Expression> right = new ArrayList<SQLite3Expression>();
        for (int i = 0; i < Randomly.smallNumber(); ++i) {
            right.add(this.getRandomExpression(depth + 1));
        }
        return new SQLite3Expression.InOperation(leftExpression, right);
    }

    private SQLite3Expression getBinaryComparisonOperator(int depth) {
        SQLite3Expression leftExpression = this.getRandomExpression(depth + 1);
        SQLite3Expression.BinaryComparisonOperation.BinaryComparisonOperator operator = SQLite3Expression.BinaryComparisonOperation.BinaryComparisonOperator.getRandomOperator();
        SQLite3Expression rightExpression = this.getRandomExpression(depth + 1);
        return new SQLite3Expression.BinaryComparisonOperation(leftExpression, rightExpression, operator);
    }

    private SQLite3Expression getRandomPostfixUnaryOperator(int depth) {
        SQLite3Expression subExpression = this.getRandomExpression(depth + 1);
        SQLite3Expression.SQLite3PostfixUnaryOperation.PostfixUnaryOperator operator = SQLite3Expression.SQLite3PostfixUnaryOperation.PostfixUnaryOperator.getRandomOperator();
        return new SQLite3Expression.SQLite3PostfixUnaryOperation(operator, subExpression);
    }

    public SQLite3Expression getRandomUnaryOperator(int depth) {
        SQLite3Expression subExpression = this.getRandomExpression(depth + 1);
        SQLite3UnaryOperation.UnaryOperator unaryOperation = Randomly.fromOptions(SQLite3UnaryOperation.UnaryOperator.values());
        return new SQLite3UnaryOperation(unaryOperation, subExpression);
    }

    public SQLite3Expression getHavingClause() {
        this.allowAggreates = true;
        return this.generateExpression();
    }

    @Override
    public SQLite3Expression generatePredicate() {
        return this.generateExpression();
    }

    @Override
    public SQLite3Expression negatePredicate(SQLite3Expression predicate) {
        return new SQLite3UnaryOperation(SQLite3UnaryOperation.UnaryOperator.NOT, predicate);
    }

    @Override
    public SQLite3Expression isNull(SQLite3Expression expr) {
        return new SQLite3Expression.SQLite3PostfixUnaryOperation(SQLite3Expression.SQLite3PostfixUnaryOperation.PostfixUnaryOperator.ISNULL, expr);
    }

    public SQLite3Expression generateResultKnownExpression() {
        SQLite3Expression expr;
        while ((expr = this.generateExpression()).getExpectedValue() == null) {
        }
        return expr;
    }

    public SQLite3ExpressionGenerator setTablesAndColumns(AbstractTables<SQLite3Schema.SQLite3Table, SQLite3Schema.SQLite3Column> targetTables) {
        SQLite3ExpressionGenerator gen = new SQLite3ExpressionGenerator(this);
        gen.targetTables = targetTables.getTables();
        gen.columns = targetTables.getColumns();
        return gen;
    }

    @Override
    public SQLite3Expression generateBooleanExpression() {
        return this.generateExpression();
    }

    @Override
    public SQLite3Select generateSelect() {
        return new SQLite3Select();
    }

    @Override
    public List<SQLite3Expression.Join> getRandomJoinClauses() {
        return this.getRandomJoinClauses(this.targetTables);
    }

    @Override
    public List<SQLite3Expression> getTableRefs() {
        ArrayList<SQLite3Expression> tableRefs = new ArrayList<SQLite3Expression>();
        for (SQLite3Schema.SQLite3Table t : this.targetTables) {
            SQLite3Expression.SQLite3TableReference tableRef = Randomly.getBooleanWithSmallProbability() && !((SQLite3Schema)this.globalState.getSchema()).getIndexNames().isEmpty() ? new SQLite3Expression.SQLite3TableReference(((SQLite3Schema)this.globalState.getSchema()).getRandomIndexOrBailout(), t) : new SQLite3Expression.SQLite3TableReference(t);
            tableRefs.add(tableRef);
        }
        return tableRefs;
    }

    @Override
    public List<SQLite3Expression> generateFetchColumns(boolean shouldCreateDummy) {
        List<SQLite3Expression> columns = new ArrayList<SQLite3Expression>();
        if (shouldCreateDummy && Randomly.getBoolean()) {
            columns.add(new SQLite3Expression.SQLite3ColumnName(SQLite3Schema.SQLite3Column.createDummy("*"), null));
        } else {
            columns = Randomly.nonEmptySubset(this.columns).stream().map(c -> new SQLite3Expression.SQLite3ColumnName((SQLite3Schema.SQLite3Column)c, null)).collect(Collectors.toList());
        }
        return columns;
    }

    @Override
    public String generateOptimizedQueryString(SQLite3Select select, SQLite3Expression whereCondition, boolean shouldUseAggregate) {
        if (Randomly.getBoolean()) {
            select.setOrderByClauses(this.generateOrderBys());
        }
        if (shouldUseAggregate) {
            select.setFetchColumns(Arrays.asList(new SQLite3Aggregate(Collections.emptyList(), SQLite3Aggregate.SQLite3AggregateFunction.COUNT_ALL)));
        } else {
            SQLite3Expression.SQLite3ColumnName aggr = new SQLite3Expression.SQLite3ColumnName(SQLite3Schema.SQLite3Column.createDummy("*"), null);
            select.setFetchColumns(Arrays.asList(aggr));
        }
        select.setWhereClause(whereCondition);
        return select.asString();
    }

    @Override
    public String generateUnoptimizedQueryString(SQLite3Select select, SQLite3Expression whereCondition) {
        SQLite3Expression.SQLite3PostfixUnaryOperation isTrue = new SQLite3Expression.SQLite3PostfixUnaryOperation(SQLite3Expression.SQLite3PostfixUnaryOperation.PostfixUnaryOperator.IS_TRUE, whereCondition);
        SQLite3Expression.SQLite3PostfixText asText = new SQLite3Expression.SQLite3PostfixText(isTrue, " as count", null);
        select.setFetchColumns(Arrays.asList(asText));
        select.setWhereClause((SQLite3Expression)null);
        return "SELECT SUM(count) FROM (" + select.asString() + ")";
    }

    private static enum AnyFunction {
        ABS("ABS", 1, new Attribute[0]),
        CHANGES("CHANGES", 0, Attribute.NONDETERMINISTIC),
        CHAR("CHAR", 1, Attribute.VARIADIC),
        COALESCE("COALESCE", 2, Attribute.VARIADIC),
        GLOB("GLOB", 2, new Attribute[0]),
        HEX("HEX", 1, new Attribute[0]),
        IFNULL("IFNULL", 2, new Attribute[0]),
        INSTR("INSTR", 2, new Attribute[0]),
        LAST_INSERT_ROWID("LAST_INSERT_ROWID", 0, Attribute.NONDETERMINISTIC),
        LENGTH("LENGTH", 1, new Attribute[0]),
        LIKE("LIKE", 2, new Attribute[0]),
        LIKE2("LIKE", 3, new Attribute[0]){

            @Override
            List<SQLite3Expression> generateArguments(int nrArgs, int depth, SQLite3ExpressionGenerator gen) {
                List<SQLite3Expression> args = super.generateArguments(nrArgs, depth, gen);
                args.set(2, gen.getRandomSingleCharString());
                return args;
            }
        }
        ,
        LIKELIHOOD("LIKELIHOOD", 2, new Attribute[0]),
        LIKELY("LIKELY", 1, new Attribute[0]),
        LOAD_EXTENSION("load_extension", 1, Attribute.NONDETERMINISTIC),
        LOAD_EXTENSION2("load_extension", 2, Attribute.NONDETERMINISTIC),
        LOWER("LOWER", 1, new Attribute[0]),
        LTRIM1("LTRIM", 1, new Attribute[0]),
        LTRIM2("LTRIM", 2, new Attribute[0]),
        MAX("MAX", 2, Attribute.VARIADIC),
        MIN("MIN", 2, Attribute.VARIADIC),
        NULLIF("NULLIF", 2, new Attribute[0]),
        PRINTF("PRINTF", 1, Attribute.VARIADIC),
        QUOTE("QUOTE", 1, new Attribute[0]),
        ROUND("ROUND", 2, new Attribute[0]),
        RTRIM("RTRIM", 1, new Attribute[0]),
        SOUNDEX("soundex", 1, new Attribute[0]),
        SQLITE_COMPILEOPTION_GET("SQLITE_COMPILEOPTION_GET", 1, Attribute.NONDETERMINISTIC),
        SQLITE_COMPILEOPTION_USED("SQLITE_COMPILEOPTION_USED", 1, Attribute.NONDETERMINISTIC),
        SQLITE_SOURCE_ID("SQLITE_SOURCE_ID", 0, Attribute.NONDETERMINISTIC),
        SQLITE_VERSION("SQLITE_VERSION", 0, Attribute.NONDETERMINISTIC),
        SUBSTR("SUBSTR", 2, new Attribute[0]),
        TOTAL_CHANGES("TOTAL_CHANGES", 0, Attribute.NONDETERMINISTIC),
        TRIM("TRIM", 1, new Attribute[0]),
        TYPEOF("TYPEOF", 1, new Attribute[0]),
        UNICODE("UNICODE", 1, new Attribute[0]),
        UNLIKELY("UNLIKELY", 1, new Attribute[0]),
        UPPER("UPPER", 1, new Attribute[0]),
        DATE("DATE", 3, Attribute.VARIADIC),
        TIME("TIME", 3, Attribute.VARIADIC),
        DATETIME("DATETIME", 3, Attribute.VARIADIC),
        JULIANDAY("JULIANDAY", 3, Attribute.VARIADIC),
        STRFTIME("STRFTIME", 3, Attribute.VARIADIC),
        JSON("json", 1, new Attribute[0]),
        JSON_ARRAY("json_array", 2, Attribute.VARIADIC),
        JSON_ARRAY_LENGTH("json_array_length", 1, new Attribute[0]),
        JSON_ARRAY_LENGTH2("json_array_length", 2, new Attribute[0]),
        JSON_EXTRACT("json_extract", 2, Attribute.VARIADIC),
        JSON_INSERT("json_insert", 3, Attribute.VARIADIC),
        JSON_OBJECT("json_object", 2, Attribute.VARIADIC),
        JSON_PATCH("json_patch", 2, new Attribute[0]),
        JSON_REMOVE("json_remove", 2, Attribute.VARIADIC),
        JSON_TYPE("json_type", 1, new Attribute[0]),
        JSON_VALID("json_valid", 1, new Attribute[0]),
        JSON_QUOTE("json_quote", 1, new Attribute[0]),
        RTREENODE("rtreenode", 2, new Attribute[0]),
        HIGHLIGHT("highlight", 4, new Attribute[0]);

        private int minNrArgs;
        private boolean variadic;
        private boolean deterministic;
        private String name;

        private AnyFunction(String name, int minNrArgs, Attribute ... attributes) {
            this.name = name;
            List<Attribute> attrs = Arrays.asList(attributes);
            this.minNrArgs = minNrArgs;
            this.variadic = attrs.contains((Object)Attribute.VARIADIC);
            this.deterministic = !attrs.contains((Object)Attribute.NONDETERMINISTIC);
        }

        public boolean isVariadic() {
            return this.variadic;
        }

        public int getMinNrArgs() {
            return this.minNrArgs;
        }

        static AnyFunction getRandom(SQLite3GlobalState globalState) {
            return Randomly.fromList(AnyFunction.getAllFunctions(globalState));
        }

        private static List<AnyFunction> getAllFunctions(SQLite3GlobalState globalState) {
            boolean removed;
            ArrayList<AnyFunction> functions = new ArrayList<AnyFunction>(Arrays.asList(AnyFunction.values()));
            if (!((SQLite3Options)globalState.getDbmsSpecificOptions()).testSoundex && !(removed = functions.removeIf(f -> f.name.equals("soundex")))) {
                throw new IllegalStateException();
            }
            return functions;
        }

        static AnyFunction getRandomDeterministic(SQLite3GlobalState globalState) {
            return (AnyFunction)((Object)Randomly.fromList(AnyFunction.getAllFunctions(globalState).stream().filter(f -> f.deterministic).collect(Collectors.toList())));
        }

        public String toString() {
            return this.name;
        }

        List<SQLite3Expression> generateArguments(int nrArgs, int depth, SQLite3ExpressionGenerator gen) {
            ArrayList<SQLite3Expression> expressions = new ArrayList<SQLite3Expression>();
            for (int i = 0; i < nrArgs; ++i) {
                expressions.add(gen.getRandomExpression(depth + 1));
            }
            return expressions;
        }
    }

    static enum Attribute {
        VARIADIC,
        NONDETERMINISTIC;

    }

    private static enum RowValueComparison {
        STANDARD_COMPARISON,
        BETWEEN,
        IN;

    }

    static enum ExpressionType {
        RANDOM_QUERY,
        COLUMN_NAME,
        LITERAL_VALUE,
        UNARY_OPERATOR,
        POSTFIX_UNARY_OPERATOR,
        BINARY_OPERATOR,
        BETWEEN_OPERATOR,
        CAST_EXPRESSION,
        BINARY_COMPARISON_OPERATOR,
        FUNCTION,
        IN_OPERATOR,
        COLLATE,
        CASE_OPERATOR,
        MATCH,
        AGGREGATE_FUNCTION,
        ROW_VALUE_COMPARISON,
        AND_OR_CHAIN;

    }

    private static enum LiteralValueType {
        INTEGER,
        NUMERIC,
        STRING,
        BLOB_LITERAL,
        NULL;

    }
}

