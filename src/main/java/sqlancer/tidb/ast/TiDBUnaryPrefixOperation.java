/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.ast;

import sqlancer.Randomly;
import sqlancer.common.ast.BinaryOperatorNode;
import sqlancer.common.ast.UnaryOperatorNode;
import sqlancer.common.visitor.UnaryOperation;
import sqlancer.tidb.ast.TiDBExpression;

public class TiDBUnaryPrefixOperation
extends UnaryOperatorNode<TiDBExpression, TiDBUnaryPrefixOperation.TiDBUnaryPrefixOperator>
implements TiDBExpression {
    public TiDBUnaryPrefixOperation(TiDBExpression expr, TiDBUnaryPrefixOperator op) {
        super(expr, op);
    }

    @Override
    public UnaryOperation.OperatorKind getOperatorKind() {
        return UnaryOperation.OperatorKind.PREFIX;
    }

    public static enum TiDBUnaryPrefixOperator implements BinaryOperatorNode.Operator
    {
        NOT("NOT"),
        INVERSION("~"),
        PLUS("+"),
        MINUS("-"),
        BINARY("BINARY");

        private String s;

        private TiDBUnaryPrefixOperator(String s) {
            this.s = s;
        }

        public static TiDBUnaryPrefixOperator getRandom() {
            return Randomly.fromOptions(TiDBUnaryPrefixOperator.values());
        }

        @Override
        public String getTextRepresentation() {
            return this.s;
        }
    }
}

