/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mariadb.ast;

import java.util.List;
import sqlancer.mariadb.ast.MariaDBExpression;

public class MariaDBInOperation
implements MariaDBExpression {
    private final MariaDBExpression expr;
    private final List<MariaDBExpression> list;
    private final boolean negated;

    public MariaDBInOperation(MariaDBExpression expr, List<MariaDBExpression> list, boolean negated) {
        this.expr = expr;
        this.list = list;
        this.negated = negated;
    }

    public MariaDBExpression getExpr() {
        return this.expr;
    }

    public List<MariaDBExpression> getList() {
        return this.list;
    }

    public boolean isNegated() {
        return this.negated;
    }
}

