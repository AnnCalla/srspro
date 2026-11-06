/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.ast;

import sqlancer.Randomly;
import sqlancer.common.ast.BinaryOperatorNode;
import sqlancer.tidb.ast.TiDBExpression;

public class TiDBBinaryBitOperation
extends BinaryOperatorNode<TiDBExpression, TiDBBinaryBitOperation.TiDBBinaryBitOperator>
implements TiDBExpression {
    public TiDBBinaryBitOperation(TiDBExpression left, TiDBExpression right, TiDBBinaryBitOperator op) {
        super(left, right, op);
    }

    public static enum TiDBBinaryBitOperator implements BinaryOperatorNode.Operator
    {
        AND("&"),
        OR("|"),
        XOR("^"),
        LEFT_SHIFT("<<"),
        RIGHT_SHIFT(">>");

        String textRepresentation;

        private TiDBBinaryBitOperator(String textRepresentation) {
            this.textRepresentation = textRepresentation;
        }

        public static TiDBBinaryBitOperator getRandom() {
            return Randomly.fromOptions(TiDBBinaryBitOperator.values());
        }

        @Override
        public String getTextRepresentation() {
            return this.textRepresentation;
        }
    }
}

