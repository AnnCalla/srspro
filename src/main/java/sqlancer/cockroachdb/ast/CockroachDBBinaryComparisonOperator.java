/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.ast;

import sqlancer.Randomly;
import sqlancer.cockroachdb.ast.CockroachDBExpression;
import sqlancer.common.ast.BinaryOperatorNode;

public class CockroachDBBinaryComparisonOperator
extends BinaryOperatorNode<CockroachDBExpression, CockroachDBBinaryComparisonOperator.CockroachDBComparisonOperator>
implements CockroachDBExpression {
    public CockroachDBBinaryComparisonOperator(CockroachDBExpression left, CockroachDBExpression right, CockroachDBComparisonOperator op) {
        super(left, right, op);
    }

    public static enum CockroachDBComparisonOperator implements BinaryOperatorNode.Operator
    {
        EQUALS("="),
        GREATER(">"),
        GREATER_EQUALS(">="),
        SMALLER("<"),
        SMALLER_EQUALS("<="),
        NOT_EQUALS("!=");

        private String textRepr;

        private CockroachDBComparisonOperator(String textRepr) {
            this.textRepr = textRepr;
        }

        public static CockroachDBComparisonOperator getRandom() {
            return Randomly.fromOptions(CockroachDBComparisonOperator.values());
        }

        @Override
        public String getTextRepresentation() {
            return this.textRepr;
        }
    }
}

