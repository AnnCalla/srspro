/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.ast;

import java.util.List;
import sqlancer.IgnoreMeException;
import sqlancer.mysql.ast.MySQLConstant;
import sqlancer.mysql.ast.MySQLExpression;

public class MySQLInOperation
implements MySQLExpression {
    private final MySQLExpression expr;
    private final List<MySQLExpression> listElements;
    private final boolean isTrue;

    public MySQLInOperation(MySQLExpression expr, List<MySQLExpression> listElements, boolean isTrue) {
        this.expr = expr;
        this.listElements = listElements;
        this.isTrue = isTrue;
    }

    public MySQLExpression getExpr() {
        return this.expr;
    }

    public List<MySQLExpression> getListElements() {
        return this.listElements;
    }

    @Override
    public MySQLConstant getExpectedValue() {
        MySQLConstant leftVal = this.expr.getExpectedValue();
        if (leftVal.isNull()) {
            return MySQLConstant.createNullConstant();
        }
        if (leftVal.isInt() && !leftVal.isSigned()) {
            throw new IgnoreMeException();
        }
        boolean isNull = false;
        for (MySQLExpression rightExpr : this.listElements) {
            MySQLConstant rightVal = rightExpr.getExpectedValue();
            if (rightVal.isInt() && !rightVal.isSigned()) {
                throw new IgnoreMeException();
            }
            MySQLConstant convertedRightVal = rightVal;
            MySQLConstant isEquals = leftVal.isEquals(convertedRightVal);
            if (isEquals.isNull()) {
                isNull = true;
                continue;
            }
            if (isEquals.getInt() != 1L) continue;
            return MySQLConstant.createBoolean(this.isTrue);
        }
        if (isNull) {
            return MySQLConstant.createNullConstant();
        }
        return MySQLConstant.createBoolean(!this.isTrue);
    }

    public boolean isTrue() {
        return this.isTrue;
    }
}

