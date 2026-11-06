/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.ast;

import sqlancer.Randomly;
import sqlancer.mysql.ast.MySQLConstant;
import sqlancer.mysql.ast.MySQLExpression;

public class MySQLOrderByTerm
implements MySQLExpression {
    private final MySQLOrder order;
    private final MySQLExpression expr;

    public MySQLOrderByTerm(MySQLExpression expr, MySQLOrder order) {
        this.expr = expr;
        this.order = order;
    }

    public MySQLOrder getOrder() {
        return this.order;
    }

    public MySQLExpression getExpr() {
        return this.expr;
    }

    @Override
    public MySQLConstant getExpectedValue() {
        throw new AssertionError(this);
    }

    public static enum MySQLOrder {
        ASC,
        DESC;


        public static MySQLOrder getRandomOrder() {
            return Randomly.fromOptions(MySQLOrder.values());
        }
    }
}

