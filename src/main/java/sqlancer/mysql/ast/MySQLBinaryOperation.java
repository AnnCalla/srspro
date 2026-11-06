/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.ast;

import java.util.function.BinaryOperator;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.mysql.ast.MySQLCastOperation;
import sqlancer.mysql.ast.MySQLConstant;
import sqlancer.mysql.ast.MySQLExpression;

public class MySQLBinaryOperation
implements MySQLExpression {
    private final MySQLExpression left;
    private final MySQLExpression right;
    private final MySQLBinaryOperator op;

    public MySQLBinaryOperation(MySQLExpression left, MySQLExpression right, MySQLBinaryOperator op) {
        this.left = left;
        this.right = right;
        this.op = op;
    }

    @Override
    public MySQLConstant getExpectedValue() {
        String text;
        MySQLConstant leftExpected = this.left.getExpectedValue();
        MySQLConstant rightExpected = this.right.getExpectedValue();
        if (leftExpected.isString()) {
            text = leftExpected.castAsString();
            while ((text.startsWith(" ") || text.startsWith("\t")) && text.length() > 0) {
                text = text.substring(1);
            }
            if (text.length() > 0 && (text.startsWith("\n") || text.startsWith("."))) {
                throw new IgnoreMeException();
            }
        }
        if (rightExpected.isString()) {
            text = rightExpected.castAsString();
            while ((text.startsWith(" ") || text.startsWith("\t")) && text.length() > 0) {
                text = text.substring(1);
            }
            if (text.length() > 0 && (text.startsWith("\n") || text.startsWith("."))) {
                throw new IgnoreMeException();
            }
        }
        return this.op.apply(leftExpected, rightExpected);
    }

    public MySQLExpression getLeft() {
        return this.left;
    }

    public MySQLBinaryOperator getOp() {
        return this.op;
    }

    public MySQLExpression getRight() {
        return this.right;
    }

    public static enum MySQLBinaryOperator {
        AND("&"){

            @Override
            public MySQLConstant apply(MySQLConstant left, MySQLConstant right) {
                return MySQLBinaryOperator.applyBitOperation(left, right, (l, r) -> l & r);
            }
        }
        ,
        OR("|"){

            @Override
            public MySQLConstant apply(MySQLConstant left, MySQLConstant right) {
                return MySQLBinaryOperator.applyBitOperation(left, right, (l, r) -> l | r);
            }
        }
        ,
        XOR("^"){

            @Override
            public MySQLConstant apply(MySQLConstant left, MySQLConstant right) {
                return MySQLBinaryOperator.applyBitOperation(left, right, (l, r) -> l ^ r);
            }
        };

        private String textRepresentation;

        private static MySQLConstant applyBitOperation(MySQLConstant left, MySQLConstant right, BinaryOperator<Long> op) {
            if (left.isNull() || right.isNull()) {
                return MySQLConstant.createNullConstant();
            }
            long leftVal = left.castAs(MySQLCastOperation.CastType.SIGNED).getInt();
            long rightVal = right.castAs(MySQLCastOperation.CastType.SIGNED).getInt();
            long value = (Long)op.apply(leftVal, rightVal);
            return MySQLConstant.createUnsignedIntConstant(value);
        }

        private MySQLBinaryOperator(String textRepresentation) {
            this.textRepresentation = textRepresentation;
        }

        public String getTextRepresentation() {
            return this.textRepresentation;
        }

        public abstract MySQLConstant apply(MySQLConstant var1, MySQLConstant var2);

        public static MySQLBinaryOperator getRandom() {
            return Randomly.fromOptions(MySQLBinaryOperator.values());
        }
    }
}

