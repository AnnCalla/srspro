/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.ast;

import sqlancer.tidb.ast.TiDBExpression;

public class TiDBText
implements TiDBExpression {
    private final String text;

    public TiDBText(String text) {
        this.text = text;
    }

    public String getText() {
        return this.text;
    }
}

