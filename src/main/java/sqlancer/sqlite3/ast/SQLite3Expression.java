/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.ast;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BinaryOperator;
import sqlancer.IgnoreMeException;
import sqlancer.LikeImplementationHelper;
import sqlancer.Randomly;
import sqlancer.common.ast.newast.Expression;
import sqlancer.common.visitor.BinaryOperation;
import sqlancer.common.visitor.UnaryOperation;
import sqlancer.sqlite3.SQLite3CollateHelper;
import sqlancer.sqlite3.SQLite3Provider;
import sqlancer.sqlite3.ast.SQLite3Cast;
import sqlancer.sqlite3.ast.SQLite3Constant;
import sqlancer.sqlite3.ast.SQLite3UnaryOperation;
import sqlancer.sqlite3.schema.SQLite3DataType;
import sqlancer.sqlite3.schema.SQLite3Schema;

public abstract class SQLite3Expression
implements Expression<SQLite3Schema.SQLite3Column> {
    public SQLite3Constant getExpectedValue() {
        return null;
    }

    public TypeAffinity getAffinity() {
        return TypeAffinity.NONE;
    }

    public abstract SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence();

    public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getImplicitCollateSequence() {
        return null;
    }

    public static ConstantTuple applyAffinities(TypeAffinity leftAffinity, TypeAffinity rightAffinity, SQLite3Constant leftBeforeAffinity, SQLite3Constant rightBeforeAffinity) {
        SQLite3Constant left = leftBeforeAffinity;
        SQLite3Constant right = rightBeforeAffinity;
        if (leftAffinity.isNumeric() && (rightAffinity == TypeAffinity.TEXT || rightAffinity == TypeAffinity.BLOB || rightAffinity == TypeAffinity.NONE)) {
            right = right.applyNumericAffinity();
            assert (right != null);
        } else if (rightAffinity.isNumeric() && (leftAffinity == TypeAffinity.TEXT || leftAffinity == TypeAffinity.BLOB || leftAffinity == TypeAffinity.NONE)) {
            left = left.applyNumericAffinity();
            assert (left != null);
        }
        if (leftAffinity == TypeAffinity.TEXT && rightAffinity == TypeAffinity.NONE ? (right = right.applyTextAffinity()) == null : rightAffinity == TypeAffinity.TEXT && leftAffinity == TypeAffinity.NONE && (left = left.applyTextAffinity()) == null) {
            throw new IgnoreMeException();
        }
        return new ConstantTuple(left, right);
    }

    public static class SQLite3ResultMap
    extends SQLite3Expression {
        private final SQLite3Values values;
        private final List<SQLite3ColumnName> columns;
        private final List<SQLite3Constant> summary;
        private final SQLite3DataType summaryDataType;

        public SQLite3ResultMap(SQLite3Values values, List<SQLite3ColumnName> columns, List<SQLite3Constant> summary, SQLite3DataType summaryDataType) {
            this.values = values;
            this.columns = columns;
            this.summary = summary;
            this.summaryDataType = summaryDataType;
            Map<String, List<SQLite3Constant>> vs = values.getValues();
            if (vs.get(vs.keySet().iterator().next()).size() != summary.size()) {
                throw new AssertionError();
            }
        }

        public SQLite3Values getValues() {
            return this.values;
        }

        public List<SQLite3ColumnName> getColumns() {
            return this.columns;
        }

        public List<SQLite3Constant> getSummary() {
            return this.summary;
        }

        public SQLite3DataType getSummaryDataType() {
            return this.summaryDataType;
        }

        @Override
        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
            return null;
        }
    }

    public static class SQLite3Typeof
    extends SQLite3Expression {
        private final SQLite3Expression innerExpr;

        public SQLite3Typeof(SQLite3Expression innerExpr) {
            this.innerExpr = innerExpr;
        }

        public SQLite3Expression getInnerExpr() {
            return this.innerExpr;
        }

        @Override
        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
            return null;
        }
    }

    public static class SQLite3ExpressionBag
    extends SQLite3Expression {
        private SQLite3Expression innerExpr;

        public SQLite3ExpressionBag(SQLite3Expression innerExpr) {
            this.innerExpr = innerExpr;
        }

        public void updateInnerExpr(SQLite3Expression innerExpr) {
            this.innerExpr = innerExpr;
        }

        public SQLite3Expression getInnerExpr() {
            return this.innerExpr;
        }

        @Override
        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
            return null;
        }
    }

    public static class SQLite3Values
    extends SQLite3Expression {
        private final Map<String, List<SQLite3Constant>> values;
        private final List<SQLite3Schema.SQLite3Column> columns;

        public SQLite3Values(Map<String, List<SQLite3Constant>> values, List<SQLite3Schema.SQLite3Column> columns) {
            this.values = values;
            this.columns = columns;
        }

        public Map<String, List<SQLite3Constant>> getValues() {
            return this.values;
        }

        public List<SQLite3Schema.SQLite3Column> getColumns() {
            return this.columns;
        }

        @Override
        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
            return null;
        }
    }

    public static class SQLite3TableAndColumnRef
    extends SQLite3Expression {
        private final SQLite3Schema.SQLite3Table table;

        public SQLite3TableAndColumnRef(SQLite3Schema.SQLite3Table table) {
            this.table = table;
        }

        public SQLite3Schema.SQLite3Table getTable() {
            return this.table;
        }

        public String getString() {
            StringBuilder sb = new StringBuilder();
            sb.append(this.table.getName());
            sb.append("(");
            Boolean isFirstColumn = true;
            for (SQLite3Schema.SQLite3Column c : this.table.getColumns()) {
                if (!isFirstColumn.booleanValue()) {
                    sb.append(", ");
                }
                sb.append(c.getName());
                isFirstColumn = false;
            }
            sb.append(")");
            return sb.toString();
        }

        @Override
        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
            return null;
        }
    }

    public static class SQLite3Alias
    extends SQLite3Expression {
        private final SQLite3Expression originalExpression;
        private final SQLite3Expression aliasExpression;

        public SQLite3Alias(SQLite3Expression originalExpression, SQLite3Expression aliasExpression) {
            this.originalExpression = originalExpression;
            this.aliasExpression = aliasExpression;
        }

        @Override
        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
            return null;
        }

        public SQLite3Expression getOriginalExpression() {
            return this.originalExpression;
        }

        public SQLite3Expression getAliasExpression() {
            return this.aliasExpression;
        }
    }

    public static class SQLite3WithClause
    extends SQLite3Expression {
        private final SQLite3Expression left;
        private SQLite3Expression right;

        public SQLite3WithClause(SQLite3Expression left, SQLite3Expression right) {
            this.left = left;
            this.right = right;
        }

        public SQLite3Expression getLeft() {
            return this.left;
        }

        public SQLite3Expression getRight() {
            return this.right;
        }

        public void updateRight(SQLite3Expression right) {
            this.right = right;
        }

        @Override
        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
            return null;
        }
    }

    public static class SQLite3PostfixText
    extends SQLite3Expression
    implements UnaryOperation<SQLite3Expression> {
        private final SQLite3Expression expr;
        private final String text;
        private SQLite3Constant expectedValue;

        public SQLite3PostfixText(SQLite3Expression expr, String text, SQLite3Constant expectedValue) {
            this.expr = expr;
            this.text = text;
            this.expectedValue = expectedValue;
        }

        public SQLite3PostfixText(String text, SQLite3Constant expectedValue) {
            this(null, text, expectedValue);
        }

        public String getText() {
            return this.text;
        }

        @Override
        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
            if (this.expr == null) {
                return null;
            }
            return this.expr.getExplicitCollateSequence();
        }

        @Override
        public SQLite3Constant getExpectedValue() {
            return this.expectedValue;
        }

        @Override
        public SQLite3Expression getExpression() {
            return this.expr;
        }

        @Override
        public String getOperatorRepresentation() {
            return this.getText();
        }

        @Override
        public UnaryOperation.OperatorKind getOperatorKind() {
            return UnaryOperation.OperatorKind.POSTFIX;
        }

        @Override
        public boolean omitBracketsWhenPrinting() {
            return true;
        }
    }

    public static class SQLite3Text
    extends SQLite3Expression {
        private final String text;
        private final SQLite3Constant expectedValue;

        public SQLite3Text(String text, SQLite3Constant expectedValue) {
            this.text = text;
            this.expectedValue = expectedValue;
        }

        public String getText() {
            return this.text;
        }

        @Override
        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
            return null;
        }

        @Override
        public SQLite3Constant getExpectedValue() {
            return this.expectedValue;
        }
    }

    static class ConstantTuple {
        SQLite3Constant left;
        SQLite3Constant right;

        ConstantTuple(SQLite3Constant left, SQLite3Constant right) {
            this.left = left;
            this.right = right;
        }
    }

    public static class SQLite3ColumnName
    extends SQLite3Expression {
        private final SQLite3Schema.SQLite3Column column;
        private final SQLite3Constant value;

        public SQLite3ColumnName(SQLite3Schema.SQLite3Column name, SQLite3Constant value) {
            this.column = name;
            this.value = value;
        }

        public SQLite3Schema.SQLite3Column getColumn() {
            return this.column;
        }

        @Override
        public SQLite3Constant getExpectedValue() {
            return this.value;
        }

        @Override
        public TypeAffinity getAffinity() {
            switch ((SQLite3DataType)((Object)this.column.getType())) {
                case BINARY: {
                    return TypeAffinity.BLOB;
                }
                case INT: {
                    return TypeAffinity.INTEGER;
                }
                case NONE: {
                    return TypeAffinity.NONE;
                }
                case REAL: {
                    return TypeAffinity.REAL;
                }
                case TEXT: {
                    return TypeAffinity.TEXT;
                }
            }
            throw new AssertionError(this.column);
        }

        @Override
        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
            return null;
        }

        @Override
        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getImplicitCollateSequence() {
            return this.column.getCollateSequence();
        }

        public static SQLite3ColumnName createDummy(String string) {
            return new SQLite3ColumnName(SQLite3Schema.SQLite3Column.createDummy(string), null);
        }
    }

    public static class Sqlite3BinaryOperation
    extends SQLite3Expression
    implements BinaryOperation<SQLite3Expression> {
        private final BinaryOperator operation;
        private final SQLite3Expression left;
        private final SQLite3Expression right;

        @Override
        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
            if (this.left.getExplicitCollateSequence() != null) {
                return this.left.getExplicitCollateSequence();
            }
            return this.right.getExplicitCollateSequence();
        }

        public Sqlite3BinaryOperation(SQLite3Expression left, SQLite3Expression right, BinaryOperator operation) {
            this.left = left;
            this.right = right;
            this.operation = operation;
        }

        public BinaryOperator getOperator() {
            return this.operation;
        }

        @Override
        public SQLite3Expression getLeft() {
            return this.left;
        }

        @Override
        public SQLite3Expression getRight() {
            return this.right;
        }

        @Override
        public SQLite3Constant getExpectedValue() {
            if (this.left.getExpectedValue() == null || this.right.getExpectedValue() == null) {
                return null;
            }
            SQLite3Constant result = this.operation.applyOperand(this.left.getExpectedValue(), this.left.getAffinity(), this.right.getExpectedValue(), this.right.getAffinity());
            if (result != null && result.isReal()) {
                SQLite3Cast.checkDoubleIsInsideDangerousRange(result.asDouble());
            }
            return result;
        }

        public static Sqlite3BinaryOperation create(SQLite3Expression leftVal, SQLite3Expression rightVal, BinaryOperator op) {
            return new Sqlite3BinaryOperation(leftVal, rightVal, op);
        }

        @Override
        public String getOperatorRepresentation() {
            return Randomly.fromOptions(this.operation.textRepresentation);
        }

        public static enum BinaryOperator {
            CONCATENATE(new String[]{"||"}){

                @Override
                public SQLite3Constant apply(SQLite3Constant left, SQLite3Constant right) {
                    if (left.getExpectedValue() == null || right.getExpectedValue() == null) {
                        return null;
                    }
                    if (!(SQLite3Provider.allowFloatingPointFp || left.getDataType() != SQLite3DataType.REAL && right.getDataType() != SQLite3DataType.REAL)) {
                        throw new IgnoreMeException();
                    }
                    if (left.getExpectedValue().isNull() || right.getExpectedValue().isNull()) {
                        return SQLite3Constant.createNullConstant();
                    }
                    SQLite3Constant leftText = SQLite3Cast.castToText(left);
                    SQLite3Constant rightText = SQLite3Cast.castToText(right);
                    if (leftText == null || rightText == null) {
                        return null;
                    }
                    return SQLite3Constant.createTextConstant(leftText.asString() + rightText.asString());
                }
            }
            ,
            MULTIPLY(new String[]{"*"}){

                @Override
                SQLite3Constant apply(SQLite3Constant left, SQLite3Constant right) {
                    return null;
                }
            }
            ,
            DIVIDE(new String[]{"/"}){

                @Override
                SQLite3Constant apply(SQLite3Constant left, SQLite3Constant right) {
                    return null;
                }
            }
            ,
            REMAINDER(new String[]{"%"}){

                @Override
                SQLite3Constant apply(SQLite3Constant left, SQLite3Constant right) {
                    return null;
                }
            }
            ,
            PLUS(new String[]{"+"}){

                @Override
                SQLite3Constant apply(SQLite3Constant left, SQLite3Constant right) {
                    return null;
                }
            }
            ,
            MINUS(new String[]{"-"}){

                @Override
                SQLite3Constant apply(SQLite3Constant left, SQLite3Constant right) {
                    return null;
                }
            }
            ,
            SHIFT_LEFT(new String[]{"<<"}){

                @Override
                SQLite3Constant apply(SQLite3Constant left, SQLite3Constant right) {
                    return this.applyIntOperation(left, right, (leftResult, rightResult) -> {
                        if (rightResult >= 0L) {
                            if (rightResult >= 64L) {
                                return 0L;
                            }
                            return leftResult << (int)rightResult.longValue();
                        }
                        if (rightResult == Long.MIN_VALUE) {
                            return leftResult >= 0L ? 0L : -1L;
                        }
                        return SHIFT_RIGHT.apply(left, SQLite3Constant.createIntConstant(-rightResult.longValue())).asInt();
                    });
                }
            }
            ,
            SHIFT_RIGHT(new String[]{">>"}){

                @Override
                SQLite3Constant apply(SQLite3Constant left, SQLite3Constant right) {
                    return this.applyIntOperation(left, right, (leftResult, rightResult) -> {
                        if (rightResult >= 0L) {
                            if (rightResult >= 64L) {
                                return leftResult >= 0L ? 0L : -1L;
                            }
                            return leftResult >> (int)rightResult.longValue();
                        }
                        if (rightResult == Long.MIN_VALUE) {
                            return 0L;
                        }
                        return SHIFT_LEFT.apply(left, SQLite3Constant.createIntConstant(-rightResult.longValue())).asInt();
                    });
                }
            }
            ,
            ARITHMETIC_AND(new String[]{"&"}){

                @Override
                SQLite3Constant apply(SQLite3Constant left, SQLite3Constant right) {
                    return this.applyIntOperation(left, right, (a, b) -> a & b);
                }
            }
            ,
            ARITHMETIC_OR(new String[]{"|"}){

                @Override
                SQLite3Constant apply(SQLite3Constant left, SQLite3Constant right) {
                    return this.applyIntOperation(left, right, (a, b) -> a | b);
                }
            }
            ,
            AND(new String[]{"AND"}){

                @Override
                public SQLite3Constant apply(SQLite3Constant left, SQLite3Constant right) {
                    if (left.getExpectedValue() == null || right.getExpectedValue() == null) {
                        return null;
                    }
                    Optional<Boolean> leftBoolVal = SQLite3Cast.isTrue(left.getExpectedValue());
                    Optional<Boolean> rightBoolVal = SQLite3Cast.isTrue(right.getExpectedValue());
                    if (leftBoolVal.isPresent() && !leftBoolVal.get().booleanValue()) {
                        return SQLite3Constant.createFalse();
                    }
                    if (rightBoolVal.isPresent() && !rightBoolVal.get().booleanValue()) {
                        return SQLite3Constant.createFalse();
                    }
                    if (!rightBoolVal.isPresent() || !leftBoolVal.isPresent()) {
                        return SQLite3Constant.createNullConstant();
                    }
                    return SQLite3Constant.createTrue();
                }
            }
            ,
            OR(new String[]{"OR"}){

                @Override
                public SQLite3Constant apply(SQLite3Constant left, SQLite3Constant right) {
                    if (left.getExpectedValue() == null || right.getExpectedValue() == null) {
                        return null;
                    }
                    Optional<Boolean> leftBoolVal = SQLite3Cast.isTrue(left.getExpectedValue());
                    Optional<Boolean> rightBoolVal = SQLite3Cast.isTrue(right.getExpectedValue());
                    if (leftBoolVal.isPresent() && leftBoolVal.get().booleanValue()) {
                        return SQLite3Constant.createTrue();
                    }
                    if (rightBoolVal.isPresent() && rightBoolVal.get().booleanValue()) {
                        return SQLite3Constant.createTrue();
                    }
                    if (!rightBoolVal.isPresent() || !leftBoolVal.isPresent()) {
                        return SQLite3Constant.createNullConstant();
                    }
                    return SQLite3Constant.createFalse();
                }
            };

            private final String[] textRepresentation;

            private BinaryOperator(String ... textRepresentation) {
                this.textRepresentation = (String[])textRepresentation.clone();
            }

            public static BinaryOperator getRandomOperator() {
                return Randomly.fromOptions(BinaryOperator.values());
            }

            public String getTextRepresentation() {
                return Randomly.fromOptions(this.textRepresentation);
            }

            public SQLite3Constant applyOperand(SQLite3Constant left, TypeAffinity leftAffinity, SQLite3Constant right, TypeAffinity rightAffinity) {
                return this.apply(left, right);
            }

            public SQLite3Constant applyIntOperation(SQLite3Constant left, SQLite3Constant right, java.util.function.BinaryOperator<Long> func) {
                if (left.isNull() || right.isNull()) {
                    return SQLite3Constant.createNullConstant();
                }
                SQLite3Constant leftInt = SQLite3Cast.castToInt(left);
                SQLite3Constant rightInt = SQLite3Cast.castToInt(right);
                long result = (Long)func.apply(leftInt.asInt(), rightInt.asInt());
                return SQLite3Constant.createIntConstant(result);
            }

            SQLite3Constant apply(SQLite3Constant left, SQLite3Constant right) {
                return null;
            }
        }
    }

    public static class BinaryComparisonOperation
    extends SQLite3Expression
    implements BinaryOperation<SQLite3Expression> {
        private final BinaryComparisonOperator operation;
        private final SQLite3Expression left;
        private final SQLite3Expression right;

        public BinaryComparisonOperation(SQLite3Expression left, SQLite3Expression right, BinaryComparisonOperator operation) {
            this.left = left;
            this.right = right;
            this.operation = operation;
        }

        public BinaryComparisonOperator getOperator() {
            return this.operation;
        }

        @Override
        public SQLite3Expression getLeft() {
            return this.left;
        }

        @Override
        public SQLite3Expression getRight() {
            return this.right;
        }

        @Override
        public SQLite3Constant getExpectedValue() {
            SQLite3Constant leftExpected = this.left.getExpectedValue();
            SQLite3Constant rightExpected = this.right.getExpectedValue();
            if (leftExpected == null || rightExpected == null) {
                return null;
            }
            TypeAffinity leftAffinity = this.left.getAffinity();
            TypeAffinity rightAffinity = this.right.getAffinity();
            return this.operation.applyOperand(leftExpected, leftAffinity, rightExpected, rightAffinity, this.left, this.right, this.operation.shouldApplyAffinity());
        }

        public static BinaryComparisonOperation create(SQLite3Expression leftVal, SQLite3Expression rightVal, BinaryComparisonOperator op) {
            return new BinaryComparisonOperation(leftVal, rightVal, op);
        }

        @Override
        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
            if (this.left.getExplicitCollateSequence() != null) {
                return this.left.getExplicitCollateSequence();
            }
            return this.right.getExplicitCollateSequence();
        }

        @Override
        public String getOperatorRepresentation() {
            return this.operation.getTextRepresentation();
        }

        public static enum BinaryComparisonOperator {
            SMALLER(new String[]{"<"}){

                @Override
                SQLite3Constant apply(SQLite3Constant left, SQLite3Constant right, SQLite3Schema.SQLite3Column.SQLite3CollateSequence collate) {
                    return left.applyLess(right, collate);
                }
            }
            ,
            SMALLER_EQUALS(new String[]{"<="}){

                @Override
                SQLite3Constant apply(SQLite3Constant left, SQLite3Constant right, SQLite3Schema.SQLite3Column.SQLite3CollateSequence collate) {
                    SQLite3Constant lessThan = left.applyLess(right, collate);
                    if (lessThan == null) {
                        return null;
                    }
                    if (lessThan.getDataType() == SQLite3DataType.INT && lessThan.asInt() == 0L) {
                        return left.applyEquals(right, collate);
                    }
                    return lessThan;
                }
            }
            ,
            GREATER(new String[]{">"}){

                @Override
                SQLite3Constant apply(SQLite3Constant left, SQLite3Constant right, SQLite3Schema.SQLite3Column.SQLite3CollateSequence collate) {
                    SQLite3Constant equals = left.applyEquals(right, collate);
                    if (equals == null) {
                        return null;
                    }
                    if (equals.getDataType() == SQLite3DataType.INT && equals.asInt() == 1L) {
                        return SQLite3Constant.createFalse();
                    }
                    SQLite3Constant applyLess = left.applyLess(right, collate);
                    if (applyLess == null) {
                        return null;
                    }
                    return SQLite3UnaryOperation.UnaryOperator.NOT.apply(applyLess);
                }
            }
            ,
            GREATER_EQUALS(new String[]{">="}){

                @Override
                SQLite3Constant apply(SQLite3Constant left, SQLite3Constant right, SQLite3Schema.SQLite3Column.SQLite3CollateSequence collate) {
                    SQLite3Constant equals = left.applyEquals(right, collate);
                    if (equals == null) {
                        return null;
                    }
                    if (equals.getDataType() == SQLite3DataType.INT && equals.asInt() == 1L) {
                        return SQLite3Constant.createTrue();
                    }
                    SQLite3Constant applyLess = left.applyLess(right, collate);
                    if (applyLess == null) {
                        return null;
                    }
                    return SQLite3UnaryOperation.UnaryOperator.NOT.apply(applyLess);
                }
            }
            ,
            EQUALS(new String[]{"=", "=="}){

                @Override
                SQLite3Constant apply(SQLite3Constant left, SQLite3Constant right, SQLite3Schema.SQLite3Column.SQLite3CollateSequence collate) {
                    return left.applyEquals(right, collate);
                }
            }
            ,
            NOT_EQUALS(new String[]{"!=", "<>"}){

                @Override
                SQLite3Constant apply(SQLite3Constant left, SQLite3Constant right, SQLite3Schema.SQLite3Column.SQLite3CollateSequence collate) {
                    if (left == null || right == null) {
                        return null;
                    }
                    if (left.isNull() || right.isNull()) {
                        return SQLite3Constant.createNullConstant();
                    }
                    SQLite3Constant applyEquals = left.applyEquals(right, collate);
                    if (applyEquals == null) {
                        return null;
                    }
                    boolean equals = applyEquals.asInt() == 1L;
                    return SQLite3Constant.createBoolean(!equals);
                }
            }
            ,
            IS(new String[]{"IS"}){

                @Override
                SQLite3Constant apply(SQLite3Constant left, SQLite3Constant right, SQLite3Schema.SQLite3Column.SQLite3CollateSequence collate) {
                    if (left == null || right == null) {
                        return null;
                    }
                    if (left.isNull()) {
                        return SQLite3Constant.createBoolean(right.isNull());
                    }
                    if (right.isNull()) {
                        return SQLite3Constant.createFalse();
                    }
                    return left.applyEquals(right, collate);
                }
            }
            ,
            IS_NOT(new String[]{"IS NOT"}){

                @Override
                SQLite3Constant apply(SQLite3Constant left, SQLite3Constant right, SQLite3Schema.SQLite3Column.SQLite3CollateSequence collate) {
                    if (left == null || right == null) {
                        return null;
                    }
                    if (left.isNull()) {
                        return SQLite3Constant.createBoolean(!right.isNull());
                    }
                    if (right.isNull()) {
                        return SQLite3Constant.createTrue();
                    }
                    SQLite3Constant applyEquals = left.applyEquals(right, collate);
                    if (applyEquals == null) {
                        return null;
                    }
                    boolean equals = applyEquals.asInt() == 1L;
                    return SQLite3Constant.createBoolean(!equals);
                }
            }
            ,
            LIKE(new String[]{"LIKE"}){

                @Override
                public boolean shouldApplyAffinity() {
                    return false;
                }

                @Override
                SQLite3Constant apply(SQLite3Constant left, SQLite3Constant right, SQLite3Schema.SQLite3Column.SQLite3CollateSequence collate) {
                    if (left == null || right == null) {
                        return null;
                    }
                    if (left.isNull() || right.isNull()) {
                        return SQLite3Constant.createNullConstant();
                    }
                    SQLite3Constant leftStr = SQLite3Cast.castToText(left);
                    SQLite3Constant rightStr = SQLite3Cast.castToText(right);
                    if (leftStr == null || rightStr == null) {
                        return null;
                    }
                    boolean val = LikeImplementationHelper.match(leftStr.asString(), rightStr.asString(), 0, 0, false);
                    return SQLite3Constant.createBoolean(val);
                }
            }
            ,
            GLOB(new String[]{"GLOB"}){

                @Override
                public boolean shouldApplyAffinity() {
                    return false;
                }

                @Override
                SQLite3Constant apply(SQLite3Constant left, SQLite3Constant right, SQLite3Schema.SQLite3Column.SQLite3CollateSequence collate) {
                    if (left == null || right == null) {
                        return null;
                    }
                    if (left.isNull() || right.isNull()) {
                        return SQLite3Constant.createNullConstant();
                    }
                    SQLite3Constant leftStr = SQLite3Cast.castToText(left);
                    SQLite3Constant rightStr = SQLite3Cast.castToText(right);
                    if (leftStr == null || rightStr == null) {
                        return null;
                    }
                    boolean val = this.match(leftStr.asString(), rightStr.asString(), 0, 0);
                    return SQLite3Constant.createBoolean(val);
                }

                /*
                 * Enabled force condition propagation
                 * Lifted jumps to return sites
                 */
                private boolean match(String str, String regex, int regexPosition, int strPosition) {
                    if (strPosition == str.length() && regexPosition == regex.length()) {
                        return true;
                    }
                    if (regexPosition >= regex.length()) {
                        return false;
                    }
                    char cur = regex.charAt(regexPosition);
                    if (strPosition >= str.length()) {
                        if (cur != '*') return false;
                        return this.match(str, regex, regexPosition + 1, strPosition);
                    }
                    switch (cur) {
                        case '[': {
                            boolean inverted;
                            int endingBrackets = regexPosition;
                            do {
                                if (++endingBrackets < regex.length()) continue;
                                return false;
                            } while (regex.charAt(endingBrackets) != ']');
                            StringBuilder patternInBrackets = new StringBuilder(regex.substring(regexPosition + 1, endingBrackets));
                            if (patternInBrackets.toString().startsWith("^")) {
                                if (patternInBrackets.length() <= 1) return false;
                                inverted = true;
                                patternInBrackets = new StringBuilder(patternInBrackets.substring(1));
                            } else {
                                inverted = false;
                            }
                            int currentSearchIndex = 0;
                            boolean found = false;
                            do {
                                int minusPosition;
                                boolean minusAtBoundaries;
                                boolean bl = minusAtBoundaries = (minusPosition = patternInBrackets.toString().indexOf(45, currentSearchIndex)) == 0 || minusPosition == patternInBrackets.length() - 1;
                                if (minusPosition == -1 || minusAtBoundaries) break;
                                found = true;
                                StringBuilder expandedPattern = new StringBuilder();
                                for (char start = patternInBrackets.charAt(minusPosition - 1); start < patternInBrackets.charAt(minusPosition + 1); start = (char)(start + '\u0001')) {
                                    expandedPattern.append(start);
                                }
                                patternInBrackets.replace(minusPosition, minusPosition + 1, expandedPattern.toString());
                                currentSearchIndex = minusPosition + expandedPattern.length();
                            } while (found);
                            if (patternInBrackets.length() <= 0) return false;
                            char textChar = str.charAt(strPosition);
                            boolean contains = patternInBrackets.toString().contains(Character.toString(textChar));
                            if ((!contains || inverted) && (contains || !inverted)) return false;
                            return this.match(str, regex, endingBrackets + 1, strPosition + 1);
                        }
                        case '*': {
                            boolean foundMatch = this.match(str, regex, regexPosition, strPosition + 1);
                            if (foundMatch) return true;
                            return this.match(str, regex, regexPosition + 1, strPosition);
                        }
                        case '?': {
                            return this.match(str, regex, regexPosition + 1, strPosition + 1);
                        }
                    }
                    if (cur != str.charAt(strPosition)) return false;
                    return this.match(str, regex, regexPosition + 1, strPosition + 1);
                }
            };

            private final String[] textRepresentation;

            SQLite3Constant apply(SQLite3Constant left, SQLite3Constant right, SQLite3Schema.SQLite3Column.SQLite3CollateSequence collate) {
                return null;
            }

            public boolean shouldApplyAffinity() {
                return true;
            }

            private BinaryComparisonOperator(String ... textRepresentation) {
                this.textRepresentation = (String[])textRepresentation.clone();
            }

            public static BinaryComparisonOperator getRandomOperator() {
                return Randomly.fromOptions(BinaryComparisonOperator.values());
            }

            public static BinaryComparisonOperator getRandomRowValueOperator() {
                return Randomly.fromOptions(SMALLER, SMALLER_EQUALS, GREATER, GREATER_EQUALS, EQUALS, NOT_EQUALS);
            }

            public String getTextRepresentation() {
                return Randomly.fromOptions(this.textRepresentation);
            }

            public SQLite3Constant applyOperand(SQLite3Constant leftBeforeAffinity, TypeAffinity leftAffinity, SQLite3Constant rightBeforeAffinity, TypeAffinity rightAffinity, SQLite3Expression origLeft, SQLite3Expression origRight, boolean applyAffinity) {
                SQLite3Constant right;
                SQLite3Constant left;
                if (applyAffinity) {
                    ConstantTuple vals = SQLite3Expression.applyAffinities(leftAffinity, rightAffinity, leftBeforeAffinity, rightBeforeAffinity);
                    left = vals.left;
                    right = vals.right;
                } else {
                    left = leftBeforeAffinity;
                    right = rightBeforeAffinity;
                }
                SQLite3Schema.SQLite3Column.SQLite3CollateSequence seq = origLeft.getExplicitCollateSequence();
                if (seq == null) {
                    seq = origRight.getExplicitCollateSequence();
                }
                if (seq == null) {
                    seq = origLeft.getImplicitCollateSequence();
                }
                if (seq == null) {
                    seq = origRight.getImplicitCollateSequence();
                }
                if (seq == null) {
                    seq = SQLite3Schema.SQLite3Column.SQLite3CollateSequence.BINARY;
                }
                return this.apply(left, right, seq);
            }
        }
    }

    public static class MatchOperation
    extends SQLite3Expression {
        private final SQLite3Expression left;
        private final SQLite3Expression right;

        public MatchOperation(SQLite3Expression left, SQLite3Expression right) {
            this.left = left;
            this.right = right;
        }

        @Override
        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
            return null;
        }

        public SQLite3Expression getLeft() {
            return this.left;
        }

        public SQLite3Expression getRight() {
            return this.right;
        }
    }

    public static class InOperation
    extends SQLite3Expression {
        private final SQLite3Expression left;
        private List<SQLite3Expression> rightExpressionList;
        private SQLite3Expression rightSelect;

        public InOperation(SQLite3Expression left, List<SQLite3Expression> right) {
            this.left = left;
            this.rightExpressionList = right;
        }

        public InOperation(SQLite3Expression left, SQLite3Expression select) {
            this.left = left;
            this.rightSelect = select;
        }

        public SQLite3Expression getLeft() {
            return this.left;
        }

        public List<SQLite3Expression> getRightExpressionList() {
            return this.rightExpressionList;
        }

        public SQLite3Expression getRightSelect() {
            return this.rightSelect;
        }

        @Override
        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
            if (this.left.getExplicitCollateSequence() != null) {
                return this.left.getExplicitCollateSequence();
            }
            return null;
        }

        @Override
        public SQLite3Constant getExpectedValue() {
            if (this.left.getExpectedValue() == null) {
                return null;
            }
            if (this.rightExpressionList.isEmpty()) {
                return SQLite3Constant.createFalse();
            }
            if (this.left.getExpectedValue().isNull()) {
                return SQLite3Constant.createNullConstant();
            }
            boolean containsNull = false;
            for (SQLite3Expression expr : this.getRightExpressionList()) {
                if (expr.getExpectedValue() == null) {
                    return null;
                }
                SQLite3Schema.SQLite3Column.SQLite3CollateSequence collate = this.getExplicitCollateSequence();
                if (collate == null) {
                    collate = this.left.getImplicitCollateSequence();
                }
                if (collate == null) {
                    collate = SQLite3Schema.SQLite3Column.SQLite3CollateSequence.BINARY;
                }
                ConstantTuple convertedConstants = InOperation.applyAffinities(this.left.getAffinity(), TypeAffinity.NONE, this.left.getExpectedValue(), expr.getExpectedValue());
                SQLite3Constant equals = this.left.getExpectedValue().applyEquals(convertedConstants.right, collate);
                Optional<Boolean> isEquals = SQLite3Cast.isTrue(equals);
                if (isEquals.isPresent() && isEquals.get().booleanValue()) {
                    return SQLite3Constant.createTrue();
                }
                if (isEquals.isPresent()) continue;
                containsNull = true;
            }
            if (containsNull) {
                return SQLite3Constant.createNullConstant();
            }
            return SQLite3Constant.createFalse();
        }
    }

    public static class SQLite3PostfixUnaryOperation
    extends SQLite3Expression
    implements UnaryOperation<SQLite3Expression> {
        private final PostfixUnaryOperator operation;
        private final SQLite3Expression expression;

        public SQLite3PostfixUnaryOperation(PostfixUnaryOperator operation, SQLite3Expression expression) {
            this.operation = operation;
            this.expression = expression;
        }

        public PostfixUnaryOperator getOperation() {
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
            return UnaryOperation.OperatorKind.POSTFIX;
        }

        public static enum PostfixUnaryOperator {
            ISNULL("ISNULL"){

                @Override
                public SQLite3Constant apply(SQLite3Constant expectedValue) {
                    if (expectedValue.isNull()) {
                        return SQLite3Constant.createTrue();
                    }
                    return SQLite3Constant.createFalse();
                }
            }
            ,
            NOT_NULL("NOT NULL"){

                @Override
                public SQLite3Constant apply(SQLite3Constant expectedValue) {
                    if (expectedValue.isNull()) {
                        return SQLite3Constant.createFalse();
                    }
                    return SQLite3Constant.createTrue();
                }
            }
            ,
            NOTNULL("NOTNULL"){

                @Override
                public SQLite3Constant apply(SQLite3Constant expectedValue) {
                    if (expectedValue.isNull()) {
                        return SQLite3Constant.createFalse();
                    }
                    return SQLite3Constant.createTrue();
                }
            }
            ,
            IS_TRUE("IS TRUE"){

                @Override
                public SQLite3Constant apply(SQLite3Constant expectedValue) {
                    if (expectedValue.isNull()) {
                        return SQLite3Constant.createIntConstant(0L);
                    }
                    return SQLite3Cast.asBoolean(expectedValue);
                }
            }
            ,
            IS_FALSE("IS FALSE"){

                @Override
                public SQLite3Constant apply(SQLite3Constant expectedValue) {
                    if (expectedValue.isNull()) {
                        return SQLite3Constant.createIntConstant(0L);
                    }
                    return SQLite3UnaryOperation.UnaryOperator.NOT.apply(SQLite3Cast.asBoolean(expectedValue));
                }
            };

            private final String textRepresentation;

            private PostfixUnaryOperator(String textRepresentation) {
                this.textRepresentation = textRepresentation;
            }

            public String toString() {
                return this.getTextRepresentation();
            }

            public String getTextRepresentation() {
                return this.textRepresentation;
            }

            public static PostfixUnaryOperator getRandomOperator() {
                return Randomly.fromOptions(PostfixUnaryOperator.values());
            }

            public abstract SQLite3Constant apply(SQLite3Constant var1);
        }
    }

    public static class CollateOperation
    extends SQLite3Expression {
        private final SQLite3Expression expression;
        private final SQLite3Schema.SQLite3Column.SQLite3CollateSequence collate;

        public CollateOperation(SQLite3Expression expression, SQLite3Schema.SQLite3Column.SQLite3CollateSequence collate) {
            this.expression = expression;
            this.collate = collate;
        }

        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getCollate() {
            return this.collate;
        }

        public SQLite3Expression getExpression() {
            return this.expression;
        }

        @Override
        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
            return this.collate;
        }

        @Override
        public SQLite3Constant getExpectedValue() {
            return this.expression.getExpectedValue();
        }

        @Override
        public TypeAffinity getAffinity() {
            return this.expression.getAffinity();
        }
    }

    public static class SQLite3OrderingTerm
    extends SQLite3Expression {
        private final SQLite3Expression expression;
        private final Ordering ordering;

        public SQLite3OrderingTerm(SQLite3Expression expression, Ordering ordering) {
            this.expression = expression;
            this.ordering = ordering;
        }

        public SQLite3Expression getExpression() {
            return this.expression;
        }

        public Ordering getOrdering() {
            return this.ordering;
        }

        @Override
        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
            return this.expression.getExplicitCollateSequence();
        }

        public static enum Ordering {
            ASC,
            DESC;


            public static Ordering getRandomValue() {
                return Randomly.fromOptions(Ordering.values());
            }
        }
    }

    public static class Function
    extends SQLite3Expression {
        private final SQLite3Expression[] arguments;
        private final String name;

        public Function(String name, SQLite3Expression ... arguments) {
            this.name = name;
            this.arguments = (SQLite3Expression[])arguments.clone();
        }

        public SQLite3Expression[] getArguments() {
            return (SQLite3Expression[])this.arguments.clone();
        }

        public String getName() {
            return this.name;
        }

        @Override
        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
            for (SQLite3Expression arg : this.arguments) {
                if (arg.getExplicitCollateSequence() == null) continue;
                return arg.getExplicitCollateSequence();
            }
            return null;
        }
    }

    public static class BetweenOperation
    extends SQLite3Expression {
        private final SQLite3Expression expr;
        private final boolean negated;
        private final SQLite3Expression left;
        private final SQLite3Expression right;

        public BetweenOperation(SQLite3Expression expr, boolean negated, SQLite3Expression left, SQLite3Expression right) {
            this.expr = expr;
            this.negated = negated;
            this.left = left;
            this.right = right;
        }

        public SQLite3Expression getExpression() {
            return this.expr;
        }

        public boolean isNegated() {
            return this.negated;
        }

        public SQLite3Expression getLeft() {
            return this.left;
        }

        public SQLite3Expression getRight() {
            return this.right;
        }

        @Override
        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
            if (this.expr.getExplicitCollateSequence() != null) {
                return this.expr.getExplicitCollateSequence();
            }
            if (this.left.getExplicitCollateSequence() != null) {
                return this.left.getExplicitCollateSequence();
            }
            return this.right.getExplicitCollateSequence();
        }

        @Override
        public SQLite3Constant getExpectedValue() {
            return this.getTopNode().getExpectedValue();
        }

        public SQLite3Expression getTopNode() {
            BinaryComparisonOperation leftOp = new BinaryComparisonOperation(this.expr, this.left, BinaryComparisonOperation.BinaryComparisonOperator.GREATER_EQUALS);
            BinaryComparisonOperation rightOp = new BinaryComparisonOperation(this.expr, this.right, BinaryComparisonOperation.BinaryComparisonOperator.SMALLER_EQUALS);
            Sqlite3BinaryOperation and = new Sqlite3BinaryOperation(leftOp, rightOp, Sqlite3BinaryOperation.BinaryOperator.AND);
            if (this.negated) {
                return new SQLite3UnaryOperation(SQLite3UnaryOperation.UnaryOperator.NOT, and);
            }
            return and;
        }
    }

    public static class Cast
    extends SQLite3Expression {
        private final TypeLiteral type;
        private final SQLite3Expression expression;

        public Cast(TypeLiteral typeofExpr, SQLite3Expression expression) {
            this.type = typeofExpr;
            this.expression = expression;
        }

        public SQLite3Expression getExpression() {
            return this.expression;
        }

        public TypeLiteral getType() {
            return this.type;
        }

        @Override
        public SQLite3Constant getExpectedValue() {
            if (this.expression.getExpectedValue() == null) {
                return null;
            }
            return this.type.type.apply(this.expression.getExpectedValue());
        }

        @Override
        public TypeAffinity getAffinity() {
            switch (this.type.type) {
                case BLOB: {
                    return TypeAffinity.BLOB;
                }
                case INTEGER: {
                    return TypeAffinity.INTEGER;
                }
                case NUMERIC: {
                    return TypeAffinity.NUMERIC;
                }
                case REAL: {
                    return TypeAffinity.REAL;
                }
                case TEXT: {
                    return TypeAffinity.TEXT;
                }
            }
            throw new AssertionError();
        }

        @Override
        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
            return this.expression.getExplicitCollateSequence();
        }

        @Override
        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getImplicitCollateSequence() {
            if (SQLite3CollateHelper.shouldGetSubexpressionAffinity(this.expression)) {
                return this.expression.getImplicitCollateSequence();
            }
            return null;
        }
    }

    public static class TypeLiteral {
        private final Type type;

        public TypeLiteral(Type type) {
            this.type = type;
        }

        public Type getType() {
            return this.type;
        }

        public static enum Type {
            TEXT{

                @Override
                public SQLite3Constant apply(SQLite3Constant cons) {
                    return SQLite3Cast.castToText(cons);
                }
            }
            ,
            REAL{

                @Override
                public SQLite3Constant apply(SQLite3Constant cons) {
                    return SQLite3Cast.castToReal(cons);
                }
            }
            ,
            INTEGER{

                @Override
                public SQLite3Constant apply(SQLite3Constant cons) {
                    return SQLite3Cast.castToInt(cons);
                }
            }
            ,
            NUMERIC{

                @Override
                public SQLite3Constant apply(SQLite3Constant cons) {
                    return SQLite3Cast.castToNumeric(cons);
                }
            }
            ,
            BLOB{

                @Override
                public SQLite3Constant apply(SQLite3Constant cons) {
                    return SQLite3Cast.castToBlob(cons);
                }
            };


            public abstract SQLite3Constant apply(SQLite3Constant var1);
        }
    }

    public static class Subquery
    extends SQLite3Expression {
        private final String query;

        public Subquery(String query) {
            this.query = query;
        }

        public static SQLite3Expression create(String query) {
            return new Subquery(query);
        }

        public String getQuery() {
            return this.query;
        }

        @Override
        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
            return null;
        }
    }

    public static class Join
    extends SQLite3Expression
    implements sqlancer.common.ast.newast.Join<SQLite3Expression, SQLite3Schema.SQLite3Table, SQLite3Schema.SQLite3Column> {
        private final SQLite3Schema.SQLite3Table table;
        private SQLite3Expression onClause;
        private JoinType type;

        public Join(Join other) {
            this.table = other.table;
            this.onClause = other.onClause;
            this.type = other.type;
        }

        public Join(SQLite3Schema.SQLite3Table table, SQLite3Expression onClause, JoinType type) {
            this.table = table;
            this.onClause = onClause;
            this.type = type;
        }

        public Join(SQLite3Schema.SQLite3Table table, JoinType type) {
            this.table = table;
            if (type != JoinType.NATURAL) {
                throw new AssertionError();
            }
            this.onClause = null;
            this.type = type;
        }

        public SQLite3Schema.SQLite3Table getTable() {
            return this.table;
        }

        public SQLite3Expression getOnClause() {
            return this.onClause;
        }

        public JoinType getType() {
            return this.type;
        }

        @Override
        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
            return null;
        }

        @Override
        public void setOnClause(SQLite3Expression onClause) {
            this.onClause = onClause;
        }

        public void setType(JoinType type) {
            this.type = type;
        }

        public static enum JoinType {
            INNER,
            CROSS,
            OUTER,
            NATURAL,
            RIGHT,
            FULL,
            SEMI,
            ANTI;

        }
    }

    public static class SQLite3Exist
    extends SQLite3Expression {
        private final SQLite3Expression select;
        private boolean negated;

        public SQLite3Exist(SQLite3Expression select, boolean negated) {
            this.select = select;
            this.negated = negated;
        }

        public void setNegated(boolean negated) {
            this.negated = negated;
        }

        public boolean getNegated() {
            return this.negated;
        }

        public SQLite3Expression getExpression() {
            return this.select;
        }

        @Override
        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
            return null;
        }
    }

    public static enum TypeAffinity {
        INTEGER,
        TEXT,
        BLOB,
        REAL,
        NUMERIC,
        NONE;


        public boolean isNumeric() {
            return this == INTEGER || this == REAL || this == NUMERIC;
        }
    }

    public static class SQLite3Distinct
    extends SQLite3Expression {
        private final SQLite3Expression expr;

        public SQLite3Distinct(SQLite3Expression expr) {
            this.expr = expr;
        }

        @Override
        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
            return this.expr.getExplicitCollateSequence();
        }

        @Override
        public SQLite3Constant getExpectedValue() {
            return this.expr.getExpectedValue();
        }

        public SQLite3Expression getExpression() {
            return this.expr;
        }

        @Override
        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getImplicitCollateSequence() {
            return this.expr.getImplicitCollateSequence();
        }
    }

    public static class SQLite3TableReference
    extends SQLite3Expression {
        private final String indexedBy;
        private final SQLite3Schema.SQLite3Table table;

        public SQLite3TableReference(String indexedBy, SQLite3Schema.SQLite3Table table) {
            this.indexedBy = indexedBy;
            this.table = table;
        }

        public SQLite3TableReference(SQLite3Schema.SQLite3Table table) {
            this.indexedBy = null;
            this.table = table;
        }

        @Override
        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
            return null;
        }

        public SQLite3Schema.SQLite3Table getTable() {
            return this.table;
        }

        public String getIndexedBy() {
            return this.indexedBy;
        }
    }
}

