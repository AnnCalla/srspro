/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.ast;

import sqlancer.Randomly;
import sqlancer.common.ast.BinaryOperatorNode;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.ast.PostgresExpression;

public class PostgresBinaryBitOperation
extends BinaryOperatorNode<PostgresExpression, PostgresBinaryBitOperation.PostgresBinaryBitOperator>
implements PostgresExpression {
    public PostgresBinaryBitOperation(PostgresBinaryBitOperator op, PostgresExpression left, PostgresExpression right) {
        super(left, right, op);
    }

    @Override
    public PostgresSchema.PostgresDataType getExpressionType() {
        return PostgresSchema.PostgresDataType.BIT;
    }

    public static enum PostgresBinaryBitOperator implements BinaryOperatorNode.Operator
    {
        CONCATENATION("||"),
        BITWISE_AND("&"),
        BITWISE_OR("|"),
        BITWISE_XOR("#"),
        BITWISE_SHIFT_LEFT("<<"),
        BITWISE_SHIFT_RIGHT(">>");

        private String text;

        private PostgresBinaryBitOperator(String text) {
            this.text = text;
        }

        public static PostgresBinaryBitOperator getRandom() {
            return Randomly.fromOptions(PostgresBinaryBitOperator.values());
        }

        @Override
        public String getTextRepresentation() {
            return this.text;
        }
    }
}

