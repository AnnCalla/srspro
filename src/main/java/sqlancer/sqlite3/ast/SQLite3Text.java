/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.ast;

import sqlancer.common.ast.newast.Node;
import sqlancer.sqlite3.ast.SQLite3Expression;

public class SQLite3Text
implements Node<SQLite3Expression> {
    private final String onCondition;

    public SQLite3Text(String condition) {
        this.onCondition = condition;
    }

    public String getString() {
        return this.onCondition;
    }
}

