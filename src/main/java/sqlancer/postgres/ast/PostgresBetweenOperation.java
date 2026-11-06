/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.ast;

import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.ast.PostgresBinaryComparisonOperation;
import sqlancer.postgres.ast.PostgresBinaryLogicalOperation;
import sqlancer.postgres.ast.PostgresConstant;
import sqlancer.postgres.ast.PostgresExpression;

public final class PostgresBetweenOperation
implements PostgresExpression {
    private final PostgresExpression expr;
    private final PostgresExpression left;
    private final PostgresExpression right;
    private final boolean isSymmetric;

    public PostgresBetweenOperation(PostgresExpression expr, PostgresExpression left, PostgresExpression right, boolean symmetric) {
        this.expr = expr;
        this.left = left;
        this.right = right;
        this.isSymmetric = symmetric;
    }

    public PostgresExpression getExpr() {
        return this.expr;
    }

    public PostgresExpression getLeft() {
        return this.left;
    }

    public PostgresExpression getRight() {
        return this.right;
    }

    public boolean isSymmetric() {
        return this.isSymmetric;
    }

    @Override
    public PostgresConstant getExpectedValue() {
        PostgresBinaryComparisonOperation leftComparison = new PostgresBinaryComparisonOperation(this.left, this.expr, PostgresBinaryComparisonOperation.PostgresBinaryComparisonOperator.LESS_EQUALS);
        PostgresBinaryComparisonOperation rightComparison = new PostgresBinaryComparisonOperation(this.expr, this.right, PostgresBinaryComparisonOperation.PostgresBinaryComparisonOperator.LESS_EQUALS);
        PostgresBinaryLogicalOperation andOperation = new PostgresBinaryLogicalOperation(leftComparison, rightComparison, PostgresBinaryLogicalOperation.BinaryLogicalOperator.AND);
        if (this.isSymmetric) {
            PostgresBinaryComparisonOperation leftComparison2 = new PostgresBinaryComparisonOperation(this.right, this.expr, PostgresBinaryComparisonOperation.PostgresBinaryComparisonOperator.LESS_EQUALS);
            PostgresBinaryComparisonOperation rightComparison2 = new PostgresBinaryComparisonOperation(this.expr, this.left, PostgresBinaryComparisonOperation.PostgresBinaryComparisonOperator.LESS_EQUALS);
            PostgresBinaryLogicalOperation andOperation2 = new PostgresBinaryLogicalOperation(leftComparison2, rightComparison2, PostgresBinaryLogicalOperation.BinaryLogicalOperator.AND);
            PostgresBinaryLogicalOperation orOp = new PostgresBinaryLogicalOperation(andOperation, andOperation2, PostgresBinaryLogicalOperation.BinaryLogicalOperator.OR);
            return orOp.getExpectedValue();
        }
        return andOperation.getExpectedValue();
    }

    @Override
    public PostgresSchema.PostgresDataType getExpressionType() {
        return PostgresSchema.PostgresDataType.BOOLEAN;
    }
}

