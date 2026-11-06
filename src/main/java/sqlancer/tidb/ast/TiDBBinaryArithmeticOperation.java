/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.ast;

import sqlancer.Randomly;
import sqlancer.common.ast.BinaryOperatorNode;
import sqlancer.tidb.ast.TiDBExpression;

public class TiDBBinaryArithmeticOperation
extends BinaryOperatorNode<TiDBExpression, TiDBBinaryArithmeticOperation.TiDBBinaryArithmeticOperator>
implements TiDBExpression {
    public TiDBBinaryArithmeticOperation(TiDBExpression left, TiDBExpression right, TiDBBinaryArithmeticOperator op) {
        super(left, right, op);
    }

    public static enum TiDBBinaryArithmeticOperator implements BinaryOperatorNode.Operator
    {
        ADD("+"),
        MINUS("-"),
        MULT("*"),
        DIV("/"),
        INTEGER_DIV("DIV"),
        MOD("%");

        String textRepresentation;

        private TiDBBinaryArithmeticOperator(String textRepresentation) {
            this.textRepresentation = textRepresentation;
        }

        public static TiDBBinaryArithmeticOperator getRandom() {
            return Randomly.fromOptions(TiDBBinaryArithmeticOperator.values());
        }

        @Override
        public String getTextRepresentation() {
            return this.textRepresentation;
        }
    }
}

