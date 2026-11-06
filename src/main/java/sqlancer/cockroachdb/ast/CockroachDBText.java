/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.ast;

import sqlancer.cockroachdb.ast.CockroachDBExpression;

public class CockroachDBText
implements CockroachDBExpression {
    private final String onCondition;

    public CockroachDBText(String condition) {
        this.onCondition = condition;
    }

    public String getString() {
        return this.onCondition;
    }
}

