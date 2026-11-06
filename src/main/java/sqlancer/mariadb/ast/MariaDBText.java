/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mariadb.ast;

import sqlancer.mariadb.ast.MariaDBExpression;

public class MariaDBText
implements MariaDBExpression {
    private final MariaDBExpression expr;
    private final String text;
    private final boolean prefix;

    public MariaDBText(MariaDBExpression expr, String text, boolean prefix) {
        this.expr = expr;
        this.text = text;
        this.prefix = prefix;
    }

    public MariaDBExpression getExpr() {
        return this.expr;
    }

    public String getText() {
        return this.text;
    }

    public boolean isPrefix() {
        return this.prefix;
    }
}

