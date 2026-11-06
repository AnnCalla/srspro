/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.ast;

import sqlancer.Randomly;
import sqlancer.common.ast.BinaryOperatorNode;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.ast.PostgresConstant;
import sqlancer.postgres.ast.PostgresExpression;

public class PostgresPostfixOperation
implements PostgresExpression {
    private final PostgresExpression expr;
    private final PostfixOperator op;
    private final String operatorTextRepresentation;

    public PostgresPostfixOperation(PostgresExpression expr, PostfixOperator op) {
        this.expr = expr;
        this.operatorTextRepresentation = Randomly.fromOptions(op.textRepresentations);
        this.op = op;
    }

    @Override
    public PostgresSchema.PostgresDataType getExpressionType() {
        return PostgresSchema.PostgresDataType.BOOLEAN;
    }

    @Override
    public PostgresConstant getExpectedValue() {
        PostgresConstant expectedValue = this.expr.getExpectedValue();
        if (expectedValue == null) {
            return null;
        }
        return this.op.apply(expectedValue);
    }

    public String getOperatorTextRepresentation() {
        return this.operatorTextRepresentation;
    }

    public static PostgresExpression create(PostgresExpression expr, PostfixOperator op) {
        return new PostgresPostfixOperation(expr, op);
    }

    public PostgresExpression getExpression() {
        return this.expr;
    }

    public static enum PostfixOperator implements BinaryOperatorNode.Operator
    {
        IS_NULL(new String[]{"IS NULL", "ISNULL"}){

            @Override
            public PostgresConstant apply(PostgresConstant expectedValue) {
                return PostgresConstant.createBooleanConstant(expectedValue.isNull());
            }

            @Override
            public PostgresSchema.PostgresDataType[] getInputDataTypes() {
                return PostgresSchema.PostgresDataType.values();
            }
        }
        ,
        IS_UNKNOWN(new String[]{"IS UNKNOWN"}){

            @Override
            public PostgresConstant apply(PostgresConstant expectedValue) {
                return PostgresConstant.createBooleanConstant(expectedValue.isNull());
            }

            @Override
            public PostgresSchema.PostgresDataType[] getInputDataTypes() {
                return new PostgresSchema.PostgresDataType[]{PostgresSchema.PostgresDataType.BOOLEAN};
            }
        }
        ,
        IS_NOT_NULL(new String[]{"IS NOT NULL", "NOTNULL"}){

            @Override
            public PostgresConstant apply(PostgresConstant expectedValue) {
                return PostgresConstant.createBooleanConstant(!expectedValue.isNull());
            }

            @Override
            public PostgresSchema.PostgresDataType[] getInputDataTypes() {
                return PostgresSchema.PostgresDataType.values();
            }
        }
        ,
        IS_NOT_UNKNOWN(new String[]{"IS NOT UNKNOWN"}){

            @Override
            public PostgresConstant apply(PostgresConstant expectedValue) {
                return PostgresConstant.createBooleanConstant(!expectedValue.isNull());
            }

            @Override
            public PostgresSchema.PostgresDataType[] getInputDataTypes() {
                return new PostgresSchema.PostgresDataType[]{PostgresSchema.PostgresDataType.BOOLEAN};
            }
        }
        ,
        IS_TRUE(new String[]{"IS TRUE"}){

            @Override
            public PostgresConstant apply(PostgresConstant expectedValue) {
                if (expectedValue.isNull()) {
                    return PostgresConstant.createFalse();
                }
                return PostgresConstant.createBooleanConstant(expectedValue.cast(PostgresSchema.PostgresDataType.BOOLEAN).asBoolean());
            }

            @Override
            public PostgresSchema.PostgresDataType[] getInputDataTypes() {
                return new PostgresSchema.PostgresDataType[]{PostgresSchema.PostgresDataType.BOOLEAN};
            }
        }
        ,
        IS_FALSE(new String[]{"IS FALSE"}){

            @Override
            public PostgresConstant apply(PostgresConstant expectedValue) {
                if (expectedValue.isNull()) {
                    return PostgresConstant.createFalse();
                }
                return PostgresConstant.createBooleanConstant(!expectedValue.cast(PostgresSchema.PostgresDataType.BOOLEAN).asBoolean());
            }

            @Override
            public PostgresSchema.PostgresDataType[] getInputDataTypes() {
                return new PostgresSchema.PostgresDataType[]{PostgresSchema.PostgresDataType.BOOLEAN};
            }
        };

        private String[] textRepresentations;

        private PostfixOperator(String ... textRepresentations) {
            this.textRepresentations = (String[])textRepresentations.clone();
        }

        public abstract PostgresConstant apply(PostgresConstant var1);

        public abstract PostgresSchema.PostgresDataType[] getInputDataTypes();

        public static PostfixOperator getRandom() {
            return Randomly.fromOptions(PostfixOperator.values());
        }

        @Override
        public String getTextRepresentation() {
            return this.toString();
        }
    }
}

