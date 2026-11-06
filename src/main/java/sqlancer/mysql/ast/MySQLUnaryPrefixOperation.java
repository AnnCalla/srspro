/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.ast;

import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.common.ast.BinaryOperatorNode;
import sqlancer.common.ast.UnaryOperatorNode;
import sqlancer.common.visitor.UnaryOperation;
import sqlancer.mysql.ast.MySQLConstant;
import sqlancer.mysql.ast.MySQLExpression;

public class MySQLUnaryPrefixOperation
extends UnaryOperatorNode<MySQLExpression, MySQLUnaryPrefixOperation.MySQLUnaryPrefixOperator>
implements MySQLExpression {
    public MySQLUnaryPrefixOperation(MySQLExpression expr, MySQLUnaryPrefixOperator op) {
        super(expr, op);
    }

    @Override
    public MySQLConstant getExpectedValue() {
        MySQLConstant subExprVal = ((MySQLExpression)this.expr).getExpectedValue();
        if (subExprVal.isNull()) {
            return MySQLConstant.createNullConstant();
        }
        return ((MySQLUnaryPrefixOperator)this.op).applyNotNull(subExprVal);
    }

    @Override
    public UnaryOperation.OperatorKind getOperatorKind() {
        return UnaryOperation.OperatorKind.PREFIX;
    }

    public static enum MySQLUnaryPrefixOperator implements BinaryOperatorNode.Operator
    {
        NOT(new String[]{"!", "NOT"}){

            @Override
            public MySQLConstant applyNotNull(MySQLConstant expr) {
                return MySQLConstant.createIntConstant(expr.asBooleanNotNull() ? 0L : 1L);
            }
        }
        ,
        PLUS(new String[]{"+"}){

            @Override
            public MySQLConstant applyNotNull(MySQLConstant expr) {
                return expr;
            }
        }
        ,
        MINUS(new String[]{"-"}){

            @Override
            public MySQLConstant applyNotNull(MySQLConstant expr) {
                if (expr.isString()) {
                    throw new IgnoreMeException();
                }
                if (expr.isInt()) {
                    if (!expr.isSigned()) {
                        throw new IgnoreMeException();
                    }
                    return MySQLConstant.createIntConstant(-expr.getInt());
                }
                throw new AssertionError(expr);
            }
        };

        private String[] textRepresentations;

        private MySQLUnaryPrefixOperator(String ... textRepresentations) {
            this.textRepresentations = (String[])textRepresentations.clone();
        }

        public abstract MySQLConstant applyNotNull(MySQLConstant var1);

        public static MySQLUnaryPrefixOperator getRandom() {
            return Randomly.fromOptions(MySQLUnaryPrefixOperator.values());
        }

        @Override
        public String getTextRepresentation() {
            return Randomly.fromOptions(this.textRepresentations);
        }
    }
}

