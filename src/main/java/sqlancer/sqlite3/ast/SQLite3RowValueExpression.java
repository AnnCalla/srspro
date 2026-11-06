/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.ast;

import java.util.List;
import sqlancer.sqlite3.ast.SQLite3Expression;
import sqlancer.sqlite3.schema.SQLite3Schema;

public class SQLite3RowValueExpression
extends SQLite3Expression {
    private final List<SQLite3Expression> expressions;

    public SQLite3RowValueExpression(List<SQLite3Expression> expressions) {
        this.expressions = expressions;
    }

    public List<SQLite3Expression> getExpressions() {
        return this.expressions;
    }

    @Override
    public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
        for (SQLite3Expression expr : this.expressions) {
            SQLite3Schema.SQLite3Column.SQLite3CollateSequence collate = expr.getExplicitCollateSequence();
            if (collate == null) continue;
            return collate;
        }
        return null;
    }
}

