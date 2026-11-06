/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.ast;

import sqlancer.mysql.MySQLSchema;
import sqlancer.mysql.ast.MySQLExpression;

public class MySQLTableReference
implements MySQLExpression {
    private final MySQLSchema.MySQLTable table;

    public MySQLTableReference(MySQLSchema.MySQLTable table) {
        this.table = table;
    }

    public MySQLSchema.MySQLTable getTable() {
        return this.table;
    }
}

