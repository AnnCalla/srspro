/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.common.gen.UntypedExpressionGenerator;
import sqlancer.tidb.TiDBProvider;
import sqlancer.tidb.TiDBSchema;
import sqlancer.tidb.ast.TiDBAggregate;
import sqlancer.tidb.ast.TiDBBinaryBitOperation;
import sqlancer.tidb.ast.TiDBBinaryComparisonOperation;
import sqlancer.tidb.ast.TiDBBinaryLogicalOperation;
import sqlancer.tidb.ast.TiDBCase;
import sqlancer.tidb.ast.TiDBCastOperation;
import sqlancer.tidb.ast.TiDBColumnReference;
import sqlancer.tidb.ast.TiDBConstant;
import sqlancer.tidb.ast.TiDBExpression;
import sqlancer.tidb.ast.TiDBFunctionCall;
import sqlancer.tidb.ast.TiDBOrderingTerm;
import sqlancer.tidb.ast.TiDBRegexOperation;
import sqlancer.tidb.ast.TiDBUnaryPostfixOperation;
import sqlancer.tidb.ast.TiDBUnaryPrefixOperation;

public class TiDBExpressionGenerator
extends UntypedExpressionGenerator<TiDBExpression, TiDBSchema.TiDBColumn> {
    private final TiDBProvider.TiDBGlobalState globalState;

    public TiDBExpressionGenerator(TiDBProvider.TiDBGlobalState globalState) {
        this.globalState = globalState;
    }

    @Override
    protected TiDBExpression generateExpression(int depth) {
        if (depth >= this.globalState.getOptions().getMaxExpressionDepth() || Randomly.getBoolean()) {
            return (TiDBExpression)this.generateLeafNode();
        }
        if (this.allowAggregates && Randomly.getBoolean()) {
            this.allowAggregates = false;
            TiDBAggregate.TiDBAggregateFunction func = TiDBAggregate.TiDBAggregateFunction.getRandom();
            List<TiDBExpression> args = this.generateExpressions(func.getNrArgs());
            return new TiDBAggregate(args, func);
        }
        switch (Randomly.fromOptions(Gen.values())) {
            case DEFAULT: {
                if (((TiDBSchema)this.globalState.getSchema()).getDatabaseTables().isEmpty()) {
                    throw new IgnoreMeException();
                }
                TiDBSchema.TiDBColumn column = (TiDBSchema.TiDBColumn)Randomly.fromList(this.columns);
                if (column.hasDefault()) {
                    return new TiDBFunctionCall(TiDBFunctionCall.TiDBFunction.DEFAULT, Arrays.asList(new TiDBColumnReference(column)));
                }
                throw new IgnoreMeException();
            }
            case UNARY_POSTFIX: {
                return new TiDBUnaryPostfixOperation(this.generateExpression(depth + 1), TiDBUnaryPostfixOperation.TiDBUnaryPostfixOperator.getRandom());
            }
            case UNARY_PREFIX: {
                TiDBUnaryPrefixOperation.TiDBUnaryPrefixOperator rand = TiDBUnaryPrefixOperation.TiDBUnaryPrefixOperator.getRandom();
                return new TiDBUnaryPrefixOperation(this.generateExpression(depth + 1), rand);
            }
            case COLUMN: {
                return this.generateColumn();
            }
            case CONSTANT: {
                return this.generateConstant();
            }
            case COMPARISON: {
                return new TiDBBinaryComparisonOperation(this.generateExpression(depth + 1), this.generateExpression(depth + 1), TiDBBinaryComparisonOperation.TiDBComparisonOperator.getRandom());
            }
            case REGEX: {
                return new TiDBRegexOperation(this.generateExpression(depth + 1), this.generateExpression(depth + 1), TiDBRegexOperation.TiDBRegexOperator.getRandom());
            }
            case FUNCTION: {
                TiDBFunctionCall.TiDBFunction func = TiDBFunctionCall.TiDBFunction.getRandom();
                if (func == TiDBFunctionCall.TiDBFunction.SPACE) {
                    return new TiDBFunctionCall(func, Arrays.asList(TiDBConstant.createIntConstant(this.globalState.getRandomly().getintMintoMax(0, 1024))));
                }
                return new TiDBFunctionCall(func, this.generateExpressions(func.getNrArgs(), depth));
            }
            case BINARY_BIT: {
                return new TiDBBinaryBitOperation(this.generateExpression(depth + 1), this.generateExpression(depth + 1), TiDBBinaryBitOperation.TiDBBinaryBitOperator.getRandom());
            }
            case BINARY_LOGICAL: {
                return new TiDBBinaryLogicalOperation(this.generateExpression(depth + 1), this.generateExpression(depth + 1), TiDBBinaryLogicalOperation.TiDBBinaryLogicalOperator.getRandom());
            }
            case CAST: {
                return new TiDBCastOperation(this.generateExpression(depth + 1), Randomly.fromOptions("BINARY", "CHAR", "DATE", "DATETIME", "TIME", "DECIMAL", "SIGNED", "UNSIGNED"));
            }
            case CASE: {
                int nr = Randomly.fromOptions(1, 2);
                return new TiDBCase(this.generateExpression(depth + 1), this.generateExpressions(nr, depth + 1), this.generateExpressions(nr, depth + 1), this.generateExpression(depth + 1));
            }
        }
        throw new AssertionError();
    }

    @Override
    protected TiDBExpression generateColumn() {
        TiDBSchema.TiDBColumn column = (TiDBSchema.TiDBColumn)Randomly.fromList(this.columns);
        return new TiDBColumnReference(column);
    }

    @Override
    public TiDBExpression generateConstant() {
        TiDBSchema.TiDBDataType type = TiDBSchema.TiDBDataType.getRandom();
        if (Randomly.getBooleanWithRatherLowProbability()) {
            return TiDBConstant.createNullConstant();
        }
        switch (type) {
            case INT: {
                return TiDBConstant.createIntConstant(this.globalState.getRandomly().getInteger());
            }
            case BLOB: 
            case TEXT: {
                return TiDBConstant.createStringConstant(this.globalState.getRandomly().getString());
            }
            case BOOL: {
                return TiDBConstant.createBooleanConstant(Randomly.getBoolean());
            }
            case FLOATING: {
                return TiDBConstant.createFloatConstant(this.globalState.getRandomly().getDouble());
            }
            case CHAR: {
                return TiDBConstant.createStringConstant(this.globalState.getRandomly().getChar());
            }
            case DECIMAL: 
            case NUMERIC: {
                return TiDBConstant.createIntConstant(this.globalState.getRandomly().getInteger());
            }
        }
        throw new AssertionError();
    }

    @Override
    public List<TiDBExpression> generateOrderBys() {
        List expressions = super.generateOrderBys();
        ArrayList<TiDBExpression> newExpressions = new ArrayList<TiDBExpression>();
        Iterator iterator = expressions.iterator();
        while (iterator.hasNext()) {
            TiDBExpression expr;
            TiDBExpression newExpr = expr = (TiDBExpression)iterator.next();
            if (Randomly.getBoolean()) {
                newExpr = new TiDBOrderingTerm(expr, Randomly.getBoolean());
            }
            newExpressions.add(newExpr);
        }
        return newExpressions;
    }

    @Override
    public TiDBExpression negatePredicate(TiDBExpression predicate) {
        return new TiDBUnaryPrefixOperation(predicate, TiDBUnaryPrefixOperation.TiDBUnaryPrefixOperator.NOT);
    }

    @Override
    public TiDBExpression isNull(TiDBExpression expr) {
        return new TiDBUnaryPostfixOperation(expr, TiDBUnaryPostfixOperation.TiDBUnaryPostfixOperator.IS_NULL);
    }

    public TiDBExpression generateConstant(TiDBSchema.TiDBDataType type) {
        if (Randomly.getBooleanWithRatherLowProbability()) {
            return TiDBConstant.createNullConstant();
        }
        switch (type) {
            case INT: {
                return TiDBConstant.createIntConstant(this.globalState.getRandomly().getInteger());
            }
            case BLOB: 
            case TEXT: {
                return TiDBConstant.createStringConstant(this.globalState.getRandomly().getString());
            }
            case BOOL: {
                return TiDBConstant.createBooleanConstant(Randomly.getBoolean());
            }
            case FLOATING: {
                return TiDBConstant.createFloatConstant(this.globalState.getRandomly().getDouble());
            }
            case CHAR: {
                return TiDBConstant.createStringConstant(this.globalState.getRandomly().getChar());
            }
            case DECIMAL: 
            case NUMERIC: {
                return TiDBConstant.createIntConstant(this.globalState.getRandomly().getInteger());
            }
        }
        throw new AssertionError();
    }

    private static enum Gen {
        UNARY_PREFIX,
        UNARY_POSTFIX,
        CONSTANT,
        COLUMN,
        COMPARISON,
        REGEX,
        FUNCTION,
        BINARY_LOGICAL,
        BINARY_BIT,
        CAST,
        DEFAULT,
        CASE;

    }
}

