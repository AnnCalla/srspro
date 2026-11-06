/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.ast;

import sqlancer.mysql.ast.MySQLConstant;

public interface MySQLExpression {
    default public MySQLConstant getExpectedValue() {
        throw new AssertionError((Object)"PQS not supported for this operator");
    }
}

