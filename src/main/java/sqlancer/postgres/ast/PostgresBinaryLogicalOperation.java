/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.ast;

import sqlancer.Randomly;
import sqlancer.common.ast.BinaryOperatorNode;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.ast.PostgresConstant;
import sqlancer.postgres.ast.PostgresExpression;

public class PostgresBinaryLogicalOperation
extends BinaryOperatorNode<PostgresExpression, PostgresBinaryLogicalOperation.BinaryLogicalOperator>
implements PostgresExpression {
    public PostgresBinaryLogicalOperation(PostgresExpression left, PostgresExpression right, BinaryLogicalOperator op) {
        super(left, right, op);
    }

    @Override
    public PostgresSchema.PostgresDataType getExpressionType() {
        return PostgresSchema.PostgresDataType.BOOLEAN;
    }

    @Override
    public PostgresConstant getExpectedValue() {
        PostgresConstant leftExpectedValue = ((PostgresExpression)this.getLeft()).getExpectedValue();
        PostgresConstant rightExpectedValue = ((PostgresExpression)this.getRight()).getExpectedValue();
        if (leftExpectedValue == null || rightExpectedValue == null) {
            return null;
        }
        return ((BinaryLogicalOperator)this.getOp()).apply(leftExpectedValue, rightExpectedValue);
    }

    public static enum BinaryLogicalOperator implements BinaryOperatorNode.Operator
    {
        AND{

            @Override
            public PostgresConstant apply(PostgresConstant left, PostgresConstant right) {
                PostgresConstant leftBool = left.cast(PostgresSchema.PostgresDataType.BOOLEAN);
                PostgresConstant rightBool = right.cast(PostgresSchema.PostgresDataType.BOOLEAN);
                if (leftBool.isNull()) {
                    if (rightBool.isNull()) {
                        return PostgresConstant.createNullConstant();
                    }
                    if (rightBool.asBoolean()) {
                        return PostgresConstant.createNullConstant();
                    }
                    return PostgresConstant.createFalse();
                }
                if (!leftBool.asBoolean()) {
                    return PostgresConstant.createFalse();
                }
                assert (leftBool.asBoolean());
                if (rightBool.isNull()) {
                    return PostgresConstant.createNullConstant();
                }
                return PostgresConstant.createBooleanConstant(rightBool.isBoolean() && rightBool.asBoolean());
            }
        }
        ,
        OR{

            @Override
            public PostgresConstant apply(PostgresConstant left, PostgresConstant right) {
                PostgresConstant leftBool = left.cast(PostgresSchema.PostgresDataType.BOOLEAN);
                PostgresConstant rightBool = right.cast(PostgresSchema.PostgresDataType.BOOLEAN);
                if (leftBool.isBoolean() && leftBool.asBoolean()) {
                    return PostgresConstant.createTrue();
                }
                if (rightBool.isBoolean() && rightBool.asBoolean()) {
                    return PostgresConstant.createTrue();
                }
                if (leftBool.isNull() || rightBool.isNull()) {
                    return PostgresConstant.createNullConstant();
                }
                return PostgresConstant.createFalse();
            }
        };


        public abstract PostgresConstant apply(PostgresConstant var1, PostgresConstant var2);

        public static BinaryLogicalOperator getRandom() {
            return Randomly.fromOptions(BinaryLogicalOperator.values());
        }

        @Override
        public String getTextRepresentation() {
            return this.toString();
        }
    }
}

