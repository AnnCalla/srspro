/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.ast;

import sqlancer.Randomly;
import sqlancer.mysql.ast.MySQLConstant;
import sqlancer.mysql.ast.MySQLExpression;

public class MySQLBinaryLogicalOperation
implements MySQLExpression {
    private final MySQLExpression left;
    private final MySQLExpression right;
    private final MySQLBinaryLogicalOperator op;
    private final String textRepresentation;

    public MySQLBinaryLogicalOperation(MySQLExpression left, MySQLExpression right, MySQLBinaryLogicalOperator op) {
        this(left, right, op, false);
    }

    public MySQLBinaryLogicalOperation(MySQLExpression left, MySQLExpression right, MySQLBinaryLogicalOperator op, boolean useStandardSyntax) {
        this.left = left;
        this.right = right;
        this.op = op;
        this.textRepresentation = useStandardSyntax ? op.getStandardTextRepresentation() : op.getTextRepresentation();
    }

    public MySQLExpression getLeft() {
        return this.left;
    }

    public MySQLBinaryLogicalOperator getOp() {
        return this.op;
    }

    public MySQLExpression getRight() {
        return this.right;
    }

    public String getTextRepresentation() {
        return this.textRepresentation;
    }

    @Override
    public MySQLConstant getExpectedValue() {
        MySQLConstant leftExpected = this.left.getExpectedValue();
        MySQLConstant rightExpected = this.right.getExpectedValue();
        if (this.left.getExpectedValue() == null || this.right.getExpectedValue() == null) {
            return null;
        }
        return this.op.apply(leftExpected, rightExpected);
    }

    public static enum MySQLBinaryLogicalOperator {
        AND(new String[]{"AND", "&&"}){

            @Override
            public MySQLConstant apply(MySQLConstant left, MySQLConstant right) {
                if (left.isNull() && right.isNull()) {
                    return MySQLConstant.createNullConstant();
                }
                if (left.isNull()) {
                    if (right.asBooleanNotNull()) {
                        return MySQLConstant.createNullConstant();
                    }
                    return MySQLConstant.createFalse();
                }
                if (right.isNull()) {
                    if (left.asBooleanNotNull()) {
                        return MySQLConstant.createNullConstant();
                    }
                    return MySQLConstant.createFalse();
                }
                return MySQLConstant.createBoolean(left.asBooleanNotNull() && right.asBooleanNotNull());
            }
        }
        ,
        OR(new String[]{"OR", "||"}){

            @Override
            public MySQLConstant apply(MySQLConstant left, MySQLConstant right) {
                if (!left.isNull() && left.asBooleanNotNull()) {
                    return MySQLConstant.createTrue();
                }
                if (!right.isNull() && right.asBooleanNotNull()) {
                    return MySQLConstant.createTrue();
                }
                if (left.isNull() || right.isNull()) {
                    return MySQLConstant.createNullConstant();
                }
                return MySQLConstant.createFalse();
            }
        }
        ,
        XOR(new String[]{"XOR"}){

            @Override
            public MySQLConstant apply(MySQLConstant left, MySQLConstant right) {
                if (left.isNull() || right.isNull()) {
                    return MySQLConstant.createNullConstant();
                }
                boolean xorVal = left.asBooleanNotNull() ^ right.asBooleanNotNull();
                return MySQLConstant.createBoolean(xorVal);
            }
        };

        private final String[] textRepresentations;

        private MySQLBinaryLogicalOperator(String ... textRepresentations) {
            this.textRepresentations = (String[])textRepresentations.clone();
        }

        String getTextRepresentation() {
            return Randomly.fromOptions(this.textRepresentations);
        }

        String getStandardTextRepresentation() {
            return this.textRepresentations[0];
        }

        public abstract MySQLConstant apply(MySQLConstant var1, MySQLConstant var2);

        public static MySQLBinaryLogicalOperator getRandom() {
            return Randomly.fromOptions(MySQLBinaryLogicalOperator.values());
        }
    }
}

