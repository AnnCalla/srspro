/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.gen;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.common.gen.ExpressionGenerator;
import sqlancer.postgres.PostgresCompoundDataType;
import sqlancer.postgres.PostgresGlobalState;
import sqlancer.postgres.PostgresOptions;
import sqlancer.postgres.PostgresProvider;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.ast.PostgresAggregate;
import sqlancer.postgres.ast.PostgresBetweenOperation;
import sqlancer.postgres.ast.PostgresBinaryArithmeticOperation;
import sqlancer.postgres.ast.PostgresBinaryBitOperation;
import sqlancer.postgres.ast.PostgresBinaryComparisonOperation;
import sqlancer.postgres.ast.PostgresBinaryLogicalOperation;
import sqlancer.postgres.ast.PostgresBinaryRangeOperation;
import sqlancer.postgres.ast.PostgresCastOperation;
import sqlancer.postgres.ast.PostgresCollate;
import sqlancer.postgres.ast.PostgresColumnValue;
import sqlancer.postgres.ast.PostgresConcatOperation;
import sqlancer.postgres.ast.PostgresConstant;
import sqlancer.postgres.ast.PostgresExpression;
import sqlancer.postgres.ast.PostgresFunction;
import sqlancer.postgres.ast.PostgresFunctionWithUnknownResult;
import sqlancer.postgres.ast.PostgresInOperation;
import sqlancer.postgres.ast.PostgresLikeOperation;
import sqlancer.postgres.ast.PostgresOrderByTerm;
import sqlancer.postgres.ast.PostgresPOSIXRegularExpression;
import sqlancer.postgres.ast.PostgresPostfixOperation;
import sqlancer.postgres.ast.PostgresPrefixOperation;
import sqlancer.postgres.ast.PostgresSimilarTo;

public class PostgresExpressionGenerator
implements ExpressionGenerator<PostgresExpression> {
    private final int maxDepth;
    private final Randomly r;
    private List<PostgresSchema.PostgresColumn> columns;
    private PostgresSchema.PostgresRowValue rw;
    private boolean expectedResult;
    private PostgresGlobalState globalState;
    private boolean allowAggregateFunctions;
    private final Map<String, Character> functionsAndTypes;
    private final List<Character> allowedFunctionTypes;

    public PostgresExpressionGenerator(PostgresGlobalState globalState) {
        this.r = globalState.getRandomly();
        this.maxDepth = globalState.getOptions().getMaxExpressionDepth();
        this.globalState = globalState;
        this.functionsAndTypes = globalState.getFunctionsAndTypes();
        this.allowedFunctionTypes = globalState.getAllowedFunctionTypes();
    }

    public PostgresExpressionGenerator setColumns(List<PostgresSchema.PostgresColumn> columns) {
        this.columns = columns;
        return this;
    }

    public PostgresExpressionGenerator setRowValue(PostgresSchema.PostgresRowValue rw) {
        this.rw = rw;
        return this;
    }

    public PostgresExpression generateExpression(int depth) {
        return this.generateExpression(depth, PostgresSchema.PostgresDataType.getRandomType());
    }

    public List<PostgresExpression> generateOrderBy() {
        ArrayList<PostgresExpression> orderBys = new ArrayList<PostgresExpression>();
        for (int i = 0; i < Randomly.smallNumber(); ++i) {
            orderBys.add(new PostgresOrderByTerm(PostgresColumnValue.create(Randomly.fromList(this.columns), null), PostgresOrderByTerm.PostgresOrder.getRandomOrder()));
        }
        return orderBys;
    }

    private PostgresExpression generateFunctionWithUnknownResult(int depth, PostgresSchema.PostgresDataType type) {
        List<PostgresFunctionWithUnknownResult> supportedFunctions = PostgresFunctionWithUnknownResult.getSupportedFunctions(type);
        if ((supportedFunctions = supportedFunctions.stream().filter(f -> this.allowedFunctionTypes.contains(this.functionsAndTypes.get(f.getName()))).collect(Collectors.toList())).isEmpty()) {
            throw new IgnoreMeException();
        }
        PostgresFunctionWithUnknownResult randomFunction = Randomly.fromList(supportedFunctions);
        return new PostgresFunction(randomFunction, type, randomFunction.getArguments(type, this, depth + 1));
    }

    private PostgresExpression generateFunctionWithKnownResult(int depth, PostgresSchema.PostgresDataType type) {
        List<PostgresFunction.PostgresFunctionWithResult> functions = Stream.of(PostgresFunction.PostgresFunctionWithResult.values()).filter(f -> f.supportsReturnType(type)).collect(Collectors.toList());
        if ((functions = functions.stream().filter(f -> this.allowedFunctionTypes.contains(this.functionsAndTypes.get(f.getName()))).collect(Collectors.toList())).isEmpty()) {
            throw new IgnoreMeException();
        }
        PostgresFunction.PostgresFunctionWithResult randomFunction = (PostgresFunction.PostgresFunctionWithResult)((Object)Randomly.fromList(functions));
        int nrArgs = randomFunction.getNrArgs();
        if (randomFunction.isVariadic()) {
            nrArgs += Randomly.smallNumber();
        }
        PostgresSchema.PostgresDataType[] argTypes = randomFunction.getInputTypesForReturnType(type, nrArgs);
        PostgresExpression[] args = new PostgresExpression[nrArgs];
        do {
            for (int i = 0; i < args.length; ++i) {
                args[i] = this.generateExpression(depth + 1, argTypes[i]);
            }
        } while (!randomFunction.checkArguments(args));
        return new PostgresFunction(randomFunction, type, args);
    }

    private PostgresExpression generateBooleanExpression(int depth) {
        ArrayList<BooleanExpression> validOptions = new ArrayList<BooleanExpression>(Arrays.asList(BooleanExpression.values()));
        if (PostgresProvider.generateOnlyKnown) {
            validOptions.remove((Object)BooleanExpression.SIMILAR_TO);
            validOptions.remove((Object)BooleanExpression.POSIX_REGEX);
            validOptions.remove((Object)BooleanExpression.BINARY_RANGE_COMPARISON);
        }
        BooleanExpression option = Randomly.fromList(validOptions);
        switch (option) {
            case POSTFIX_OPERATOR: {
                PostgresPostfixOperation.PostfixOperator random = PostgresPostfixOperation.PostfixOperator.getRandom();
                return PostgresPostfixOperation.create(this.generateExpression(depth + 1, Randomly.fromOptions(random.getInputDataTypes())), random);
            }
            case IN_OPERATION: {
                return this.inOperation(depth + 1);
            }
            case NOT: {
                return new PostgresPrefixOperation(this.generateExpression(depth + 1, PostgresSchema.PostgresDataType.BOOLEAN), PostgresPrefixOperation.PrefixOperator.NOT);
            }
            case BINARY_LOGICAL_OPERATOR: {
                PostgresExpression first = this.generateExpression(depth + 1, PostgresSchema.PostgresDataType.BOOLEAN);
                int nr = Randomly.smallNumber() + 1;
                for (int i = 0; i < nr; ++i) {
                    first = new PostgresBinaryLogicalOperation(first, this.generateExpression(depth + 1, PostgresSchema.PostgresDataType.BOOLEAN), PostgresBinaryLogicalOperation.BinaryLogicalOperator.getRandom());
                }
                return first;
            }
            case BINARY_COMPARISON: {
                PostgresSchema.PostgresDataType dataType = this.getMeaningfulType();
                return this.generateComparison(depth, dataType);
            }
            case CAST: {
                return new PostgresCastOperation(this.generateExpression(depth + 1), PostgresExpressionGenerator.getCompoundDataType(PostgresSchema.PostgresDataType.BOOLEAN));
            }
            case FUNCTION: {
                return this.generateFunction(depth + 1, PostgresSchema.PostgresDataType.BOOLEAN);
            }
            case LIKE: {
                return new PostgresLikeOperation(this.generateExpression(depth + 1, PostgresSchema.PostgresDataType.TEXT), this.generateExpression(depth + 1, PostgresSchema.PostgresDataType.TEXT));
            }
            case BETWEEN: {
                PostgresSchema.PostgresDataType type = this.getMeaningfulType();
                return new PostgresBetweenOperation(this.generateExpression(depth + 1, type), this.generateExpression(depth + 1, type), this.generateExpression(depth + 1, type), Randomly.getBoolean());
            }
            case SIMILAR_TO: {
                assert (!this.expectedResult);
                return new PostgresSimilarTo(this.generateExpression(depth + 1, PostgresSchema.PostgresDataType.TEXT), this.generateExpression(depth + 1, PostgresSchema.PostgresDataType.TEXT), null);
            }
            case POSIX_REGEX: {
                assert (!this.expectedResult);
                return new PostgresPOSIXRegularExpression(this.generateExpression(depth + 1, PostgresSchema.PostgresDataType.TEXT), this.generateExpression(depth + 1, PostgresSchema.PostgresDataType.TEXT), PostgresPOSIXRegularExpression.POSIXRegex.getRandom());
            }
            case BINARY_RANGE_COMPARISON: {
                return new PostgresBinaryRangeOperation(PostgresBinaryRangeOperation.PostgresBinaryRangeComparisonOperator.getRandom(), this.generateExpression(depth + 1, PostgresSchema.PostgresDataType.RANGE), this.generateExpression(depth + 1, PostgresSchema.PostgresDataType.RANGE));
            }
        }
        throw new AssertionError();
    }

    private PostgresSchema.PostgresDataType getMeaningfulType() {
        if (Randomly.getBooleanWithSmallProbability() || this.columns == null || this.columns.isEmpty()) {
            return PostgresSchema.PostgresDataType.getRandomType();
        }
        return (PostgresSchema.PostgresDataType)((Object)Randomly.fromList(this.columns).getType());
    }

    private PostgresExpression generateFunction(int depth, PostgresSchema.PostgresDataType type) {
        if (PostgresProvider.generateOnlyKnown || Randomly.getBoolean()) {
            return this.generateFunctionWithKnownResult(depth, type);
        }
        return this.generateFunctionWithUnknownResult(depth, type);
    }

    private PostgresExpression generateComparison(int depth, PostgresSchema.PostgresDataType dataType) {
        PostgresExpression leftExpr = this.generateExpression(depth + 1, dataType);
        PostgresExpression rightExpr = this.generateExpression(depth + 1, dataType);
        return this.getComparison(leftExpr, rightExpr);
    }

    private PostgresExpression getComparison(PostgresExpression leftExpr, PostgresExpression rightExpr) {
        PostgresBinaryComparisonOperation op = new PostgresBinaryComparisonOperation(leftExpr, rightExpr, PostgresBinaryComparisonOperation.PostgresBinaryComparisonOperator.getRandom());
        if (PostgresProvider.generateOnlyKnown && ((PostgresExpression)op.getLeft()).getExpressionType() == PostgresSchema.PostgresDataType.TEXT && ((PostgresExpression)op.getRight()).getExpressionType() == PostgresSchema.PostgresDataType.TEXT) {
            return new PostgresCollate(op, "C");
        }
        return op;
    }

    private PostgresExpression inOperation(int depth) {
        PostgresSchema.PostgresDataType type = PostgresSchema.PostgresDataType.getRandomType();
        PostgresExpression leftExpr = this.generateExpression(depth + 1, type);
        ArrayList<PostgresExpression> rightExpr = new ArrayList<PostgresExpression>();
        for (int i = 0; i < Randomly.smallNumber() + 1; ++i) {
            rightExpr.add(this.generateExpression(depth + 1, type));
        }
        return new PostgresInOperation(leftExpr, rightExpr, Randomly.getBoolean());
    }

    public static PostgresExpression generateExpression(PostgresGlobalState globalState, PostgresSchema.PostgresDataType type) {
        return new PostgresExpressionGenerator(globalState).generateExpression(0, type);
    }

    public PostgresExpression generateExpression(int depth, PostgresSchema.PostgresDataType originalType) {
        PostgresSchema.PostgresDataType dataType = originalType;
        if (dataType == PostgresSchema.PostgresDataType.REAL && Randomly.getBoolean()) {
            dataType = Randomly.fromOptions(PostgresSchema.PostgresDataType.INT, PostgresSchema.PostgresDataType.FLOAT);
        }
        if (dataType == PostgresSchema.PostgresDataType.FLOAT && Randomly.getBoolean()) {
            dataType = PostgresSchema.PostgresDataType.INT;
        }
        if (!this.filterColumns(dataType).isEmpty() && Randomly.getBoolean()) {
            return this.potentiallyWrapInCollate(dataType, this.createColumnOfType(dataType));
        }
        PostgresExpression exprInternal = this.generateExpressionInternal(depth, dataType);
        return this.potentiallyWrapInCollate(dataType, exprInternal);
    }

    private PostgresExpression potentiallyWrapInCollate(PostgresSchema.PostgresDataType dataType, PostgresExpression exprInternal) {
        if (dataType == PostgresSchema.PostgresDataType.TEXT && PostgresProvider.generateOnlyKnown) {
            return new PostgresCollate(exprInternal, "C");
        }
        return exprInternal;
    }

    private PostgresExpression generateExpressionInternal(int depth, PostgresSchema.PostgresDataType dataType) throws AssertionError {
        if (this.allowAggregateFunctions && Randomly.getBoolean()) {
            this.allowAggregateFunctions = false;
            return this.getAggregate(dataType);
        }
        if (Randomly.getBooleanWithRatherLowProbability() || depth > this.maxDepth) {
            if (Randomly.getBoolean() || depth > this.maxDepth) {
                if (Randomly.getBooleanWithRatherLowProbability()) {
                    return PostgresExpressionGenerator.generateConstant(this.r, dataType);
                }
                if (this.filterColumns(dataType).isEmpty()) {
                    return PostgresExpressionGenerator.generateConstant(this.r, dataType);
                }
                return this.createColumnOfType(dataType);
            }
            if (Randomly.getBoolean()) {
                return new PostgresCastOperation(this.generateExpression(depth + 1), PostgresExpressionGenerator.getCompoundDataType(dataType));
            }
            return this.generateFunctionWithUnknownResult(depth, dataType);
        }
        switch (dataType) {
            case BOOLEAN: {
                return this.generateBooleanExpression(depth);
            }
            case INT: {
                return this.generateIntExpression(depth);
            }
            case TEXT: {
                return this.generateTextExpression(depth);
            }
            case DECIMAL: 
            case REAL: 
            case FLOAT: 
            case MONEY: 
            case INET: {
                return PostgresExpressionGenerator.generateConstant(this.r, dataType);
            }
            case BIT: {
                return this.generateBitExpression(depth);
            }
            case RANGE: {
                return this.generateRangeExpression(depth);
            }
        }
        throw new AssertionError((Object)dataType);
    }

    private static PostgresCompoundDataType getCompoundDataType(PostgresSchema.PostgresDataType type) {
        switch (type) {
            case BOOLEAN: 
            case INT: 
            case DECIMAL: 
            case REAL: 
            case FLOAT: 
            case MONEY: 
            case INET: 
            case RANGE: {
                return PostgresCompoundDataType.create(type);
            }
            case TEXT: 
            case BIT: {
                if (Randomly.getBoolean() || PostgresProvider.generateOnlyKnown) {
                    return PostgresCompoundDataType.create(type);
                }
                return PostgresCompoundDataType.create(type, (int)Randomly.getNotCachedInteger(1, 1000));
            }
        }
        throw new AssertionError((Object)type);
    }

    private PostgresExpression generateRangeExpression(int depth) {
        ArrayList<RangeExpression> validOptions = new ArrayList<RangeExpression>(Arrays.asList(RangeExpression.values()));
        RangeExpression option = Randomly.fromList(validOptions);
        switch (option) {
            case BINARY_OP: {
                return new PostgresBinaryRangeOperation(PostgresBinaryRangeOperation.PostgresBinaryRangeOperator.getRandom(), this.generateExpression(depth + 1, PostgresSchema.PostgresDataType.RANGE), this.generateExpression(depth + 1, PostgresSchema.PostgresDataType.RANGE));
            }
        }
        throw new AssertionError((Object)option);
    }

    private PostgresExpression generateTextExpression(int depth) {
        ArrayList<TextExpression> validOptions = new ArrayList<TextExpression>(Arrays.asList(TextExpression.values()));
        if (this.expectedResult) {
            validOptions.remove((Object)TextExpression.COLLATE);
        }
        if (!((PostgresOptions)this.globalState.getDbmsSpecificOptions()).testCollations) {
            validOptions.remove((Object)TextExpression.COLLATE);
        }
        TextExpression option = Randomly.fromList(validOptions);
        switch (option) {
            case CAST: {
                return new PostgresCastOperation(this.generateExpression(depth + 1), PostgresExpressionGenerator.getCompoundDataType(PostgresSchema.PostgresDataType.TEXT));
            }
            case FUNCTION: {
                return this.generateFunction(depth + 1, PostgresSchema.PostgresDataType.TEXT);
            }
            case CONCAT: {
                return this.generateConcat(depth);
            }
            case COLLATE: {
                assert (!this.expectedResult);
                return new PostgresCollate(this.generateExpression(depth + 1, PostgresSchema.PostgresDataType.TEXT), this.globalState == null ? Randomly.fromOptions("C", "POSIX", "de_CH.utf8", "es_CR.utf8") : this.globalState.getRandomCollate());
            }
        }
        throw new AssertionError();
    }

    private PostgresExpression generateConcat(int depth) {
        PostgresExpression left = this.generateExpression(depth + 1, PostgresSchema.PostgresDataType.TEXT);
        PostgresExpression right = this.generateExpression(depth + 1);
        return new PostgresConcatOperation(left, right);
    }

    private PostgresExpression generateBitExpression(int depth) {
        BitExpression option = Randomly.fromOptions(BitExpression.values());
        switch (option) {
            case BINARY_OPERATION: {
                return new PostgresBinaryBitOperation(PostgresBinaryBitOperation.PostgresBinaryBitOperator.getRandom(), this.generateExpression(depth + 1, PostgresSchema.PostgresDataType.BIT), this.generateExpression(depth + 1, PostgresSchema.PostgresDataType.BIT));
            }
        }
        throw new AssertionError();
    }

    private PostgresExpression generateIntExpression(int depth) {
        IntExpression option = Randomly.fromOptions(IntExpression.values());
        switch (option) {
            case CAST: {
                return new PostgresCastOperation(this.generateExpression(depth + 1), PostgresExpressionGenerator.getCompoundDataType(PostgresSchema.PostgresDataType.INT));
            }
            case UNARY_OPERATION: {
                PostgresExpression intExpression = this.generateExpression(depth + 1, PostgresSchema.PostgresDataType.INT);
                return new PostgresPrefixOperation(intExpression, Randomly.getBoolean() ? PostgresPrefixOperation.PrefixOperator.UNARY_PLUS : PostgresPrefixOperation.PrefixOperator.UNARY_MINUS);
            }
            case FUNCTION: {
                return this.generateFunction(depth + 1, PostgresSchema.PostgresDataType.INT);
            }
            case BINARY_ARITHMETIC_EXPRESSION: {
                return new PostgresBinaryArithmeticOperation(this.generateExpression(depth + 1, PostgresSchema.PostgresDataType.INT), this.generateExpression(depth + 1, PostgresSchema.PostgresDataType.INT), PostgresBinaryArithmeticOperation.PostgresBinaryOperator.getRandom());
            }
        }
        throw new AssertionError();
    }

    private PostgresExpression createColumnOfType(PostgresSchema.PostgresDataType type) {
        List<PostgresSchema.PostgresColumn> columns = this.filterColumns(type);
        PostgresSchema.PostgresColumn fromList = Randomly.fromList(columns);
        PostgresConstant value = this.rw == null ? null : (PostgresConstant)this.rw.getValues().get(fromList);
        return PostgresColumnValue.create(fromList, value);
    }

    final List<PostgresSchema.PostgresColumn> filterColumns(PostgresSchema.PostgresDataType type) {
        if (this.columns == null) {
            return Collections.emptyList();
        }
        return this.columns.stream().filter(c -> c.getType() == type).collect(Collectors.toList());
    }

    public PostgresExpression generateExpressionWithExpectedResult(PostgresSchema.PostgresDataType type) {
        PostgresExpression expr;
        this.expectedResult = true;
        PostgresExpressionGenerator gen = new PostgresExpressionGenerator(this.globalState).setColumns(this.columns).setRowValue(this.rw);
        while ((expr = gen.generateExpression(type)).getExpectedValue() == null) {
        }
        return expr;
    }

    public static PostgresExpression generateConstant(Randomly r, PostgresSchema.PostgresDataType type) {
        if (Randomly.getBooleanWithSmallProbability()) {
            return PostgresConstant.createNullConstant();
        }
        switch (type) {
            case INT: {
                if (Randomly.getBooleanWithSmallProbability()) {
                    return PostgresConstant.createTextConstant(String.valueOf(r.getInteger()));
                }
                return PostgresConstant.createIntConstant(r.getInteger());
            }
            case BOOLEAN: {
                if (Randomly.getBooleanWithSmallProbability() && !PostgresProvider.generateOnlyKnown) {
                    return PostgresConstant.createTextConstant(Randomly.fromOptions("TR", "TRUE", "FA", "FALSE", "0", "1", "ON", "off"));
                }
                return PostgresConstant.createBooleanConstant(Randomly.getBoolean());
            }
            case TEXT: {
                return PostgresConstant.createTextConstant(r.getString());
            }
            case DECIMAL: {
                return PostgresConstant.createDecimalConstant(r.getRandomBigDecimal());
            }
            case FLOAT: {
                return PostgresConstant.createFloatConstant((float)r.getDouble());
            }
            case REAL: {
                return PostgresConstant.createDoubleConstant(r.getDouble());
            }
            case RANGE: {
                return PostgresConstant.createRange(r.getInteger(), Randomly.getBoolean(), r.getInteger(), Randomly.getBoolean());
            }
            case MONEY: {
                return new PostgresCastOperation(PostgresExpressionGenerator.generateConstant(r, PostgresSchema.PostgresDataType.FLOAT), PostgresExpressionGenerator.getCompoundDataType(PostgresSchema.PostgresDataType.MONEY));
            }
            case INET: {
                return PostgresConstant.createInetConstant(PostgresExpressionGenerator.getRandomInet(r));
            }
            case BIT: {
                return PostgresConstant.createBitConstant(r.getInteger());
            }
        }
        throw new AssertionError((Object)type);
    }

    private static String getRandomInet(Randomly r) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 4; ++i) {
            if (i != 0) {
                sb.append('.');
            }
            sb.append(r.getInteger() & 0xFFL);
        }
        return sb.toString();
    }

    public static PostgresExpression generateExpression(PostgresGlobalState globalState, List<PostgresSchema.PostgresColumn> columns, PostgresSchema.PostgresDataType type) {
        return new PostgresExpressionGenerator(globalState).setColumns(columns).generateExpression(0, type);
    }

    public static PostgresExpression generateExpression(PostgresGlobalState globalState, List<PostgresSchema.PostgresColumn> columns) {
        return new PostgresExpressionGenerator(globalState).setColumns(columns).generateExpression(0);
    }

    public List<PostgresExpression> generateExpressions(int nr) {
        ArrayList<PostgresExpression> expressions = new ArrayList<PostgresExpression>();
        for (int i = 0; i < nr; ++i) {
            expressions.add(this.generateExpression(0));
        }
        return expressions;
    }

    public PostgresExpression generateExpression(PostgresSchema.PostgresDataType dataType) {
        return this.generateExpression(0, dataType);
    }

    public PostgresExpressionGenerator setGlobalState(PostgresGlobalState globalState) {
        this.globalState = globalState;
        return this;
    }

    public PostgresExpression generateHavingClause() {
        this.allowAggregateFunctions = true;
        PostgresExpression expression = this.generateExpression(PostgresSchema.PostgresDataType.BOOLEAN);
        this.allowAggregateFunctions = false;
        return expression;
    }

    public PostgresExpression generateAggregate() {
        return this.getAggregate(PostgresSchema.PostgresDataType.getRandomType());
    }

    private PostgresExpression getAggregate(PostgresSchema.PostgresDataType dataType) {
        List<PostgresAggregate.PostgresAggregateFunction> aggregates = PostgresAggregate.PostgresAggregateFunction.getAggregates(dataType);
        PostgresAggregate.PostgresAggregateFunction agg = Randomly.fromList(aggregates);
        return this.generateArgsForAggregate(dataType, agg);
    }

    public PostgresAggregate generateArgsForAggregate(PostgresSchema.PostgresDataType dataType, PostgresAggregate.PostgresAggregateFunction agg) {
        List<PostgresSchema.PostgresDataType> types = agg.getTypes(dataType);
        ArrayList<PostgresExpression> args = new ArrayList<PostgresExpression>();
        for (PostgresSchema.PostgresDataType argType : types) {
            args.add(this.generateExpression(argType));
        }
        return new PostgresAggregate(args, agg);
    }

    public PostgresExpressionGenerator allowAggregates(boolean value) {
        this.allowAggregateFunctions = value;
        return this;
    }

    @Override
    public PostgresExpression generatePredicate() {
        return this.generateExpression(PostgresSchema.PostgresDataType.BOOLEAN);
    }

    @Override
    public PostgresExpression negatePredicate(PostgresExpression predicate) {
        return new PostgresPrefixOperation(predicate, PostgresPrefixOperation.PrefixOperator.NOT);
    }

    @Override
    public PostgresExpression isNull(PostgresExpression expr) {
        return new PostgresPostfixOperation(expr, PostgresPostfixOperation.PostfixOperator.IS_NULL);
    }

    private static enum IntExpression {
        UNARY_OPERATION,
        FUNCTION,
        CAST,
        BINARY_ARITHMETIC_EXPRESSION;

    }

    private static enum BitExpression {
        BINARY_OPERATION;

    }

    private static enum TextExpression {
        CAST,
        FUNCTION,
        CONCAT,
        COLLATE;

    }

    private static enum RangeExpression {
        BINARY_OP;

    }

    private static enum BooleanExpression {
        POSTFIX_OPERATOR,
        NOT,
        BINARY_LOGICAL_OPERATOR,
        BINARY_COMPARISON,
        FUNCTION,
        CAST,
        LIKE,
        BETWEEN,
        IN_OPERATION,
        SIMILAR_TO,
        POSIX_REGEX,
        BINARY_RANGE_COMPARISON;

    }
}

