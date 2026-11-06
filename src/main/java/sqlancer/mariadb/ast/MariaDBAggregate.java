/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mariadb.ast;

import sqlancer.mariadb.ast.MariaDBExpression;

public class MariaDBAggregate
implements MariaDBExpression {
    private final MariaDBExpression expr;
    private final MariaDBAggregateFunction aggr;

    public MariaDBAggregate(MariaDBExpression expr, MariaDBAggregateFunction aggr) {
        this.expr = expr;
        this.aggr = aggr;
    }

    public MariaDBExpression getExpr() {
        return this.expr;
    }

    public MariaDBAggregateFunction getAggr() {
        return this.aggr;
    }

    public static enum MariaDBAggregateFunction {
        COUNT;

    }
}

