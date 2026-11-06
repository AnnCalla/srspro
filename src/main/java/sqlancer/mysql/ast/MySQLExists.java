/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.ast;

import sqlancer.mysql.ast.MySQLConstant;
import sqlancer.mysql.ast.MySQLExpression;

public class MySQLExists
implements MySQLExpression {
    private final MySQLExpression expr;
    private final MySQLConstant expected;

    public MySQLExists(MySQLExpression expr, MySQLConstant expectedValue) {
        this.expr = expr;
        this.expected = expectedValue;
    }

    public MySQLExists(MySQLExpression expr) {
        this.expr = expr;
        this.expected = expr.getExpectedValue();
        if (this.expected == null) {
            throw new AssertionError();
        }
    }

    public MySQLExpression getExpr() {
        return this.expr;
    }

    @Override
    public MySQLConstant getExpectedValue() {
        return this.expected;
    }
}

