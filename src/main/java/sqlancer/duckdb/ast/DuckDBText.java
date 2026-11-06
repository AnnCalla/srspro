/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.duckdb.ast;

import sqlancer.common.ast.newast.Node;
import sqlancer.duckdb.ast.DuckDBExpression;

public class DuckDBText
implements Node<DuckDBExpression> {
    private final String onCondition;

    public DuckDBText(String condition) {
        this.onCondition = condition;
    }

    public String getString() {
        return this.onCondition;
    }
}

