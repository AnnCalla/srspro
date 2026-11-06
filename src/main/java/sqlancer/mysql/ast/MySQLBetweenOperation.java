/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.ast;

import sqlancer.IgnoreMeException;
import sqlancer.mysql.ast.MySQLBinaryComparisonOperation;
import sqlancer.mysql.ast.MySQLBinaryLogicalOperation;
import sqlancer.mysql.ast.MySQLComputableFunction;
import sqlancer.mysql.ast.MySQLConstant;
import sqlancer.mysql.ast.MySQLExpression;

public class MySQLBetweenOperation
implements MySQLExpression {
    private final MySQLExpression expr;
    private final MySQLExpression left;
    private final MySQLExpression right;

    public MySQLBetweenOperation(MySQLExpression expr, MySQLExpression left, MySQLExpression right) {
        this.expr = expr;
        this.left = left;
        this.right = right;
    }

    public MySQLExpression getExpr() {
        return this.expr;
    }

    public MySQLExpression getLeft() {
        return this.left;
    }

    public MySQLExpression getRight() {
        return this.right;
    }

    @Override
    public MySQLConstant getExpectedValue() {
        MySQLExpression[] arr = new MySQLExpression[]{this.left, this.right, this.expr};
        MySQLConstant convertedExpr = MySQLComputableFunction.castToMostGeneralType(this.expr.getExpectedValue(), arr);
        MySQLConstant convertedLeft = MySQLComputableFunction.castToMostGeneralType(this.left.getExpectedValue(), arr);
        MySQLConstant convertedRight = MySQLComputableFunction.castToMostGeneralType(this.right.getExpectedValue(), arr);
        if (convertedLeft.isInt() && convertedLeft.getInt() < 0L || convertedRight.isInt() && convertedRight.getInt() < 0L || convertedExpr.isInt() && convertedExpr.getInt() < 0L) {
            throw new IgnoreMeException();
        }
        MySQLBinaryComparisonOperation leftComparison = new MySQLBinaryComparisonOperation(convertedLeft, convertedExpr, MySQLBinaryComparisonOperation.BinaryComparisonOperator.LESS_EQUALS);
        MySQLBinaryComparisonOperation rightComparison = new MySQLBinaryComparisonOperation(convertedExpr, convertedRight, MySQLBinaryComparisonOperation.BinaryComparisonOperator.LESS_EQUALS);
        MySQLBinaryLogicalOperation andOperation = new MySQLBinaryLogicalOperation(leftComparison, rightComparison, MySQLBinaryLogicalOperation.MySQLBinaryLogicalOperator.AND);
        return andOperation.getExpectedValue();
    }
}

