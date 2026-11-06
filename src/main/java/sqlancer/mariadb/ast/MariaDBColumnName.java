/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mariadb.ast;

import sqlancer.mariadb.MariaDBSchema;
import sqlancer.mariadb.ast.MariaDBExpression;

public class MariaDBColumnName
implements MariaDBExpression {
    private final MariaDBSchema.MariaDBColumn column;

    public MariaDBColumnName(MariaDBSchema.MariaDBColumn column) {
        this.column = column;
    }

    public MariaDBSchema.MariaDBColumn getColumn() {
        return this.column;
    }
}

