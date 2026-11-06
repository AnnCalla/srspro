/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.ast;

import sqlancer.Randomly;
import sqlancer.common.ast.BinaryNode;
import sqlancer.common.ast.BinaryOperatorNode;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.ast.PostgresExpression;

public class PostgresBinaryRangeOperation
extends BinaryNode<PostgresExpression>
implements PostgresExpression {
    private final String op;

    public PostgresBinaryRangeOperation(PostgresBinaryRangeComparisonOperator op, PostgresExpression left, PostgresExpression right) {
        super(left, right);
        this.op = op.getTextRepresentation();
    }

    public PostgresBinaryRangeOperation(PostgresBinaryRangeOperator op, PostgresExpression left, PostgresExpression right) {
        super(left, right);
        this.op = op.getTextRepresentation();
    }

    @Override
    public PostgresSchema.PostgresDataType getExpressionType() {
        return PostgresSchema.PostgresDataType.BOOLEAN;
    }

    @Override
    public String getOperatorRepresentation() {
        return this.op;
    }

    public static enum PostgresBinaryRangeComparisonOperator {
        CONTAINS_RANGE_OR_ELEMENT("@>"),
        RANGE_OR_ELEMENT_IS_CONTAINED("<@"),
        OVERLAP("&&"),
        STRICT_LEFT_OF("<<"),
        STRICT_RIGHT_OF(">>"),
        NOT_RIGHT_OF("&<"),
        NOT_LEFT_OF(">&"),
        ADJACENT("-|-");

        private final String textRepresentation;

        private PostgresBinaryRangeComparisonOperator(String textRepresentation) {
            this.textRepresentation = textRepresentation;
        }

        public String getTextRepresentation() {
            return this.textRepresentation;
        }

        public static PostgresBinaryRangeComparisonOperator getRandom() {
            return Randomly.fromOptions(PostgresBinaryRangeComparisonOperator.values());
        }
    }

    public static enum PostgresBinaryRangeOperator implements BinaryOperatorNode.Operator
    {
        UNION("+"),
        INTERSECTION("*"),
        DIFFERENCE("-");

        private final String textRepresentation;

        private PostgresBinaryRangeOperator(String textRepresentation) {
            this.textRepresentation = textRepresentation;
        }

        @Override
        public String getTextRepresentation() {
            return this.textRepresentation;
        }

        public static PostgresBinaryRangeOperator getRandom() {
            return Randomly.fromOptions(PostgresBinaryRangeOperator.values());
        }
    }
}

