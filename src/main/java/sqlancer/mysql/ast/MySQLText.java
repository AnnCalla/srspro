/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.ast;

import sqlancer.mysql.ast.MySQLExpression;

public class MySQLText
implements MySQLExpression {
    private final String text;

    public MySQLText(String text) {
        this.text = text;
    }

    public String getText() {
        return this.text;
    }
}

