/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mariadb.ast;

import sqlancer.Randomly;
import sqlancer.mariadb.ast.MariaDBExpression;

public class MariaDBPostfixUnaryOperation
implements MariaDBExpression {
    private MariaDBPostfixUnaryOperator operator;
    private MariaDBExpression randomWhereCondition;

    public MariaDBPostfixUnaryOperation(MariaDBPostfixUnaryOperator operator, MariaDBExpression randomWhereCondition) {
        this.operator = operator;
        this.randomWhereCondition = randomWhereCondition;
    }

    public MariaDBPostfixUnaryOperator getOperator() {
        return this.operator;
    }

    public MariaDBExpression getRandomWhereCondition() {
        return this.randomWhereCondition;
    }

    public static enum MariaDBPostfixUnaryOperator {
        IS_TRUE("IS TRUE"),
        IS_FALSE("IS FALSE"),
        IS_NULL("IS NULL"),
        IS_NOT_NULL("IS NOT NULL");

        private final String textRepr;

        private MariaDBPostfixUnaryOperator(String textRepr) {
            this.textRepr = textRepr;
        }

        public String getTextRepresentation() {
            return this.textRepr;
        }

        public static MariaDBPostfixUnaryOperator getRandom() {
            return Randomly.fromOptions(MariaDBPostfixUnaryOperator.values());
        }
    }
}

