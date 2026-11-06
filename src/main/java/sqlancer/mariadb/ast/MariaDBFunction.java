/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mariadb.ast;

import java.util.List;
import sqlancer.mariadb.ast.MariaDBExpression;
import sqlancer.mariadb.ast.MariaDBFunctionName;

public class MariaDBFunction
implements MariaDBExpression {
    private final MariaDBFunctionName func;
    private final List<MariaDBExpression> args;

    public MariaDBFunction(MariaDBFunctionName func, List<MariaDBExpression> args) {
        this.func = func;
        this.args = args;
    }

    public MariaDBFunctionName getFunc() {
        return this.func;
    }

    public List<MariaDBExpression> getArgs() {
        return this.args;
    }
}

