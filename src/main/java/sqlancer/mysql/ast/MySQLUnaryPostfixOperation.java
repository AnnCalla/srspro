/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.ast;

import sqlancer.mysql.ast.MySQLConstant;
import sqlancer.mysql.ast.MySQLExpression;

public class MySQLUnaryPostfixOperation
implements MySQLExpression {
    private final MySQLExpression expression;
    private final UnaryPostfixOperator operator;
    private boolean negate;

    public MySQLUnaryPostfixOperation(MySQLExpression expr, UnaryPostfixOperator op, boolean negate) {
        this.expression = expr;
        this.operator = op;
        this.setNegate(negate);
    }

    public MySQLExpression getExpression() {
        return this.expression;
    }

    public UnaryPostfixOperator getOperator() {
        return this.operator;
    }

    public boolean isNegated() {
        return this.negate;
    }

    public void setNegate(boolean negate) {
        this.negate = negate;
    }

    @Override
    public MySQLConstant getExpectedValue() {
        boolean val;
        MySQLConstant expectedValue = this.expression.getExpectedValue();
        switch (this.operator) {
            case IS_NULL: {
                val = expectedValue.isNull();
                break;
            }
            case IS_FALSE: {
                val = !expectedValue.isNull() && !expectedValue.asBooleanNotNull();
                break;
            }
            case IS_TRUE: {
                val = !expectedValue.isNull() && expectedValue.asBooleanNotNull();
                break;
            }
            default: {
                throw new AssertionError((Object)this.operator);
            }
        }
        if (this.negate) {
            val = !val;
        }
        return MySQLConstant.createIntConstant(val ? 1L : 0L);
    }

    public static enum UnaryPostfixOperator {
        IS_NULL,
        IS_TRUE,
        IS_FALSE;

    }
}

