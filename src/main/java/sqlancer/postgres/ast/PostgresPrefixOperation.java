/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.ast;

import sqlancer.IgnoreMeException;
import sqlancer.common.ast.BinaryOperatorNode;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.ast.PostgresConstant;
import sqlancer.postgres.ast.PostgresExpression;

public class PostgresPrefixOperation
implements PostgresExpression {
    private final PostgresExpression expr;
    private final PrefixOperator op;

    public PostgresPrefixOperation(PostgresExpression expr, PrefixOperator op) {
        this.expr = expr;
        this.op = op;
    }

    @Override
    public PostgresSchema.PostgresDataType getExpressionType() {
        return this.op.getExpressionType();
    }

    @Override
    public PostgresConstant getExpectedValue() {
        PostgresConstant expectedValue = this.expr.getExpectedValue();
        if (expectedValue == null) {
            return null;
        }
        return this.op.getExpectedValue(expectedValue);
    }

    public PostgresSchema.PostgresDataType[] getInputDataTypes() {
        return this.op.dataTypes;
    }

    public String getTextRepresentation() {
        return this.op.textRepresentation;
    }

    public PostgresExpression getExpression() {
        return this.expr;
    }

    public static enum PrefixOperator implements BinaryOperatorNode.Operator
    {
        NOT("NOT", new PostgresSchema.PostgresDataType[]{PostgresSchema.PostgresDataType.BOOLEAN}){

            @Override
            public PostgresSchema.PostgresDataType getExpressionType() {
                return PostgresSchema.PostgresDataType.BOOLEAN;
            }

            @Override
            protected PostgresConstant getExpectedValue(PostgresConstant expectedValue) {
                if (expectedValue.isNull()) {
                    return PostgresConstant.createNullConstant();
                }
                return PostgresConstant.createBooleanConstant(!expectedValue.cast(PostgresSchema.PostgresDataType.BOOLEAN).asBoolean());
            }
        }
        ,
        UNARY_PLUS("+", new PostgresSchema.PostgresDataType[]{PostgresSchema.PostgresDataType.INT}){

            @Override
            public PostgresSchema.PostgresDataType getExpressionType() {
                return PostgresSchema.PostgresDataType.INT;
            }

            @Override
            protected PostgresConstant getExpectedValue(PostgresConstant expectedValue) {
                return expectedValue;
            }
        }
        ,
        UNARY_MINUS("-", new PostgresSchema.PostgresDataType[]{PostgresSchema.PostgresDataType.INT}){

            @Override
            public PostgresSchema.PostgresDataType getExpressionType() {
                return PostgresSchema.PostgresDataType.INT;
            }

            @Override
            protected PostgresConstant getExpectedValue(PostgresConstant expectedValue) {
                if (expectedValue.isNull()) {
                    throw new IgnoreMeException();
                }
                if (expectedValue.isInt() && expectedValue.asInt() == Long.MIN_VALUE) {
                    throw new IgnoreMeException();
                }
                try {
                    return PostgresConstant.createIntConstant(-expectedValue.asInt());
                }
                catch (UnsupportedOperationException e) {
                    return null;
                }
            }
        };

        private String textRepresentation;
        private PostgresSchema.PostgresDataType[] dataTypes;

        private PrefixOperator(String textRepresentation, PostgresSchema.PostgresDataType ... dataTypes) {
            this.textRepresentation = textRepresentation;
            this.dataTypes = (PostgresSchema.PostgresDataType[])dataTypes.clone();
        }

        public abstract PostgresSchema.PostgresDataType getExpressionType();

        protected abstract PostgresConstant getExpectedValue(PostgresConstant var1);

        @Override
        public String getTextRepresentation() {
            return this.toString();
        }
    }
}

