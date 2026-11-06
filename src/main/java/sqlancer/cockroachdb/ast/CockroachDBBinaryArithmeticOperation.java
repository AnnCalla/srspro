/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.ast;

import sqlancer.Randomly;
import sqlancer.cockroachdb.ast.CockroachDBExpression;
import sqlancer.common.ast.BinaryOperatorNode;

public class CockroachDBBinaryArithmeticOperation
extends BinaryOperatorNode<CockroachDBExpression, CockroachDBBinaryArithmeticOperation.CockroachDBBinaryArithmeticOperator>
implements CockroachDBExpression {
    public CockroachDBBinaryArithmeticOperation(CockroachDBExpression left, CockroachDBExpression right, CockroachDBBinaryArithmeticOperator op) {
        super(left, right, op);
    }

    public static enum CockroachDBBinaryArithmeticOperator implements BinaryOperatorNode.Operator
    {
        ADD("+"),
        MULT("*"),
        MINUS("-"),
        DIV("/");

        String textRepresentation;

        private CockroachDBBinaryArithmeticOperator(String textRepresentation) {
            this.textRepresentation = textRepresentation;
        }

        public static CockroachDBBinaryArithmeticOperator getRandom() {
            return Randomly.fromOptions(CockroachDBBinaryArithmeticOperator.values());
        }

        @Override
        public String getTextRepresentation() {
            return this.textRepresentation;
        }
    }
}

