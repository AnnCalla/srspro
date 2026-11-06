/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.ast;

import java.util.List;
import sqlancer.Randomly;
import sqlancer.cockroachdb.ast.CockroachDBExpression;

public class CockroachDBMultiValuedComparison
implements CockroachDBExpression {
    private CockroachDBExpression left;
    private List<CockroachDBExpression> right;
    private MultiValuedComparisonType type;
    private MultiValuedComparisonOperator op;

    public CockroachDBMultiValuedComparison(CockroachDBExpression left, List<CockroachDBExpression> right, MultiValuedComparisonType type, MultiValuedComparisonOperator op) {
        this.left = left;
        this.right = right;
        this.type = type;
        this.op = op;
    }

    public CockroachDBExpression getLeft() {
        return this.left;
    }

    public MultiValuedComparisonOperator getOp() {
        return this.op;
    }

    public List<CockroachDBExpression> getRight() {
        return this.right;
    }

    public MultiValuedComparisonType getType() {
        return this.type;
    }

    public static enum MultiValuedComparisonOperator {
        SMALLER("<"),
        GREATER(">"),
        EQUALS("="),
        SMALLER_EQUALS("<="),
        GREATER_EQUALS(">="),
        NOT_EQUALS("!=");

        private String stringRepr;

        private MultiValuedComparisonOperator(String stringRepr) {
            this.stringRepr = stringRepr;
        }

        public String getStringRepr() {
            return this.stringRepr;
        }

        public static MultiValuedComparisonOperator getRandomGenericComparisonOperator() {
            return Randomly.fromOptions(SMALLER, GREATER);
        }
    }

    public static enum MultiValuedComparisonType {
        ANY,
        SOME,
        ALL;


        public static MultiValuedComparisonType getRandom() {
            return Randomly.fromOptions(MultiValuedComparisonType.values());
        }
    }
}

