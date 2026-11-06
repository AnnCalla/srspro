/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.ast;

import sqlancer.tidb.ast.TiDBExpression;

public class TiDBCastOperation
implements TiDBExpression {
    private final TiDBExpression expr;
    private final String type;

    public TiDBCastOperation(TiDBExpression expr, String type) {
        this.expr = expr;
        this.type = type;
    }

    public TiDBExpression getExpr() {
        return this.expr;
    }

    public String getType() {
        return this.type;
    }
}

