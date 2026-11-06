/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.ast;

import sqlancer.Randomly;
import sqlancer.common.ast.BinaryOperatorNode;
import sqlancer.common.ast.UnaryOperatorNode;
import sqlancer.common.visitor.UnaryOperation;
import sqlancer.tidb.ast.TiDBExpression;

public class TiDBUnaryPostfixOperation
extends UnaryOperatorNode<TiDBExpression, TiDBUnaryPostfixOperation.TiDBUnaryPostfixOperator>
implements TiDBExpression {
    public TiDBUnaryPostfixOperation(TiDBExpression expr, TiDBUnaryPostfixOperator op) {
        super(expr, op);
    }

    @Override
    public UnaryOperation.OperatorKind getOperatorKind() {
        return UnaryOperation.OperatorKind.POSTFIX;
    }

    public static enum TiDBUnaryPostfixOperator implements BinaryOperatorNode.Operator
    {
        IS_NULL("IS NULL"),
        IS_NOT_NULL("IS NOT NULL");

        private String s;

        private TiDBUnaryPostfixOperator(String s) {
            this.s = s;
        }

        public static TiDBUnaryPostfixOperator getRandom() {
            return Randomly.fromOptions(TiDBUnaryPostfixOperator.values());
        }

        @Override
        public String getTextRepresentation() {
            return this.s;
        }
    }
}

