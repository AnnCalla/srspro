/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.ast;

import sqlancer.Randomly;
import sqlancer.cockroachdb.ast.CockroachDBExpression;

public class CockroachDBBetweenOperation
implements CockroachDBExpression {
    private final CockroachDBExpression expr;
    private final CockroachDBExpression left;
    private final CockroachDBExpression right;
    private CockroachDBBetweenOperatorType type;

    public CockroachDBBetweenOperation(CockroachDBExpression expr, CockroachDBExpression left, CockroachDBExpression right, CockroachDBBetweenOperatorType type) {
        this.expr = expr;
        this.left = left;
        this.right = right;
        this.type = type;
    }

    public CockroachDBExpression getLeft() {
        return this.left;
    }

    public CockroachDBExpression getRight() {
        return this.right;
    }

    public CockroachDBExpression getExpr() {
        return this.expr;
    }

    public CockroachDBBetweenOperatorType getType() {
        return this.type;
    }

    public static enum CockroachDBBetweenOperatorType {
        BETWEEN("BETWEEN"),
        NOT_BETWEEN("NOT BETWEEN"),
        BETWEEN_SYMMETRIC("BETWEEN SYMMETRIC"),
        NOT_BETWEEN_SYMMETRIC("NOT BETWEEN SYMMETRIC");

        private String s;

        private CockroachDBBetweenOperatorType(String s) {
            this.s = s;
        }

        public String getStringRepresentation() {
            return this.s;
        }

        public static CockroachDBBetweenOperatorType getRandom() {
            return Randomly.fromOptions(CockroachDBBetweenOperatorType.values());
        }
    }
}

