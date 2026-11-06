/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.ast;

import sqlancer.Randomly;
import sqlancer.cockroachdb.ast.CockroachDBExpression;
import sqlancer.common.ast.BinaryOperatorNode;

public class CockroachDBBinaryLogicalOperation
extends BinaryOperatorNode<CockroachDBExpression, CockroachDBBinaryLogicalOperation.CockroachDBBinaryLogicalOperator>
implements CockroachDBExpression {
    public CockroachDBBinaryLogicalOperation(CockroachDBExpression left, CockroachDBExpression right, CockroachDBBinaryLogicalOperator op) {
        super(left, right, op);
    }

    public static enum CockroachDBBinaryLogicalOperator implements BinaryOperatorNode.Operator
    {
        AND("AND"),
        OR("OR");

        private String textRepr;

        private CockroachDBBinaryLogicalOperator(String textRepr) {
            this.textRepr = textRepr;
        }

        public static CockroachDBBinaryLogicalOperator getRandom() {
            return Randomly.fromOptions(CockroachDBBinaryLogicalOperator.values());
        }

        @Override
        public String getTextRepresentation() {
            return this.textRepr;
        }
    }
}

