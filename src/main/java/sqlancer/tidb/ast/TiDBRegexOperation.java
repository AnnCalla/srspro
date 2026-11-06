/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.ast;

import sqlancer.Randomly;
import sqlancer.common.ast.BinaryOperatorNode;
import sqlancer.tidb.ast.TiDBExpression;

public class TiDBRegexOperation
extends BinaryOperatorNode<TiDBExpression, TiDBRegexOperation.TiDBRegexOperator>
implements TiDBExpression {
    public TiDBRegexOperation(TiDBExpression left, TiDBExpression right, TiDBRegexOperator op) {
        super(left, right, op);
    }

    public static enum TiDBRegexOperator implements BinaryOperatorNode.Operator
    {
        LIKE("LIKE"),
        NOT_LIKE("NOT LIKE"),
        ILIKE("REGEXP"),
        NOT_REGEXP("NOT REGEXP");

        private String textRepr;

        private TiDBRegexOperator(String textRepr) {
            this.textRepr = textRepr;
        }

        public static TiDBRegexOperator getRandom() {
            return Randomly.fromOptions(TiDBRegexOperator.values());
        }

        @Override
        public String getTextRepresentation() {
            return this.textRepr;
        }
    }
}

