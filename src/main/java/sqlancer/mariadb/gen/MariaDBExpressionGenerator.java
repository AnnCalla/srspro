/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mariadb.gen;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import sqlancer.Randomly;
import sqlancer.SQLConnection;
import sqlancer.StateToReproduce;
import sqlancer.mariadb.MariaDBSchema;
import sqlancer.mariadb.ast.MariaDBBinaryOperator;
import sqlancer.mariadb.ast.MariaDBColumnName;
import sqlancer.mariadb.ast.MariaDBConstant;
import sqlancer.mariadb.ast.MariaDBExpression;
import sqlancer.mariadb.ast.MariaDBFunction;
import sqlancer.mariadb.ast.MariaDBFunctionName;
import sqlancer.mariadb.ast.MariaDBInOperation;
import sqlancer.mariadb.ast.MariaDBPostfixUnaryOperation;
import sqlancer.mariadb.ast.MariaDBUnaryPrefixOperation;

public class MariaDBExpressionGenerator {
    private final Randomly r;
    private List<MariaDBSchema.MariaDBColumn> columns = new ArrayList<MariaDBSchema.MariaDBColumn>();

    public MariaDBExpressionGenerator(Randomly r) {
        this.r = r;
    }

    public static MariaDBConstant getRandomConstant(Randomly r) {
        MariaDBSchema.MariaDBDataType option = Randomly.fromOptions(MariaDBSchema.MariaDBDataType.values());
        return MariaDBExpressionGenerator.getRandomConstant(r, option);
    }

    public static MariaDBConstant getRandomConstant(Randomly r, MariaDBSchema.MariaDBDataType option) throws AssertionError {
        if (Randomly.getBooleanWithSmallProbability()) {
            return MariaDBConstant.createNullConstant();
        }
        switch (option) {
            case REAL: {
                return MariaDBConstant.createIntConstant(r.getInteger());
            }
            case INT: {
                return MariaDBConstant.createIntConstant(r.getInteger());
            }
            case VARCHAR: {
                return MariaDBConstant.createTextConstant(r.getString());
            }
            case BOOLEAN: {
                return MariaDBConstant.createBooleanConstant(Randomly.getBoolean());
            }
        }
        throw new AssertionError((Object)option);
    }

    public MariaDBExpressionGenerator setColumns(List<MariaDBSchema.MariaDBColumn> columns) {
        this.columns = columns;
        return this;
    }

    public MariaDBExpressionGenerator setCon(SQLConnection con) {
        return this;
    }

    public MariaDBExpressionGenerator setState(StateToReproduce state) {
        return this;
    }

    public MariaDBExpression getRandomExpression(int depth) {
        if (depth >= 3 || Randomly.getBoolean()) {
            if (Randomly.getBoolean() || this.columns.isEmpty()) {
                return MariaDBExpressionGenerator.getRandomConstant(this.r);
            }
            return this.getRandomColumn();
        }
        ArrayList<ExpressionType> expressionTypes = new ArrayList<ExpressionType>(Arrays.asList(ExpressionType.values()));
        if (this.columns.isEmpty()) {
            expressionTypes.remove((Object)ExpressionType.COLUMN);
        }
        ExpressionType expressionType = Randomly.fromList(expressionTypes);
        switch (expressionType) {
            case COLUMN: {
                return this.getRandomColumn();
            }
            case LITERAL: {
                return MariaDBExpressionGenerator.getRandomConstant(this.r);
            }
            case BINARY_COMPARISON: {
                return new MariaDBBinaryOperator(this.getRandomExpression(depth + 1), this.getRandomExpression(depth + 1), MariaDBBinaryOperator.MariaDBBinaryComparisonOperator.getRandom());
            }
            case UNARY_PREFIX_OPERATOR: {
                return new MariaDBUnaryPrefixOperation(this.getRandomExpression(depth + 1), MariaDBUnaryPrefixOperation.MariaDBUnaryPrefixOperator.getRandom());
            }
            case UNARY_POSTFIX_OPERATOR: {
                return new MariaDBPostfixUnaryOperation(MariaDBPostfixUnaryOperation.MariaDBPostfixUnaryOperator.getRandom(), this.getRandomExpression(depth + 1));
            }
            case FUNCTION: {
                MariaDBFunctionName func = MariaDBFunctionName.getRandom();
                return new MariaDBFunction(func, this.getArgs(func, depth + 1));
            }
            case IN: {
                return new MariaDBInOperation(this.getRandomExpression(depth + 1), this.getSmallNumberRandomExpressions(depth + 1), Randomly.getBoolean());
            }
        }
        throw new AssertionError((Object)expressionType);
    }

    private List<MariaDBExpression> getSmallNumberRandomExpressions(int depth) {
        ArrayList<MariaDBExpression> expressions = new ArrayList<MariaDBExpression>();
        for (int i = 0; i < Randomly.smallNumber() + 1; ++i) {
            expressions.add(this.getRandomExpression(depth + 1));
        }
        return expressions;
    }

    private List<MariaDBExpression> getArgs(MariaDBFunctionName func, int depth) {
        int i;
        ArrayList<MariaDBExpression> expressions = new ArrayList<MariaDBExpression>();
        for (i = 0; i < func.getNrArgs(); ++i) {
            expressions.add(this.getRandomExpression(depth + 1));
        }
        if (func.isVariadic()) {
            for (i = 0; i < Randomly.smallNumber(); ++i) {
                expressions.add(this.getRandomExpression(depth + 1));
            }
        }
        return expressions;
    }

    private MariaDBExpression getRandomColumn() {
        MariaDBSchema.MariaDBColumn randomColumn = Randomly.fromList(this.columns);
        return new MariaDBColumnName(randomColumn);
    }

    public MariaDBExpression getRandomExpression() {
        return this.getRandomExpression(0);
    }

    private static enum ExpressionType {
        LITERAL,
        COLUMN,
        BINARY_COMPARISON,
        UNARY_POSTFIX_OPERATOR,
        UNARY_PREFIX_OPERATOR,
        FUNCTION,
        IN;

    }
}

