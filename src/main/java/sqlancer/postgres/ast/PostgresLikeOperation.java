/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.ast;

import sqlancer.LikeImplementationHelper;
import sqlancer.common.ast.BinaryNode;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.ast.PostgresConstant;
import sqlancer.postgres.ast.PostgresExpression;

public class PostgresLikeOperation
extends BinaryNode<PostgresExpression>
implements PostgresExpression {
    public PostgresLikeOperation(PostgresExpression left, PostgresExpression right) {
        super(left, right);
    }

    @Override
    public PostgresSchema.PostgresDataType getExpressionType() {
        return PostgresSchema.PostgresDataType.BOOLEAN;
    }

    @Override
    public PostgresConstant getExpectedValue() {
        PostgresConstant leftVal = ((PostgresExpression)this.getLeft()).getExpectedValue();
        PostgresConstant rightVal = ((PostgresExpression)this.getRight()).getExpectedValue();
        if (leftVal == null || rightVal == null) {
            return null;
        }
        if (leftVal.isNull() || rightVal.isNull()) {
            return PostgresConstant.createNullConstant();
        }
        boolean val = LikeImplementationHelper.match(leftVal.asString(), rightVal.asString(), 0, 0, true);
        return PostgresConstant.createBooleanConstant(val);
    }

    @Override
    public String getOperatorRepresentation() {
        return "LIKE";
    }
}

