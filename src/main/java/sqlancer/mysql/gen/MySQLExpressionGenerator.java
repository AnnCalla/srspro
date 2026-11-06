/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.gen;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.common.gen.UntypedExpressionGenerator;
import sqlancer.mysql.MySQLBugs;
import sqlancer.mysql.MySQLGlobalState;
import sqlancer.mysql.MySQLSchema;
import sqlancer.mysql.ast.MySQLBetweenOperation;
import sqlancer.mysql.ast.MySQLBinaryComparisonOperation;
import sqlancer.mysql.ast.MySQLBinaryLogicalOperation;
import sqlancer.mysql.ast.MySQLBinaryOperation;
import sqlancer.mysql.ast.MySQLCastOperation;
import sqlancer.mysql.ast.MySQLColumnReference;
import sqlancer.mysql.ast.MySQLComputableFunction;
import sqlancer.mysql.ast.MySQLConstant;
import sqlancer.mysql.ast.MySQLExists;
import sqlancer.mysql.ast.MySQLExpression;
import sqlancer.mysql.ast.MySQLInOperation;
import sqlancer.mysql.ast.MySQLOrderByTerm;
import sqlancer.mysql.ast.MySQLStringExpression;
import sqlancer.mysql.ast.MySQLText;
import sqlancer.mysql.ast.MySQLUnaryPostfixOperation;
import sqlancer.mysql.ast.MySQLUnaryPrefixOperation;

public class MySQLExpressionGenerator
extends UntypedExpressionGenerator<MySQLExpression, MySQLSchema.MySQLColumn> {
    private final MySQLGlobalState state;
    private MySQLSchema.MySQLRowValue rowVal;

    public MySQLExpressionGenerator(MySQLGlobalState state) {
        this.state = state;
    }

    public MySQLExpressionGenerator setRowVal(MySQLSchema.MySQLRowValue rowVal) {
        this.rowVal = rowVal;
        return this;
    }

    @Override
    public MySQLExpression generateExpression(int depth) {
        if (depth >= this.state.getOptions().getMaxExpressionDepth()) {
            return (MySQLExpression)this.generateLeafNode();
        }
        switch (Randomly.fromOptions(Actions.values())) {
            case COLUMN: {
                return this.generateColumn();
            }
            case LITERAL: {
                return this.generateConstant();
            }
            case UNARY_PREFIX_OPERATION: {
                MySQLExpression subExpr = this.generateExpression(depth + 1);
                MySQLUnaryPrefixOperation.MySQLUnaryPrefixOperator random = MySQLUnaryPrefixOperation.MySQLUnaryPrefixOperator.getRandom();
                return new MySQLUnaryPrefixOperation(subExpr, random);
            }
            case UNARY_POSTFIX: {
                return new MySQLUnaryPostfixOperation(this.generateExpression(depth + 1), Randomly.fromOptions(MySQLUnaryPostfixOperation.UnaryPostfixOperator.values()), Randomly.getBoolean());
            }
            case COMPUTABLE_FUNCTION: {
                return this.getComputableFunction(depth + 1);
            }
            case BINARY_LOGICAL_OPERATOR: {
                return new MySQLBinaryLogicalOperation(this.generateExpression(depth + 1), this.generateExpression(depth + 1), MySQLBinaryLogicalOperation.MySQLBinaryLogicalOperator.getRandom());
            }
            case BINARY_COMPARISON_OPERATION: {
                return new MySQLBinaryComparisonOperation(this.generateExpression(depth + 1), this.generateExpression(depth + 1), MySQLBinaryComparisonOperation.BinaryComparisonOperator.getRandom());
            }
            case CAST: {
                return new MySQLCastOperation(this.generateExpression(depth + 1), MySQLCastOperation.CastType.getRandom());
            }
            case IN_OPERATION: {
                MySQLExpression expr = this.generateExpression(depth + 1);
                ArrayList<MySQLExpression> rightList = new ArrayList<MySQLExpression>();
                for (int i = 0; i < 1 + Randomly.smallNumber(); ++i) {
                    rightList.add(this.generateExpression(depth + 1));
                }
                return new MySQLInOperation(expr, rightList, Randomly.getBoolean());
            }
            case BINARY_OPERATION: {
                if (MySQLBugs.bug99135) {
                    throw new IgnoreMeException();
                }
                return new MySQLBinaryOperation(this.generateExpression(depth + 1), this.generateExpression(depth + 1), MySQLBinaryOperation.MySQLBinaryOperator.getRandom());
            }
            case EXISTS: {
                return this.getExists();
            }
            case BETWEEN_OPERATOR: {
                if (MySQLBugs.bug99181) {
                    throw new IgnoreMeException();
                }
                return new MySQLBetweenOperation(this.generateExpression(depth + 1), this.generateExpression(depth + 1), this.generateExpression(depth + 1));
            }
        }
        throw new AssertionError();
    }

    private MySQLExpression getExists() {
        if (Randomly.getBoolean()) {
            return new MySQLExists(new MySQLStringExpression("SELECT 1", MySQLConstant.createTrue()));
        }
        return new MySQLExists(new MySQLStringExpression("SELECT 1 wHERE FALSE", MySQLConstant.createFalse()));
    }

    private MySQLExpression getComputableFunction(int depth) {
        MySQLComputableFunction.MySQLFunction func = MySQLComputableFunction.MySQLFunction.getRandomFunction();
        int nrArgs = func.getNrArgs();
        if (func.isVariadic()) {
            nrArgs += Randomly.smallNumber();
        }
        MySQLExpression[] args = new MySQLExpression[nrArgs];
        for (int i = 0; i < args.length; ++i) {
            args[i] = this.generateExpression(depth + 1);
        }
        return new MySQLComputableFunction(func, args);
    }

    @Override
    public MySQLExpression generateConstant() {
        ConstantType[] values = this.state.usesPQS() ? ConstantType.valuesPQS() : ConstantType.values();
        switch (Randomly.fromOptions(values)) {
            case INT: {
                return MySQLConstant.createIntConstant((int)this.randomIntConstant());
            }
            case NULL: {
                return MySQLConstant.createNullConstant();
            }
            case STRING: {
                String string = this.state.getRandomly().getString().replace("\\", "").replace("\n", "");
                return MySQLConstant.createStringConstant(string);
            }
            case DOUBLE: {
                return new MySQLConstant.MySQLDoubleConstant(this.randomDoubleConstant());
            }
        }
        throw new AssertionError();
    }

    private long randomIntConstant() {
        switch (this.state.getRandomly().getintMintoMax(0, 9)) {
            case 0: 
            case 1: 
            case 2: 
            case 3: 
            case 4: {
                return this.state.getRandomly().getintMintoMax(1, 100);
            }
            case 5: {
                return -this.state.getRandomly().getintMintoMax(1, 100);
            }
            case 6: {
                return 0L;
            }
            case 7: {
                return Randomly.fromOptions((long)Integer.MAX_VALUE, (long)Integer.MIN_VALUE, 0x7FFFFFFEL, -2147483647L);
            }
        }
        return this.state.getRandomly().getInteger();
    }

    private double randomDoubleConstant() {
        switch (this.state.getRandomly().getintMintoMax(0, 9)) {
            case 0: 
            case 1: 
            case 2: 
            case 3: {
                return this.state.getRandomly().getintMintoMax(1, 100);
            }
            case 4: {
                return -this.state.getRandomly().getintMintoMax(1, 100);
            }
            case 5: {
                return (double)this.state.getRandomly().getintMintoMax(0, 100) + this.state.getRandomly().getDouble();
            }
            case 6: {
                return -((double)this.state.getRandomly().getintMintoMax(0, 100) + this.state.getRandomly().getDouble());
            }
            case 7: {
                return this.state.getRandomly().getDouble() * 1.0E10;
            }
        }
        return this.state.getRandomly().getDouble();
    }

    @Override
    protected MySQLExpression generateColumn() {
        MySQLSchema.MySQLColumn c = (MySQLSchema.MySQLColumn)Randomly.fromList(this.columns);
        MySQLConstant val = this.rowVal == null ? null : (MySQLConstant)this.rowVal.getValues().get(c);
        return MySQLColumnReference.create(c, val);
    }

    @Override
    public MySQLExpression negatePredicate(MySQLExpression predicate) {
        return new MySQLUnaryPrefixOperation(predicate, MySQLUnaryPrefixOperation.MySQLUnaryPrefixOperator.NOT);
    }

    @Override
    public MySQLExpression isNull(MySQLExpression expr) {
        return new MySQLUnaryPostfixOperation(expr, MySQLUnaryPostfixOperation.UnaryPostfixOperator.IS_NULL, false);
    }

    @Override
    public List<MySQLExpression> generateOrderBys() {
        List<MySQLExpression> expressions = super.generateOrderBys();
        ArrayList<MySQLExpression> newOrderBys = new ArrayList<MySQLExpression>();
        for (MySQLExpression expr : expressions) {
            if (Randomly.getBoolean()) {
                MySQLOrderByTerm newExpr = new MySQLOrderByTerm(expr, MySQLOrderByTerm.MySQLOrder.getRandomOrder());
                newOrderBys.add(newExpr);
                continue;
            }
            newOrderBys.add(expr);
        }
        return newOrderBys;
    }

    public MySQLText generateOnExpression(MySQLSchema.MySQLColumn randomColumn, List<MySQLSchema.MySQLTable> tables, MySQLSchema.MySQLTable jointable) {
        MySQLText onclause = new MySQLText(null);
        ArrayList columns = new ArrayList();
        if (tables.size() >= 1) {
            MySQLSchema.MySQLTable table = Randomly.fromList(tables);
            columns.addAll(table.getColumns());
            Random random = new Random();
            int randomIndex = random.nextInt(columns.size());
            MySQLSchema.MySQLColumn joinColumn = (MySQLSchema.MySQLColumn)columns.get(randomIndex);
            onclause = new MySQLText(jointable.getName() + "." + randomColumn.getName() + " = " + table.getName() + "." + joinColumn.getName());
        }
        return onclause;
    }

    private static enum ConstantType {
        INT,
        NULL,
        STRING,
        DOUBLE;


        public static ConstantType[] valuesPQS() {
            return new ConstantType[]{INT, NULL, STRING};
        }
    }

    private static enum Actions {
        COLUMN,
        LITERAL,
        UNARY_PREFIX_OPERATION,
        UNARY_POSTFIX,
        COMPUTABLE_FUNCTION,
        BINARY_LOGICAL_OPERATOR,
        BINARY_COMPARISON_OPERATION,
        CAST,
        IN_OPERATION,
        BINARY_OPERATION,
        EXISTS,
        BETWEEN_OPERATOR;

    }
}

