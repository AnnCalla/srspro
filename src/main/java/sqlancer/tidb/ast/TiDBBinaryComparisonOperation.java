/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.ast;

import sqlancer.Randomly;
import sqlancer.common.ast.BinaryOperatorNode;
import sqlancer.tidb.ast.TiDBExpression;

public class TiDBBinaryComparisonOperation
extends BinaryOperatorNode<TiDBExpression, TiDBBinaryComparisonOperation.TiDBComparisonOperator>
implements TiDBExpression {
    public TiDBBinaryComparisonOperation(TiDBExpression left, TiDBExpression right, TiDBComparisonOperator op) {
        super(left, right, op);
    }

    public static enum TiDBComparisonOperator implements BinaryOperatorNode.Operator
    {
        EQUALS("="),
        GREATER(">"),
        GREATER_EQUALS(">="),
        SMALLER("<"),
        SMALLER_EQUALS("<="),
        NOT_EQUALS("!=");

        private String textRepr;

        private TiDBComparisonOperator(String textRepr) {
            this.textRepr = textRepr;
        }

        public static TiDBComparisonOperator getRandom() {
            return Randomly.fromOptions(TiDBComparisonOperator.values());
        }

        @Override
        public String getTextRepresentation() {
            return this.textRepr;
        }
    }
}

