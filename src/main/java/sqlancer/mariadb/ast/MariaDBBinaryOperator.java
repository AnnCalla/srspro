/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mariadb.ast;

import java.util.Random;
import sqlancer.Randomly;
import sqlancer.mariadb.ast.MariaDBExpression;

public class MariaDBBinaryOperator
implements MariaDBExpression {
    private MariaDBExpression left;
    private MariaDBExpression right;
    private MariaDBBinaryComparisonOperator op;

    public MariaDBBinaryOperator(MariaDBExpression left, MariaDBExpression right, MariaDBBinaryComparisonOperator op) {
        this.left = left;
        this.right = right;
        this.op = op;
    }

    public MariaDBExpression getLeft() {
        return this.left;
    }

    public MariaDBExpression getRight() {
        return this.right;
    }

    public MariaDBBinaryComparisonOperator getOp() {
        return this.op;
    }

    public static enum MariaDBBinaryComparisonOperator {
        NOT_EQUAL("!="),
        LESS_THAN("<"),
        EQUALS("="),
        GREATER_THAN(">"),
        GREATER_THAN_EQUAL(">="),
        LIKE("LIKE"),
        RLIKE("RLIKE"),
        REGEXP("REGEXP"),
        AND("AND"),
        OR("OR"),
        XOR("XOR"),
        BITWISE_AND("&"),
        LEFT_SHIFT("<<"),
        RIGHT_SHIFT(">>"),
        BITWISE_XOR("^"),
        BITWISE_OR("|");

        private String op;

        private MariaDBBinaryComparisonOperator(String op) {
            this.op = op;
        }

        public String getTextRepresentation() {
            return this.op;
        }

        public static MariaDBBinaryComparisonOperator getRandom() {
            return Randomly.fromOptions(MariaDBBinaryComparisonOperator.values());
        }

        public static MariaDBBinaryComparisonOperator getRandomMy() {
            MariaDBBinaryComparisonOperator[] subset = new MariaDBBinaryComparisonOperator[]{NOT_EQUAL, LESS_THAN, EQUALS, GREATER_THAN, GREATER_THAN_EQUAL};
            Random random = new Random();
            return subset[random.nextInt(subset.length)];
        }
    }
}

