/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.ast;

import sqlancer.cockroachdb.ast.CockroachDBExpression;
import sqlancer.common.ast.BinaryOperatorNode;
import sqlancer.common.ast.UnaryOperatorNode;
import sqlancer.common.visitor.UnaryOperation;

public class CockroachDBUnaryPostfixOperation
extends UnaryOperatorNode<CockroachDBExpression, CockroachDBUnaryPostfixOperation.CockroachDBUnaryPostfixOperator>
implements CockroachDBExpression {
    public CockroachDBUnaryPostfixOperation(CockroachDBExpression expr, CockroachDBUnaryPostfixOperator op) {
        super(expr, op);
    }

    @Override
    public UnaryOperation.OperatorKind getOperatorKind() {
        return UnaryOperation.OperatorKind.POSTFIX;
    }

    public static enum CockroachDBUnaryPostfixOperator implements BinaryOperatorNode.Operator
    {
        IS_NULL("IS NULL"),
        IS_NOT_NULL("IS NOT NULL"),
        IS_NAN("IS NAN"),
        IS_NOT_NAN("IS NOT NAN"),
        IS_TRUE("IS TRUE"),
        IS_FALSE("IS FALSE"),
        IS_NOT_TRUE("IS NOT TRUE"),
        IS_NOT_FALSE("IS NOT FALSE");

        private String s;

        private CockroachDBUnaryPostfixOperator(String s) {
            this.s = s;
        }

        @Override
        public String getTextRepresentation() {
            return this.s;
        }
    }
}

