/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.ast;

import sqlancer.LikeImplementationHelper;
import sqlancer.Randomly;
import sqlancer.mysql.MySQLSchema;
import sqlancer.mysql.ast.MySQLConstant;
import sqlancer.mysql.ast.MySQLExpression;
import sqlancer.mysql.ast.MySQLUnaryPrefixOperation;

public class MySQLBinaryComparisonOperation
implements MySQLExpression {
    private final MySQLExpression left;
    private final MySQLExpression right;
    private final BinaryComparisonOperator op;

    public MySQLBinaryComparisonOperation(MySQLExpression left, MySQLExpression right, BinaryComparisonOperator op) {
        this.left = left;
        this.right = right;
        this.op = op;
    }

    public MySQLExpression getLeft() {
        return this.left;
    }

    public BinaryComparisonOperator getOp() {
        return this.op;
    }

    public MySQLExpression getRight() {
        return this.right;
    }

    @Override
    public MySQLConstant getExpectedValue() {
        return this.op.getExpectedValue(this.left.getExpectedValue(), this.right.getExpectedValue());
    }

    public static enum BinaryComparisonOperator {
        EQUALS("="){

            @Override
            public MySQLConstant getExpectedValue(MySQLConstant leftVal, MySQLConstant rightVal) {
                return leftVal.isEquals(rightVal);
            }
        }
        ,
        NOT_EQUALS("!="){

            @Override
            public MySQLConstant getExpectedValue(MySQLConstant leftVal, MySQLConstant rightVal) {
                MySQLConstant isEquals = leftVal.isEquals(rightVal);
                if (isEquals.getType() == MySQLSchema.MySQLDataType.INT) {
                    return MySQLConstant.createIntConstant(1L - isEquals.getInt());
                }
                return isEquals;
            }
        }
        ,
        LESS("<"){

            @Override
            public MySQLConstant getExpectedValue(MySQLConstant leftVal, MySQLConstant rightVal) {
                return leftVal.isLessThan(rightVal);
            }
        }
        ,
        LESS_EQUALS("<="){

            @Override
            public MySQLConstant getExpectedValue(MySQLConstant leftVal, MySQLConstant rightVal) {
                MySQLConstant lessThan = leftVal.isLessThan(rightVal);
                if (lessThan == null) {
                    return null;
                }
                if (lessThan.getType() == MySQLSchema.MySQLDataType.INT && lessThan.getInt() == 0L) {
                    return leftVal.isEquals(rightVal);
                }
                return lessThan;
            }
        }
        ,
        GREATER(">"){

            @Override
            public MySQLConstant getExpectedValue(MySQLConstant leftVal, MySQLConstant rightVal) {
                MySQLConstant equals = leftVal.isEquals(rightVal);
                if (equals.getType() == MySQLSchema.MySQLDataType.INT && equals.getInt() == 1L) {
                    return MySQLConstant.createFalse();
                }
                MySQLConstant applyLess = leftVal.isLessThan(rightVal);
                if (applyLess.isNull()) {
                    return MySQLConstant.createNullConstant();
                }
                return MySQLUnaryPrefixOperation.MySQLUnaryPrefixOperator.NOT.applyNotNull(applyLess);
            }
        }
        ,
        GREATER_EQUALS(">="){

            @Override
            public MySQLConstant getExpectedValue(MySQLConstant leftVal, MySQLConstant rightVal) {
                MySQLConstant equals = leftVal.isEquals(rightVal);
                if (equals.getType() == MySQLSchema.MySQLDataType.INT && equals.getInt() == 1L) {
                    return MySQLConstant.createTrue();
                }
                MySQLConstant applyLess = leftVal.isLessThan(rightVal);
                if (applyLess.isNull()) {
                    return MySQLConstant.createNullConstant();
                }
                return MySQLUnaryPrefixOperation.MySQLUnaryPrefixOperator.NOT.applyNotNull(applyLess);
            }
        }
        ,
        LIKE("LIKE"){

            @Override
            public MySQLConstant getExpectedValue(MySQLConstant leftVal, MySQLConstant rightVal) {
                if (leftVal.isNull() || rightVal.isNull()) {
                    return MySQLConstant.createNullConstant();
                }
                String leftStr = leftVal.castAsString();
                String rightStr = rightVal.castAsString();
                boolean matches = LikeImplementationHelper.match(leftStr, rightStr, 0, 0, false);
                return MySQLConstant.createBoolean(matches);
            }
        };

        private final String textRepresentation;

        public String getTextRepresentation() {
            return this.textRepresentation;
        }

        private BinaryComparisonOperator(String textRepresentation) {
            this.textRepresentation = textRepresentation;
        }

        public abstract MySQLConstant getExpectedValue(MySQLConstant var1, MySQLConstant var2);

        public static BinaryComparisonOperator getRandom() {
            return Randomly.fromOptions(BinaryComparisonOperator.values());
        }

        public static BinaryComparisonOperator getRandomMy() {
            BinaryComparisonOperator[] subset = new BinaryComparisonOperator[]{EQUALS, NOT_EQUALS, LESS, LESS_EQUALS, GREATER, GREATER_EQUALS};
            return Randomly.fromOptions(subset);
        }
    }
}

