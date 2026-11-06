/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.ast;

import sqlancer.common.ast.BinaryNode;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.ast.PostgresConstant;
import sqlancer.postgres.ast.PostgresExpression;

public class PostgresConcatOperation
extends BinaryNode<PostgresExpression>
implements PostgresExpression {
    public PostgresConcatOperation(PostgresExpression left, PostgresExpression right) {
        super(left, right);
    }

    @Override
    public PostgresSchema.PostgresDataType getExpressionType() {
        return PostgresSchema.PostgresDataType.TEXT;
    }

    @Override
    public PostgresConstant getExpectedValue() {
        PostgresConstant leftExpectedValue = ((PostgresExpression)this.getLeft()).getExpectedValue();
        PostgresConstant rightExpectedValue = ((PostgresExpression)this.getRight()).getExpectedValue();
        if (leftExpectedValue == null || rightExpectedValue == null) {
            return null;
        }
        if (leftExpectedValue.isNull() || rightExpectedValue.isNull()) {
            return PostgresConstant.createNullConstant();
        }
        String leftStr = leftExpectedValue.cast(PostgresSchema.PostgresDataType.TEXT).getUnquotedTextRepresentation();
        String rightStr = rightExpectedValue.cast(PostgresSchema.PostgresDataType.TEXT).getUnquotedTextRepresentation();
        return PostgresConstant.createTextConstant(leftStr + rightStr);
    }

    @Override
    public String getOperatorRepresentation() {
        return "||";
    }
}

