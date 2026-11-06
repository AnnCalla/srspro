/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.duckdb.gen;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.common.ast.BinaryOperatorNode;
import sqlancer.common.ast.newast.ColumnReferenceNode;
import sqlancer.common.ast.newast.NewBetweenOperatorNode;
import sqlancer.common.ast.newast.NewBinaryOperatorNode;
import sqlancer.common.ast.newast.NewCaseOperatorNode;
import sqlancer.common.ast.newast.NewFunctionNode;
import sqlancer.common.ast.newast.NewInOperatorNode;
import sqlancer.common.ast.newast.NewOrderingTerm;
import sqlancer.common.ast.newast.NewTernaryNode;
import sqlancer.common.ast.newast.NewUnaryPostfixOperatorNode;
import sqlancer.common.ast.newast.NewUnaryPrefixOperatorNode;
import sqlancer.common.ast.newast.Node;
import sqlancer.common.gen.UntypedExpressionGenerator;
import sqlancer.duckdb.DuckDBOptions;
import sqlancer.duckdb.DuckDBProvider;
import sqlancer.duckdb.DuckDBSchema;
import sqlancer.duckdb.ast.DuckDBConstant;
import sqlancer.duckdb.ast.DuckDBExpression;
import sqlancer.duckdb.gen.DuckDBTableGenerator;

public final class DuckDBExpressionGenerator
extends UntypedExpressionGenerator<Node<DuckDBExpression>, DuckDBSchema.DuckDBColumn> {
    private final DuckDBProvider.DuckDBGlobalState globalState;

    public DuckDBExpressionGenerator(DuckDBProvider.DuckDBGlobalState globalState) {
        this.globalState = globalState;
    }

    @Override
    protected Node<DuckDBExpression> generateExpression(int depth) {
        if (depth >= this.globalState.getOptions().getMaxExpressionDepth() || Randomly.getBoolean()) {
            return (Node)this.generateLeafNode();
        }
        if (this.allowAggregates && Randomly.getBoolean()) {
            DuckDBAggregateFunction aggregate = DuckDBAggregateFunction.getRandom();
            this.allowAggregates = false;
            return new NewFunctionNode(this.generateExpressions(aggregate.getNrArgs(), depth + 1), aggregate);
        }
        ArrayList<Expression> possibleOptions = new ArrayList<Expression>(Arrays.asList(Expression.values()));
        if (!((DuckDBOptions)this.globalState.getDbmsSpecificOptions()).testCollate) {
            possibleOptions.remove((Object)Expression.COLLATE);
        }
        if (!((DuckDBOptions)this.globalState.getDbmsSpecificOptions()).testFunctions) {
            possibleOptions.remove((Object)Expression.FUNC);
        }
        if (!((DuckDBOptions)this.globalState.getDbmsSpecificOptions()).testCasts) {
            possibleOptions.remove((Object)Expression.CAST);
        }
        if (!((DuckDBOptions)this.globalState.getDbmsSpecificOptions()).testBetween) {
            possibleOptions.remove((Object)Expression.BETWEEN);
        }
        if (!((DuckDBOptions)this.globalState.getDbmsSpecificOptions()).testIn) {
            possibleOptions.remove((Object)Expression.IN);
        }
        if (!((DuckDBOptions)this.globalState.getDbmsSpecificOptions()).testCase) {
            possibleOptions.remove((Object)Expression.CASE);
        }
        if (!((DuckDBOptions)this.globalState.getDbmsSpecificOptions()).testBinaryComparisons) {
            possibleOptions.remove((Object)Expression.BINARY_COMPARISON);
        }
        if (!((DuckDBOptions)this.globalState.getDbmsSpecificOptions()).testBinaryLogicals) {
            possibleOptions.remove((Object)Expression.BINARY_LOGICAL);
        }
        Expression expr = Randomly.fromList(possibleOptions);
        switch (expr) {
            case COLLATE: {
                return new NewUnaryPostfixOperatorNode<DuckDBExpression>((Node<DuckDBExpression>)this.generateExpression(depth + 1), DuckDBCollate.getRandom());
            }
            case UNARY_PREFIX: {
                return new NewUnaryPrefixOperatorNode<DuckDBExpression>((Node<DuckDBExpression>)this.generateExpression(depth + 1), DuckDBUnaryPrefixOperator.getRandom());
            }
            case UNARY_POSTFIX: {
                return new NewUnaryPostfixOperatorNode<DuckDBExpression>((Node<DuckDBExpression>)this.generateExpression(depth + 1), DuckDBUnaryPostfixOperator.getRandom());
            }
            case BINARY_COMPARISON: {
                BinaryOperatorNode.Operator op = DuckDBBinaryComparisonOperator.getRandom();
                return new NewBinaryOperatorNode<DuckDBExpression>((Node<DuckDBExpression>)this.generateExpression(depth + 1), (Node<DuckDBExpression>)this.generateExpression(depth + 1), op);
            }
            case BINARY_LOGICAL: {
                BinaryOperatorNode.Operator op = DuckDBBinaryLogicalOperator.getRandom();
                return new NewBinaryOperatorNode<DuckDBExpression>((Node<DuckDBExpression>)this.generateExpression(depth + 1), (Node<DuckDBExpression>)this.generateExpression(depth + 1), op);
            }
            case BINARY_ARITHMETIC: {
                return new NewBinaryOperatorNode<DuckDBExpression>((Node<DuckDBExpression>)this.generateExpression(depth + 1), (Node<DuckDBExpression>)this.generateExpression(depth + 1), DuckDBBinaryArithmeticOperator.getRandom());
            }
            case CAST: {
                return new DuckDBCastOperation((Node<DuckDBExpression>)this.generateExpression(depth + 1), DuckDBSchema.DuckDBCompositeDataType.getRandomWithoutNull());
            }
            case FUNC: {
                DBFunction func = DBFunction.getRandom();
                return new NewFunctionNode(this.generateExpressions(func.getNrArgs()), func);
            }
            case BETWEEN: {
                return new NewBetweenOperatorNode<DuckDBExpression>((Node<DuckDBExpression>)this.generateExpression(depth + 1), (Node<DuckDBExpression>)this.generateExpression(depth + 1), (Node<DuckDBExpression>)this.generateExpression(depth + 1), Randomly.getBoolean());
            }
            case IN: {
                return new NewInOperatorNode<DuckDBExpression>((Node<DuckDBExpression>)this.generateExpression(depth + 1), this.generateExpressions(Randomly.smallNumber() + 1, depth + 1), Randomly.getBoolean());
            }
            case CASE: {
                int nr = Randomly.smallNumber() + 1;
                return new NewCaseOperatorNode<DuckDBExpression>((Node<DuckDBExpression>)this.generateExpression(depth + 1), this.generateExpressions(nr, depth + 1), this.generateExpressions(nr, depth + 1), (Node<DuckDBExpression>)this.generateExpression(depth + 1));
            }
            case LIKE_ESCAPE: {
                return new NewTernaryNode<DuckDBExpression>((Node<DuckDBExpression>)this.generateExpression(depth + 1), (Node<DuckDBExpression>)this.generateExpression(depth + 1), (Node<DuckDBExpression>)this.generateExpression(depth + 1), "LIKE", "ESCAPE");
            }
        }
        throw new AssertionError();
    }

    @Override
    protected Node<DuckDBExpression> generateColumn() {
        DuckDBSchema.DuckDBColumn column = (DuckDBSchema.DuckDBColumn)Randomly.fromList(this.columns);
        return new ColumnReferenceNode(column);
    }

    @Override
    public Node<DuckDBExpression> generateConstant() {
        if (Randomly.getBooleanWithSmallProbability()) {
            return DuckDBConstant.createNullConstant();
        }
        DuckDBSchema.DuckDBDataType type = DuckDBSchema.DuckDBDataType.getRandomWithoutNull();
        switch (type) {
            case INT: {
                if (!((DuckDBOptions)this.globalState.getDbmsSpecificOptions()).testIntConstants) {
                    throw new IgnoreMeException();
                }
                return DuckDBConstant.createIntConstant(this.globalState.getRandomly().getInteger());
            }
            case DATE: {
                if (!((DuckDBOptions)this.globalState.getDbmsSpecificOptions()).testDateConstants) {
                    throw new IgnoreMeException();
                }
                return DuckDBConstant.createDateConstant(this.globalState.getRandomly().getInteger());
            }
            case TIMESTAMP: {
                if (!((DuckDBOptions)this.globalState.getDbmsSpecificOptions()).testTimestampConstants) {
                    throw new IgnoreMeException();
                }
                return DuckDBConstant.createTimestampConstant(this.globalState.getRandomly().getInteger());
            }
            case VARCHAR: {
                if (!((DuckDBOptions)this.globalState.getDbmsSpecificOptions()).testStringConstants) {
                    throw new IgnoreMeException();
                }
                return DuckDBConstant.createStringConstant(this.globalState.getRandomly().getString());
            }
            case BOOLEAN: {
                if (!((DuckDBOptions)this.globalState.getDbmsSpecificOptions()).testBooleanConstants) {
                    throw new IgnoreMeException();
                }
                return DuckDBConstant.createBooleanConstant(Randomly.getBoolean());
            }
            case FLOAT: {
                if (!((DuckDBOptions)this.globalState.getDbmsSpecificOptions()).testFloatConstants) {
                    throw new IgnoreMeException();
                }
                return DuckDBConstant.createFloatConstant(this.globalState.getRandomly().getDouble());
            }
        }
        throw new AssertionError();
    }

    @Override
    public List<Node<DuckDBExpression>> generateOrderBys() {
        List<Node<DuckDBExpression>> expr = super.generateOrderBys();
        ArrayList<Node<DuckDBExpression>> newExpr = new ArrayList<Node<DuckDBExpression>>(expr.size());
        for (Node<DuckDBExpression> curExpr : expr) {
            if (Randomly.getBoolean()) {
                curExpr = new NewOrderingTerm<DuckDBExpression>(curExpr, NewOrderingTerm.Ordering.getRandom());
            }
            newExpr.add(curExpr);
        }
        return newExpr;
    }

    public NewFunctionNode<DuckDBExpression, DuckDBAggregateFunction> generateArgsForAggregate(DuckDBAggregateFunction aggregateFunction) {
        return new NewFunctionNode<DuckDBExpression, DuckDBAggregateFunction>(this.generateExpressions(aggregateFunction.getNrArgs()), aggregateFunction);
    }

    public Node<DuckDBExpression> generateAggregate() {
        DuckDBAggregateFunction aggrFunc = DuckDBAggregateFunction.getRandom();
        return this.generateArgsForAggregate(aggrFunc);
    }

    @Override
    public Node<DuckDBExpression> negatePredicate(Node<DuckDBExpression> predicate) {
        return new NewUnaryPrefixOperatorNode<DuckDBExpression>(predicate, DuckDBUnaryPrefixOperator.NOT);
    }

    @Override
    public Node<DuckDBExpression> isNull(Node<DuckDBExpression> expr) {
        return new NewUnaryPostfixOperatorNode<DuckDBExpression>(expr, DuckDBUnaryPostfixOperator.IS_NULL);
    }

    public static enum DuckDBBinaryComparisonOperator implements BinaryOperatorNode.Operator
    {
        EQUALS("="),
        GREATER(">"),
        GREATER_EQUALS(">="),
        SMALLER("<"),
        SMALLER_EQUALS("<="),
        LIKE("LIKE"),
        NOT_LIKE("NOT LIKE");

        private String textRepr;

        private DuckDBBinaryComparisonOperator(String textRepr) {
            this.textRepr = textRepr;
        }

        public static BinaryOperatorNode.Operator getRandom() {
            return Randomly.fromOptions(DuckDBBinaryComparisonOperator.values());
        }

        @Override
        public String getTextRepresentation() {
            return this.textRepr;
        }
    }

    public static enum DuckDBBinaryArithmeticOperator implements BinaryOperatorNode.Operator
    {
        CONCAT("||"),
        ADD("+"),
        SUB("-"),
        MULT("*"),
        DIV("/"),
        MOD("%"),
        AND("&"),
        OR("|"),
        LSHIFT("<<"),
        RSHIFT(">>");

        private String textRepr;

        private DuckDBBinaryArithmeticOperator(String textRepr) {
            this.textRepr = textRepr;
        }

        public static BinaryOperatorNode.Operator getRandom() {
            return Randomly.fromOptions(DuckDBBinaryArithmeticOperator.values());
        }

        @Override
        public String getTextRepresentation() {
            return this.textRepr;
        }
    }

    public static enum DuckDBBinaryLogicalOperator implements BinaryOperatorNode.Operator
    {
        AND,
        OR;


        @Override
        public String getTextRepresentation() {
            return this.toString();
        }

        public static BinaryOperatorNode.Operator getRandom() {
            return Randomly.fromOptions(DuckDBBinaryLogicalOperator.values());
        }
    }

    public static enum DuckDBUnaryPrefixOperator implements BinaryOperatorNode.Operator
    {
        NOT("NOT"),
        PLUS("+"),
        MINUS("-");

        private String textRepr;

        private DuckDBUnaryPrefixOperator(String textRepr) {
            this.textRepr = textRepr;
        }

        @Override
        public String getTextRepresentation() {
            return this.textRepr;
        }

        public static DuckDBUnaryPrefixOperator getRandom() {
            return Randomly.fromOptions(DuckDBUnaryPrefixOperator.values());
        }
    }

    public static final class DuckDBCollate
    implements BinaryOperatorNode.Operator {
        private final String textRepr;

        private DuckDBCollate(String textRepr) {
            this.textRepr = textRepr;
        }

        @Override
        public String getTextRepresentation() {
            return "COLLATE " + this.textRepr;
        }

        public static DuckDBCollate getRandom() {
            return new DuckDBCollate(DuckDBTableGenerator.getRandomCollate());
        }
    }

    public static enum DuckDBUnaryPostfixOperator implements BinaryOperatorNode.Operator
    {
        IS_NULL("IS NULL"),
        IS_NOT_NULL("IS NOT NULL");

        private String textRepr;

        private DuckDBUnaryPostfixOperator(String textRepr) {
            this.textRepr = textRepr;
        }

        @Override
        public String getTextRepresentation() {
            return this.textRepr;
        }

        public static DuckDBUnaryPostfixOperator getRandom() {
            return Randomly.fromOptions(DuckDBUnaryPostfixOperator.values());
        }
    }

    public static enum DBFunction {
        ACOS(1),
        ASIN(1),
        ATAN(1),
        COS(1),
        SIN(1),
        TAN(1),
        COT(1),
        ATAN2(1),
        ABS(1),
        CEIL(1),
        CEILING(1),
        FLOOR(1),
        LOG(1),
        LOG10(1),
        LOG2(1),
        LN(1),
        PI(0),
        SQRT(1),
        POWER(1),
        CBRT(1),
        ROUND(2),
        SIGN(1),
        DEGREES(1),
        RADIANS(1),
        MOD(2),
        XOR(2),
        LENGTH(1),
        LOWER(1),
        UPPER(1),
        SUBSTRING(3),
        REVERSE(1),
        CONCAT(1, true),
        CONCAT_WS(1, true),
        CONTAINS(2),
        PREFIX(2),
        SUFFIX(2),
        INSTR(2),
        PRINTF(1, true),
        REGEXP_MATCHES(2),
        REGEXP_REPLACE(3),
        STRIP_ACCENTS(1),
        DATE_PART(2),
        AGE(2),
        COALESCE(3),
        NULLIF(2),
        LTRIM(1),
        RTRIM(1),
        REPLACE(3),
        UNICODE(1),
        BIT_COUNT(1),
        BIT_LENGTH(1),
        LAST_DAY(1),
        MONTHNAME(1),
        DAYNAME(1),
        YEARWEEK(1),
        DAYOFMONTH(1),
        WEEKDAY(1),
        WEEKOFYEAR(1),
        IFNULL(2),
        IF(3);

        private int nrArgs;
        private boolean isVariadic;

        private DBFunction(int nrArgs) {
            this(nrArgs, false);
        }

        private DBFunction(int nrArgs, boolean isVariadic) {
            this.nrArgs = nrArgs;
            this.isVariadic = isVariadic;
        }

        public static DBFunction getRandom() {
            return Randomly.fromOptions(DBFunction.values());
        }

        public int getNrArgs() {
            if (this.isVariadic) {
                return Randomly.smallNumber() + this.nrArgs;
            }
            return this.nrArgs;
        }
    }

    public static enum DuckDBAggregateFunction {
        MAX(1),
        MIN(1),
        AVG(1),
        COUNT(1),
        STRING_AGG(1),
        FIRST(1),
        SUM(1),
        STDDEV_SAMP(1),
        STDDEV_POP(1),
        VAR_POP(1),
        VAR_SAMP(1),
        COVAR_POP(1),
        COVAR_SAMP(1);

        private int nrArgs;

        private DuckDBAggregateFunction(int nrArgs) {
            this.nrArgs = nrArgs;
        }

        public static DuckDBAggregateFunction getRandom() {
            return Randomly.fromOptions(DuckDBAggregateFunction.values());
        }

        public int getNrArgs() {
            return this.nrArgs;
        }
    }

    public static class DuckDBCastOperation
    extends NewUnaryPostfixOperatorNode<DuckDBExpression> {
        public DuckDBCastOperation(Node<DuckDBExpression> expr, final DuckDBSchema.DuckDBCompositeDataType type) {
            super(expr, new BinaryOperatorNode.Operator(){

                @Override
                public String getTextRepresentation() {
                    return "::" + type.toString();
                }
            });
        }
    }

    private static enum Expression {
        UNARY_POSTFIX,
        UNARY_PREFIX,
        BINARY_COMPARISON,
        BINARY_LOGICAL,
        BINARY_ARITHMETIC,
        CAST,
        FUNC,
        BETWEEN,
        CASE,
        IN,
        COLLATE,
        LIKE_ESCAPE;

    }
}

