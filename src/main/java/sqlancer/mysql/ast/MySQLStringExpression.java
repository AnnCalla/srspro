/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.ast;

import sqlancer.mysql.ast.MySQLConstant;
import sqlancer.mysql.ast.MySQLExpression;

public class MySQLStringExpression
implements MySQLExpression {
    private final String str;
    private final MySQLConstant expectedValue;

    public MySQLStringExpression(String str, MySQLConstant expectedValue) {
        this.str = str;
        this.expectedValue = expectedValue;
    }

    public String getStr() {
        return this.str;
    }

    @Override
    public MySQLConstant getExpectedValue() {
        return this.expectedValue;
    }
}

