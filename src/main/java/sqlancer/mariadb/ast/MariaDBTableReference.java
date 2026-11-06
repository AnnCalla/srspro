/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mariadb.ast;

import sqlancer.mariadb.MariaDBSchema;
import sqlancer.mariadb.ast.MariaDBExpression;

public class MariaDBTableReference
implements MariaDBExpression {
    private final MariaDBSchema.MariaDBTable table;

    public MariaDBTableReference(MariaDBSchema.MariaDBTable table) {
        this.table = table;
    }

    public MariaDBSchema.MariaDBTable getTable() {
        return this.table;
    }
}

