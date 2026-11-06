/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mariadb.ast;

import sqlancer.Randomly;
import sqlancer.mariadb.ast.MariaDBExpression;

public class MariaDBUnaryPrefixOperation
implements MariaDBExpression {
    private MariaDBExpression expr;
    private MariaDBUnaryPrefixOperator op;

    public MariaDBUnaryPrefixOperation(MariaDBExpression expr, MariaDBUnaryPrefixOperator op) {
        this.expr = expr;
        this.op = op;
    }

    public MariaDBExpression getExpr() {
        return this.expr;
    }

    public MariaDBUnaryPrefixOperator getOp() {
        return this.op;
    }

    public static enum MariaDBUnaryPrefixOperator {
        PLUS("+"),
        MINUS("-");

        String textRepresentation;

        private MariaDBUnaryPrefixOperator(String textRepresentation) {
            this.textRepresentation = textRepresentation;
        }

        public static MariaDBUnaryPrefixOperator getRandom() {
            return Randomly.fromOptions(MariaDBUnaryPrefixOperator.values());
        }
    }
}

