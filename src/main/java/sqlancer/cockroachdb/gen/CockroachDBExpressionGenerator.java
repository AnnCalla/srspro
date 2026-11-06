/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.gen;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.cockroachdb.CockroachDBCommon;
import sqlancer.cockroachdb.CockroachDBProvider;
import sqlancer.cockroachdb.CockroachDBSchema;
import sqlancer.cockroachdb.ast.CockroachDBAggregate;
import sqlancer.cockroachdb.ast.CockroachDBBetweenOperation;
import sqlancer.cockroachdb.ast.CockroachDBBinaryArithmeticOperation;
import sqlancer.cockroachdb.ast.CockroachDBBinaryComparisonOperator;
import sqlancer.cockroachdb.ast.CockroachDBBinaryLogicalOperation;
import sqlancer.cockroachdb.ast.CockroachDBCaseOperation;
import sqlancer.cockroachdb.ast.CockroachDBCast;
import sqlancer.cockroachdb.ast.CockroachDBCollate;
import sqlancer.cockroachdb.ast.CockroachDBColumnReference;
import sqlancer.cockroachdb.ast.CockroachDBConcatOperation;
import sqlancer.cockroachdb.ast.CockroachDBConstant;
import sqlancer.cockroachdb.ast.CockroachDBExpression;
import sqlancer.cockroachdb.ast.CockroachDBFunction;
import sqlancer.cockroachdb.ast.CockroachDBInOperation;
import sqlancer.cockroachdb.ast.CockroachDBMultiValuedComparison;
import sqlancer.cockroachdb.ast.CockroachDBNotOperation;
import sqlancer.cockroachdb.ast.CockroachDBOrderingTerm;
import sqlancer.cockroachdb.ast.CockroachDBRegexOperation;
import sqlancer.cockroachdb.ast.CockroachDBTypeAnnotation;
import sqlancer.cockroachdb.ast.CockroachDBUnaryPostfixOperation;
import sqlancer.common.gen.TypedExpressionGenerator;

public class CockroachDBExpressionGenerator
extends TypedExpressionGenerator<CockroachDBExpression, CockroachDBSchema.CockroachDBColumn, CockroachDBSchema.CockroachDBCompositeDataType> {
    private final CockroachDBProvider.CockroachDBGlobalState globalState;

    public CockroachDBExpressionGenerator(CockroachDBProvider.CockroachDBGlobalState globalState) {
        this.globalState = globalState;
    }

    @Override
    public CockroachDBExpression generateExpression(CockroachDBSchema.CockroachDBCompositeDataType dataType) {
        return this.generateExpression(dataType, 0);
    }

    public CockroachDBExpression generateAggregate() {
        return this.getAggregate(this.getRandomType());
    }

    public CockroachDBExpression generateHavingClause() {
        this.allowAggregates = true;
        CockroachDBExpression expression = this.generateExpression(CockroachDBSchema.CockroachDBDataType.BOOL.get());
        this.allowAggregates = false;
        return expression;
    }

    public List<CockroachDBExpression> getOrderingTerms() {
        ArrayList<CockroachDBExpression> orderingTerms = new ArrayList<CockroachDBExpression>();
        int nr = 1;
        while (Randomly.getBooleanWithSmallProbability()) {
            ++nr;
        }
        for (int i = 0; i < nr; ++i) {
            CockroachDBExpression expr = this.generateExpression(this.getRandomType());
            if (Randomly.getBoolean()) {
                expr = new CockroachDBOrderingTerm(expr, Randomly.getBoolean());
            }
            orderingTerms.add(expr);
        }
        return orderingTerms;
    }

    @Override
    public CockroachDBExpression generateExpression(CockroachDBSchema.CockroachDBCompositeDataType type, int depth) {
        List<CockroachDBFunction> applicableFunctions;
        if (this.allowAggregates && Randomly.getBoolean()) {
            return this.getAggregate(type);
        }
        if (depth >= this.globalState.getOptions().getMaxExpressionDepth() || Randomly.getBoolean()) {
            return (CockroachDBExpression)this.generateLeafNode(type);
        }
        if (Randomly.getBooleanWithRatherLowProbability() && !(applicableFunctions = CockroachDBFunction.getFunctionsCompatibleWith(type)).isEmpty()) {
            CockroachDBFunction function = Randomly.fromList(applicableFunctions);
            return function.getCall(type, this, depth + 1);
        }
        if (Randomly.getBooleanWithRatherLowProbability()) {
            if (Randomly.getBoolean()) {
                return new CockroachDBCast(this.generateExpression(this.getRandomType(), depth + 1), type);
            }
            return new CockroachDBTypeAnnotation(this.generateExpression(type, depth + 1), type);
        }
        if (Randomly.getBooleanWithRatherLowProbability()) {
            ArrayList<CockroachDBExpression> conditions = new ArrayList<CockroachDBExpression>();
            ArrayList<CockroachDBExpression> cases = new ArrayList<CockroachDBExpression>();
            for (int i = 0; i < Randomly.smallNumber() + 1; ++i) {
                conditions.add(this.generateExpression(CockroachDBSchema.CockroachDBDataType.BOOL.get(), depth + 1));
                cases.add(this.generateExpression(type, depth + 1));
            }
            CockroachDBExpression elseExpr = null;
            if (Randomly.getBoolean()) {
                elseExpr = this.generateExpression(type, depth + 1);
            }
            return new CockroachDBCaseOperation(conditions, cases, elseExpr);
        }
        switch (type.getPrimitiveDataType()) {
            case BOOL: {
                return this.generateBooleanExpression(depth);
            }
            case INT: 
            case SERIAL: {
                return new CockroachDBBinaryArithmeticOperation(this.generateExpression(CockroachDBSchema.CockroachDBDataType.INT.get(), depth + 1), this.generateExpression(CockroachDBSchema.CockroachDBDataType.INT.get(), depth + 1), CockroachDBBinaryArithmeticOperation.CockroachDBBinaryArithmeticOperator.getRandom());
            }
            case STRING: 
            case BYTES: {
                CockroachDBExpression stringExpr = this.generateStringExpression(depth);
                if (Randomly.getBoolean()) {
                    stringExpr = new CockroachDBCollate(stringExpr, CockroachDBCommon.getRandomCollate());
                }
                return stringExpr;
            }
            case FLOAT: 
            case VARBIT: 
            case BIT: 
            case INTERVAL: 
            case TIMESTAMP: 
            case DECIMAL: 
            case TIMESTAMPTZ: 
            case JSONB: 
            case TIME: 
            case TIMETZ: 
            case ARRAY: {
                return (CockroachDBExpression)this.generateLeafNode(type);
            }
        }
        throw new AssertionError(type);
    }

    private CockroachDBExpression getAggregate(CockroachDBSchema.CockroachDBCompositeDataType type) {
        CockroachDBAggregate.CockroachDBAggregateFunction agg = Randomly.fromList(CockroachDBAggregate.CockroachDBAggregateFunction.getAggregates(type.getPrimitiveDataType()));
        return this.generateArgsForAggregate(type, agg);
    }

    public CockroachDBAggregate generateArgsForAggregate(CockroachDBSchema.CockroachDBCompositeDataType type, CockroachDBAggregate.CockroachDBAggregateFunction agg) {
        List<CockroachDBSchema.CockroachDBDataType> types = agg.getTypes(type.getPrimitiveDataType());
        ArrayList<CockroachDBExpression> args = new ArrayList<CockroachDBExpression>();
        this.allowAggregates = false;
        for (CockroachDBSchema.CockroachDBDataType argType : types) {
            args.add(this.generateExpression(argType.get()));
        }
        return new CockroachDBAggregate(agg, args);
    }

    private CockroachDBExpression generateStringExpression(int depth) {
        StringExpression exprType = Randomly.fromOptions(StringExpression.values());
        switch (exprType) {
            case CONCAT: {
                return new CockroachDBConcatOperation(this.generateExpression(CockroachDBSchema.CockroachDBDataType.STRING.get(), depth + 1), this.generateExpression(CockroachDBSchema.CockroachDBDataType.STRING.get(), depth + 1));
            }
        }
        throw new AssertionError((Object)exprType);
    }

    private CockroachDBExpression generateBooleanExpression(int depth) {
        BooleanExpression exprType = Randomly.fromOptions(BooleanExpression.values());
        switch (exprType) {
            case NOT: {
                return new CockroachDBNotOperation(this.generateExpression(CockroachDBSchema.CockroachDBDataType.BOOL.get(), depth + 1));
            }
            case COMPARISON: {
                return this.getBinaryComparison(depth);
            }
            case AND_OR_CHAIN: {
                return this.getAndOrChain(depth);
            }
            case REGEX: {
                return new CockroachDBRegexOperation(this.generateExpression(CockroachDBSchema.CockroachDBDataType.STRING.get(), depth + 1), this.generateExpression(CockroachDBSchema.CockroachDBDataType.STRING.get(), depth + 1), CockroachDBRegexOperation.CockroachDBRegexOperator.getRandom());
            }
            case IS_NULL: {
                return new CockroachDBUnaryPostfixOperation(this.generateExpression(this.getRandomType(), depth + 1), Randomly.fromOptions(CockroachDBUnaryPostfixOperation.CockroachDBUnaryPostfixOperator.IS_NULL, CockroachDBUnaryPostfixOperation.CockroachDBUnaryPostfixOperator.IS_NOT_NULL));
            }
            case IS_NAN: {
                return new CockroachDBUnaryPostfixOperation(this.generateExpression(CockroachDBSchema.CockroachDBDataType.FLOAT.get(), depth + 1), Randomly.fromOptions(CockroachDBUnaryPostfixOperation.CockroachDBUnaryPostfixOperator.IS_NAN, CockroachDBUnaryPostfixOperation.CockroachDBUnaryPostfixOperator.IS_NOT_NAN));
            }
            case IN: {
                return this.getInOperation(depth);
            }
            case BETWEEN: {
                CockroachDBSchema.CockroachDBCompositeDataType type = this.getRandomType();
                CockroachDBExpression expr = this.generateExpression(type, depth + 1);
                CockroachDBExpression left = this.generateExpression(type, depth + 1);
                CockroachDBExpression right = this.generateExpression(type, depth + 1);
                return new CockroachDBBetweenOperation(expr, left, right, CockroachDBBetweenOperation.CockroachDBBetweenOperatorType.getRandom());
            }
            case MULTI_VALUED_COMPARISON: {
                CockroachDBSchema.CockroachDBCompositeDataType type = this.getRandomType();
                CockroachDBExpression left = this.generateExpression(type, depth + 1);
                List<CockroachDBExpression> rightList = this.generateExpressions(type, Randomly.smallNumber() + 2, depth + 1);
                return new CockroachDBMultiValuedComparison(left, rightList, CockroachDBMultiValuedComparison.MultiValuedComparisonType.getRandom(), CockroachDBMultiValuedComparison.MultiValuedComparisonOperator.getRandomGenericComparisonOperator());
            }
        }
        throw new AssertionError((Object)exprType);
    }

    private CockroachDBExpression getAndOrChain(int depth) {
        CockroachDBExpression left = this.generateExpression(CockroachDBSchema.CockroachDBDataType.BOOL.get(), depth + 1);
        for (int i = 0; i < Randomly.smallNumber() + 1; ++i) {
            CockroachDBExpression right = this.generateExpression(CockroachDBSchema.CockroachDBDataType.BOOL.get(), depth + 1);
            left = new CockroachDBBinaryLogicalOperation(left, right, CockroachDBBinaryLogicalOperation.CockroachDBBinaryLogicalOperator.getRandom());
        }
        return left;
    }

    private CockroachDBExpression getInOperation(int depth) {
        CockroachDBSchema.CockroachDBCompositeDataType type = this.getRandomType();
        return new CockroachDBInOperation(this.generateExpression(type, depth + 1), this.generateExpressions(type, Randomly.smallNumber() + 1, depth + 1));
    }

    @Override
    protected CockroachDBSchema.CockroachDBCompositeDataType getRandomType() {
        if (this.columns.isEmpty() || Randomly.getBooleanWithRatherLowProbability()) {
            return CockroachDBSchema.CockroachDBCompositeDataType.getRandom();
        }
        return (CockroachDBSchema.CockroachDBCompositeDataType)((CockroachDBSchema.CockroachDBColumn)Randomly.fromList(this.columns)).getType();
    }

    private CockroachDBExpression getBinaryComparison(int depth) {
        CockroachDBSchema.CockroachDBCompositeDataType type = this.getRandomType();
        CockroachDBExpression left = this.generateExpression(type, depth + 1);
        CockroachDBExpression right = this.generateExpression(type, depth + 1);
        return new CockroachDBBinaryComparisonOperator(left, right, CockroachDBBinaryComparisonOperator.CockroachDBComparisonOperator.getRandom());
    }

    @Override
    protected boolean canGenerateColumnOfType(CockroachDBSchema.CockroachDBCompositeDataType type) {
        return this.columns.stream().anyMatch(c -> c.getType() == type);
    }

    @Override
    public CockroachDBExpression generateConstant(CockroachDBSchema.CockroachDBCompositeDataType type) {
        if (Randomly.getBooleanWithRatherLowProbability()) {
            return CockroachDBConstant.createNullConstant();
        }
        switch (type.getPrimitiveDataType()) {
            case INT: 
            case SERIAL: 
            case DECIMAL: {
                return CockroachDBConstant.createIntConstant(this.globalState.getRandomly().getInteger());
            }
            case BOOL: {
                return CockroachDBConstant.createBooleanConstant(Randomly.getBoolean());
            }
            case STRING: 
            case BYTES: {
                return this.getStringConstant();
            }
            case FLOAT: {
                return CockroachDBConstant.createFloatConstant(this.globalState.getRandomly().getDouble());
            }
            case BIT: {
                return CockroachDBConstant.createBitConstantWithSize(type.getSize());
            }
            case VARBIT: {
                if (Randomly.getBoolean()) {
                    return CockroachDBConstant.createBitConstant(this.globalState.getRandomly().getInteger());
                }
                return CockroachDBConstant.createBitConstantWithSize((int)Randomly.getNotCachedInteger(1, 10));
            }
            case INTERVAL: {
                return CockroachDBConstant.createIntervalConstant(this.globalState.getRandomly().getInteger(), this.globalState.getRandomly().getInteger(), this.globalState.getRandomly().getInteger(), this.globalState.getRandomly().getInteger(), this.globalState.getRandomly().getInteger(), this.globalState.getRandomly().getInteger());
            }
            case TIMESTAMP: {
                return CockroachDBConstant.createTimestampConstant(this.globalState.getRandomly().getInteger());
            }
            case TIMESTAMPTZ: {
                return CockroachDBConstant.createTimestamptzConstant(this.globalState.getRandomly().getInteger());
            }
            case TIME: {
                return CockroachDBConstant.createTimeConstant(this.globalState.getRandomly().getInteger());
            }
            case TIMETZ: {
                return CockroachDBConstant.createTimetz(this.globalState.getRandomly().getInteger());
            }
            case ARRAY: {
                ArrayList<CockroachDBExpression> elements = new ArrayList<CockroachDBExpression>();
                for (int i = 0; i < Randomly.smallNumber(); ++i) {
                    elements.add(this.generateConstant(type.getElementType()));
                }
                return CockroachDBConstant.createArrayConstant(elements);
            }
            case JSONB: {
                return CockroachDBConstant.createNullConstant();
            }
        }
        throw new AssertionError(type);
    }

    private CockroachDBExpression getStringConstant() {
        CockroachDBExpression strConst = CockroachDBConstant.createStringConstant(this.globalState.getRandomly().getString());
        if (Randomly.getBooleanWithRatherLowProbability()) {
            strConst = new CockroachDBCollate(strConst, CockroachDBCommon.getRandomCollate());
        }
        return strConst;
    }

    public CockroachDBProvider.CockroachDBGlobalState getGlobalState() {
        return this.globalState;
    }

    @Override
    protected CockroachDBExpression generateColumn(CockroachDBSchema.CockroachDBCompositeDataType type) {
        CockroachDBSchema.CockroachDBColumn column = (CockroachDBSchema.CockroachDBColumn)Randomly.fromList(this.columns.stream().filter(c -> c.getType() == type).collect(Collectors.toList()));
        CockroachDBExpression columnReference = new CockroachDBColumnReference(column);
        if (((CockroachDBSchema.CockroachDBCompositeDataType)column.getType()).isString() && Randomly.getBooleanWithRatherLowProbability()) {
            columnReference = new CockroachDBCollate(columnReference, CockroachDBCommon.getRandomCollate());
        }
        return columnReference;
    }

    @Override
    public CockroachDBExpression generatePredicate() {
        return this.generateExpression(CockroachDBSchema.CockroachDBDataType.BOOL.get());
    }

    @Override
    public CockroachDBExpression negatePredicate(CockroachDBExpression predicate) {
        return new CockroachDBNotOperation(predicate);
    }

    @Override
    public CockroachDBExpression isNull(CockroachDBExpression expr) {
        return new CockroachDBUnaryPostfixOperation(expr, CockroachDBUnaryPostfixOperation.CockroachDBUnaryPostfixOperator.IS_NULL);
    }

    private static enum StringExpression {
        CONCAT;

    }

    private static enum BooleanExpression {
        NOT,
        COMPARISON,
        AND_OR_CHAIN,
        REGEX,
        IS_NULL,
        IS_NAN,
        IN,
        BETWEEN,
        MULTI_VALUED_COMPARISON;

    }
}

