/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.ast;

import sqlancer.mysql.MySQLSchema;
import sqlancer.mysql.ast.MySQLConstant;
import sqlancer.mysql.ast.MySQLExpression;

public class MySQLColumnReference
implements MySQLExpression {
    private final MySQLSchema.MySQLColumn column;
    private final MySQLConstant value;

    public MySQLColumnReference(MySQLSchema.MySQLColumn column, MySQLConstant value) {
        this.column = column;
        this.value = value;
    }

    public static MySQLColumnReference create(MySQLSchema.MySQLColumn column, MySQLConstant value) {
        return new MySQLColumnReference(column, value);
    }

    public MySQLSchema.MySQLColumn getColumn() {
        return this.column;
    }

    public MySQLConstant getValue() {
        return this.value;
    }

    @Override
    public MySQLConstant getExpectedValue() {
        return this.value;
    }
}

