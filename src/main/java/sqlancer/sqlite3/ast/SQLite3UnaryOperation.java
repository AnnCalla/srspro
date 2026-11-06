/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.ast;

import java.util.Optional;
import sqlancer.Randomly;
import sqlancer.common.visitor.UnaryOperation;
import sqlancer.sqlite3.SQLite3CollateHelper;
import sqlancer.sqlite3.ast.SQLite3Cast;
import sqlancer.sqlite3.ast.SQLite3Constant;
import sqlancer.sqlite3.ast.SQLite3Expression;
import sqlancer.sqlite3.schema.SQLite3DataType;
import sqlancer.sqlite3.schema.SQLite3Schema;

public class SQLite3UnaryOperation
extends SQLite3Expression
implements UnaryOperation<SQLite3Expression> {
    private final UnaryOperator operation;
    private final SQLite3Expression expression;

    public SQLite3UnaryOperation(UnaryOperator operation, SQLite3Expression expression) {
        this.operation = operation;
        this.expression = expression;
    }

    @Override
    public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getImplicitCollateSequence() {
        if (this.operation == UnaryOperator.PLUS) {
            if (SQLite3CollateHelper.shouldGetSubexpressionAffinity(this.expression)) {
                return this.expression.getImplicitCollateSequence();
            }
            return null;
        }
        return null;
    }

    public UnaryOperator getOperation() {
        return this.operation;
    }

    @Override
    public SQLite3Expression getExpression() {
        return this.expression;
    }

    @Override
    public SQLite3Constant getExpectedValue() {
        if (this.expression.getExpectedValue() == null) {
            return null;
        }
        return this.operation.apply(this.expression.getExpectedValue());
    }

    @Override
    public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
        return this.expression.getExplicitCollateSequence();
    }

    @Override
    public String getOperatorRepresentation() {
        return this.operation.getTextRepresentation();
    }

    @Override
    public UnaryOperation.OperatorKind getOperatorKind() {
        return UnaryOperation.OperatorKind.PREFIX;
    }

    public static enum UnaryOperator {
        MINUS("-"){

            @Override
            public SQLite3Constant apply(SQLite3Constant constant) {
                if (constant.isNull()) {
                    return SQLite3Constant.createNullConstant();
                }
                SQLite3Constant intConstant = constant.getDataType() == SQLite3DataType.TEXT || constant.getDataType() == SQLite3DataType.BINARY ? SQLite3Cast.castToNumericFromNumOperand(constant) : constant;
                if (intConstant.getDataType() == SQLite3DataType.INT) {
                    if (intConstant.asInt() == Long.MIN_VALUE) {
                        return SQLite3Constant.createRealConstant(9.223372036854776E18);
                    }
                    return SQLite3Constant.createIntConstant(-intConstant.asInt());
                }
                if (intConstant.getDataType() == SQLite3DataType.REAL) {
                    return SQLite3Constant.createRealConstant(-intConstant.asDouble());
                }
                throw new AssertionError(intConstant);
            }
        }
        ,
        PLUS("+"){

            @Override
            public SQLite3Constant apply(SQLite3Constant constant) {
                return constant;
            }
        }
        ,
        NEGATE("~"){

            @Override
            public SQLite3Constant apply(SQLite3Constant constant) {
                SQLite3Constant intValue = SQLite3Cast.castToInt(constant);
                if (intValue.isNull()) {
                    return intValue;
                }
                return SQLite3Constant.createIntConstant(intValue.asInt() ^ 0xFFFFFFFFFFFFFFFFL);
            }
        }
        ,
        NOT("NOT"){

            @Override
            public SQLite3Constant apply(SQLite3Constant constant) {
                Optional<Boolean> boolVal = SQLite3Cast.isTrue(constant);
                if (boolVal.isPresent()) {
                    Boolean negated = boolVal.get() == false;
                    return SQLite3Constant.createBoolean(negated);
                }
                return SQLite3Constant.createNullConstant();
            }
        };

        private String textRepresentation;

        private UnaryOperator(String textRepresentation) {
            this.textRepresentation = textRepresentation;
        }

        public String toString() {
            return this.getTextRepresentation();
        }

        public String getTextRepresentation() {
            return this.textRepresentation;
        }

        public UnaryOperator getRandomOperator() {
            return Randomly.fromOptions(UnaryOperator.values());
        }

        public abstract SQLite3Constant apply(SQLite3Constant var1);
    }
}

