/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.ast;

import sqlancer.mysql.ast.MySQLConstant;
import sqlancer.mysql.ast.MySQLExpression;

public class MySQLCastOperation
implements MySQLExpression {
    private final MySQLExpression expr;
    private final CastType type;

    public MySQLCastOperation(MySQLExpression expr, CastType type) {
        this.expr = expr;
        this.type = type;
    }

    public MySQLExpression getExpr() {
        return this.expr;
    }

    public CastType getType() {
        return this.type;
    }

    @Override
    public MySQLConstant getExpectedValue() {
        return this.expr.getExpectedValue().castAs(this.type);
    }

    public static enum CastType {
        SIGNED,
        UNSIGNED;


        public static CastType getRandom() {
            return SIGNED;
        }
    }
}

