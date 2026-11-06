/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.ast;

import java.util.function.BinaryOperator;
import sqlancer.Randomly;
import sqlancer.common.ast.BinaryOperatorNode;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.ast.PostgresConstant;
import sqlancer.postgres.ast.PostgresExpression;

public class PostgresBinaryArithmeticOperation
extends BinaryOperatorNode<PostgresExpression, PostgresBinaryArithmeticOperation.PostgresBinaryOperator>
implements PostgresExpression {
    public PostgresBinaryArithmeticOperation(PostgresExpression left, PostgresExpression right, PostgresBinaryOperator op) {
        super(left, right, op);
    }

    @Override
    public PostgresConstant getExpectedValue() {
        PostgresConstant leftExpected = ((PostgresExpression)this.getLeft()).getExpectedValue();
        PostgresConstant rightExpected = ((PostgresExpression)this.getRight()).getExpectedValue();
        if (leftExpected == null || rightExpected == null) {
            return null;
        }
        return ((PostgresBinaryOperator)this.getOp()).apply(leftExpected, rightExpected);
    }

    @Override
    public PostgresSchema.PostgresDataType getExpressionType() {
        return PostgresSchema.PostgresDataType.INT;
    }

    public static enum PostgresBinaryOperator implements BinaryOperatorNode.Operator
    {
        ADDITION("+"){

            @Override
            public PostgresConstant apply(PostgresConstant left, PostgresConstant right) {
                return PostgresBinaryOperator.applyBitOperation(left, right, (l, r) -> l + r);
            }
        }
        ,
        SUBTRACTION("-"){

            @Override
            public PostgresConstant apply(PostgresConstant left, PostgresConstant right) {
                return PostgresBinaryOperator.applyBitOperation(left, right, (l, r) -> l - r);
            }
        }
        ,
        MULTIPLICATION("*"){

            @Override
            public PostgresConstant apply(PostgresConstant left, PostgresConstant right) {
                return PostgresBinaryOperator.applyBitOperation(left, right, (l, r) -> l * r);
            }
        }
        ,
        DIVISION("/"){

            @Override
            public PostgresConstant apply(PostgresConstant left, PostgresConstant right) {
                return PostgresBinaryOperator.applyBitOperation(left, right, (l, r) -> r == 0L ? -1L : l / r);
            }
        }
        ,
        MODULO("%"){

            @Override
            public PostgresConstant apply(PostgresConstant left, PostgresConstant right) {
                return PostgresBinaryOperator.applyBitOperation(left, right, (l, r) -> r == 0L ? -1L : l % r);
            }
        }
        ,
        EXPONENTIATION("^"){

            @Override
            public PostgresConstant apply(PostgresConstant left, PostgresConstant right) {
                return null;
            }
        };

        private String textRepresentation;

        private static PostgresConstant applyBitOperation(PostgresConstant left, PostgresConstant right, BinaryOperator<Long> op) {
            if (left.isNull() || right.isNull()) {
                return PostgresConstant.createNullConstant();
            }
            long leftVal = left.cast(PostgresSchema.PostgresDataType.INT).asInt();
            long rightVal = right.cast(PostgresSchema.PostgresDataType.INT).asInt();
            long value = (Long)op.apply(leftVal, rightVal);
            return PostgresConstant.createIntConstant(value);
        }

        private PostgresBinaryOperator(String textRepresentation) {
            this.textRepresentation = textRepresentation;
        }

        @Override
        public String getTextRepresentation() {
            return this.textRepresentation;
        }

        public abstract PostgresConstant apply(PostgresConstant var1, PostgresConstant var2);

        public static PostgresBinaryOperator getRandom() {
            return Randomly.fromOptions(PostgresBinaryOperator.values());
        }
    }
}

