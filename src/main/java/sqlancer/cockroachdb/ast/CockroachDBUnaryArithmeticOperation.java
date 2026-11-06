/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.ast;

import sqlancer.cockroachdb.ast.CockroachDBExpression;
import sqlancer.common.ast.BinaryOperatorNode;
import sqlancer.common.ast.UnaryOperatorNode;
import sqlancer.common.visitor.UnaryOperation;

public class CockroachDBUnaryArithmeticOperation
extends UnaryOperatorNode<CockroachDBExpression, CockroachDBUnaryArithmeticOperation.CockroachDBUnaryAritmeticOperator>
implements CockroachDBExpression {
    public CockroachDBUnaryArithmeticOperation(CockroachDBExpression expr, CockroachDBUnaryAritmeticOperator op) {
        super(expr, op);
    }

    @Override
    public UnaryOperation.OperatorKind getOperatorKind() {
        return UnaryOperation.OperatorKind.PREFIX;
    }

    public static enum CockroachDBUnaryAritmeticOperator implements BinaryOperatorNode.Operator
    {
        PLUS("+"),
        MINUS("-"),
        NEGATION("~");

        private String textRepr;

        private CockroachDBUnaryAritmeticOperator(String textRepr) {
            this.textRepr = textRepr;
        }

        @Override
        public String getTextRepresentation() {
            return this.textRepr;
        }
    }
}

