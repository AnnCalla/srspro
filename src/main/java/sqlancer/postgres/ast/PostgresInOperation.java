/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.ast;

import java.util.List;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.ast.PostgresConstant;
import sqlancer.postgres.ast.PostgresExpression;

public class PostgresInOperation
implements PostgresExpression {
    private final PostgresExpression expr;
    private final List<PostgresExpression> listElements;
    private final boolean isTrue;

    public PostgresInOperation(PostgresExpression expr, List<PostgresExpression> listElements, boolean isTrue) {
        this.expr = expr;
        this.listElements = listElements;
        this.isTrue = isTrue;
    }

    public PostgresExpression getExpr() {
        return this.expr;
    }

    public List<PostgresExpression> getListElements() {
        return this.listElements;
    }

    @Override
    public PostgresConstant getExpectedValue() {
        PostgresConstant leftValue = this.expr.getExpectedValue();
        if (leftValue == null) {
            return null;
        }
        if (leftValue.isNull()) {
            return PostgresConstant.createNullConstant();
        }
        boolean isNull = false;
        for (PostgresExpression expr : this.getListElements()) {
            PostgresConstant rightExpectedValue = expr.getExpectedValue();
            if (rightExpectedValue == null) {
                return null;
            }
            if (rightExpectedValue.isNull()) {
                isNull = true;
                continue;
            }
            if (!rightExpectedValue.isEquals(this.expr.getExpectedValue()).isBoolean() || !rightExpectedValue.isEquals(this.expr.getExpectedValue()).asBoolean()) continue;
            return PostgresConstant.createBooleanConstant(this.isTrue);
        }
        if (isNull) {
            return PostgresConstant.createNullConstant();
        }
        return PostgresConstant.createBooleanConstant(!this.isTrue);
    }

    public boolean isTrue() {
        return this.isTrue;
    }

    @Override
    public PostgresSchema.PostgresDataType getExpressionType() {
        return PostgresSchema.PostgresDataType.BOOLEAN;
    }
}

