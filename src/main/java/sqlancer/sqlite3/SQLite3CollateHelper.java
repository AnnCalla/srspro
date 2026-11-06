/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3;

import sqlancer.sqlite3.ast.SQLite3Expression;
import sqlancer.sqlite3.ast.SQLite3UnaryOperation;

public final class SQLite3CollateHelper {
    private SQLite3CollateHelper() {
    }

    public static boolean shouldGetSubexpressionAffinity(SQLite3Expression expression) {
        return expression instanceof SQLite3UnaryOperation && ((SQLite3UnaryOperation)expression).getOperation() == SQLite3UnaryOperation.UnaryOperator.PLUS || expression instanceof SQLite3Expression.Cast || expression instanceof SQLite3Expression.SQLite3ColumnName;
    }
}

