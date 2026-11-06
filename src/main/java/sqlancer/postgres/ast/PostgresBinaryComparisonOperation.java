/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.ast;

import sqlancer.Randomly;
import sqlancer.common.ast.BinaryOperatorNode;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.ast.PostgresConstant;
import sqlancer.postgres.ast.PostgresExpression;
import sqlancer.postgres.ast.PostgresPrefixOperation;

public class PostgresBinaryComparisonOperation
extends BinaryOperatorNode<PostgresExpression, PostgresBinaryComparisonOperation.PostgresBinaryComparisonOperator>
implements PostgresExpression {
    public PostgresBinaryComparisonOperation(PostgresExpression left, PostgresExpression right, PostgresBinaryComparisonOperator op) {
        super(left, right, op);
    }

    @Override
    public PostgresConstant getExpectedValue() {
        PostgresConstant leftExpectedValue = ((PostgresExpression)this.getLeft()).getExpectedValue();
        PostgresConstant rightExpectedValue = ((PostgresExpression)this.getRight()).getExpectedValue();
        if (leftExpectedValue == null || rightExpectedValue == null) {
            return null;
        }
        return ((PostgresBinaryComparisonOperator)this.getOp()).getExpectedValue(leftExpectedValue, rightExpectedValue);
    }

    @Override
    public PostgresSchema.PostgresDataType getExpressionType() {
        return PostgresSchema.PostgresDataType.BOOLEAN;
    }

    public static enum PostgresBinaryComparisonOperator implements BinaryOperatorNode.Operator
    {
        EQUALS("="){

            @Override
            public PostgresConstant getExpectedValue(PostgresConstant leftVal, PostgresConstant rightVal) {
                return leftVal.isEquals(rightVal);
            }
        }
        ,
        NOT_EQUALS("!="){

            @Override
            public PostgresConstant getExpectedValue(PostgresConstant leftVal, PostgresConstant rightVal) {
                PostgresConstant isEquals = leftVal.isEquals(rightVal);
                if (isEquals.isBoolean()) {
                    return PostgresConstant.createBooleanConstant(!isEquals.asBoolean());
                }
                return isEquals;
            }
        }
        ,
        LESS("<"){

            @Override
            public PostgresConstant getExpectedValue(PostgresConstant leftVal, PostgresConstant rightVal) {
                return leftVal.isLessThan(rightVal);
            }
        }
        ,
        LESS_EQUALS("<="){

            @Override
            public PostgresConstant getExpectedValue(PostgresConstant leftVal, PostgresConstant rightVal) {
                PostgresConstant lessThan = leftVal.isLessThan(rightVal);
                if (lessThan.isBoolean() && !lessThan.asBoolean()) {
                    return leftVal.isEquals(rightVal);
                }
                return lessThan;
            }
        }
        ,
        GREATER(">"){

            @Override
            public PostgresConstant getExpectedValue(PostgresConstant leftVal, PostgresConstant rightVal) {
                PostgresConstant equals = leftVal.isEquals(rightVal);
                if (equals.isBoolean() && equals.asBoolean()) {
                    return PostgresConstant.createFalse();
                }
                PostgresConstant applyLess = leftVal.isLessThan(rightVal);
                if (applyLess.isNull()) {
                    return PostgresConstant.createNullConstant();
                }
                return PostgresPrefixOperation.PrefixOperator.NOT.getExpectedValue(applyLess);
            }
        }
        ,
        GREATER_EQUALS(">="){

            @Override
            public PostgresConstant getExpectedValue(PostgresConstant leftVal, PostgresConstant rightVal) {
                PostgresConstant equals = leftVal.isEquals(rightVal);
                if (equals.isBoolean() && equals.asBoolean()) {
                    return PostgresConstant.createTrue();
                }
                PostgresConstant applyLess = leftVal.isLessThan(rightVal);
                if (applyLess.isNull()) {
                    return PostgresConstant.createNullConstant();
                }
                return PostgresPrefixOperation.PrefixOperator.NOT.getExpectedValue(applyLess);
            }
        };

        private final String textRepresentation;

        @Override
        public String getTextRepresentation() {
            return this.textRepresentation;
        }

        private PostgresBinaryComparisonOperator(String textRepresentation) {
            this.textRepresentation = textRepresentation;
        }

        public abstract PostgresConstant getExpectedValue(PostgresConstant var1, PostgresConstant var2);

        public static PostgresBinaryComparisonOperator getRandom() {
            return Randomly.fromOptions(PostgresBinaryComparisonOperator.values());
        }
    }
}

