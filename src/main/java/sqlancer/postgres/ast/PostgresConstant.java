/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.ast;

import java.math.BigDecimal;
import sqlancer.IgnoreMeException;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.ast.PostgresExpression;

public abstract class PostgresConstant
implements PostgresExpression {
    public abstract String getTextRepresentation();

    public abstract String getUnquotedTextRepresentation();

    public static PostgresConstant createNullConstant() {
        return new PostgresNullConstant();
    }

    public String asString() {
        throw new UnsupportedOperationException(this.toString());
    }

    public boolean isString() {
        return false;
    }

    public static PostgresConstant createIntConstant(long val) {
        return new IntConstant(val);
    }

    public static PostgresConstant createBooleanConstant(boolean val) {
        return new BooleanConstant(val);
    }

    @Override
    public PostgresConstant getExpectedValue() {
        return this;
    }

    public boolean isNull() {
        return false;
    }

    public boolean asBoolean() {
        throw new UnsupportedOperationException(this.toString());
    }

    public static PostgresConstant createFalse() {
        return PostgresConstant.createBooleanConstant(false);
    }

    public static PostgresConstant createTrue() {
        return PostgresConstant.createBooleanConstant(true);
    }

    public long asInt() {
        throw new UnsupportedOperationException(this.toString());
    }

    public boolean isBoolean() {
        return false;
    }

    public abstract PostgresConstant isEquals(PostgresConstant var1);

    public boolean isInt() {
        return false;
    }

    protected abstract PostgresConstant isLessThan(PostgresConstant var1);

    public String toString() {
        return this.getTextRepresentation();
    }

    public abstract PostgresConstant cast(PostgresSchema.PostgresDataType var1);

    public static PostgresConstant createTextConstant(String string) {
        return new StringConstant(string);
    }

    public static PostgresConstant createDecimalConstant(BigDecimal bigDecimal) {
        return new DecimalConstant(bigDecimal);
    }

    public static PostgresConstant createFloatConstant(float val) {
        return new FloatConstant(val);
    }

    public static PostgresConstant createDoubleConstant(double val) {
        return new DoubleConstant(val);
    }

    public static PostgresConstant createRange(long left, boolean leftIsInclusive, long right, boolean rightIsInclusive) {
        long realLeft;
        long realRight;
        if (left > right) {
            realRight = left;
            realLeft = right;
        } else {
            realLeft = left;
            realRight = right;
        }
        return new RangeConstant(realLeft, leftIsInclusive, realRight, rightIsInclusive);
    }

    public static PostgresExpression createBitConstant(long integer) {
        return new BitConstant(integer);
    }

    public static PostgresExpression createInetConstant(String val) {
        return new InetConstant(val);
    }

    public static class RangeConstant
    extends PostgresConstantBase {
        private final long left;
        private final boolean leftIsInclusive;
        private final long right;
        private final boolean rightIsInclusive;

        public RangeConstant(long left, boolean leftIsInclusive, long right, boolean rightIsInclusive) {
            this.left = left;
            this.leftIsInclusive = leftIsInclusive;
            this.right = right;
            this.rightIsInclusive = rightIsInclusive;
        }

        @Override
        public String getTextRepresentation() {
            StringBuilder sb = new StringBuilder();
            sb.append("'");
            if (this.leftIsInclusive) {
                sb.append("[");
            } else {
                sb.append("(");
            }
            sb.append(this.left);
            sb.append(",");
            sb.append(this.right);
            if (this.rightIsInclusive) {
                sb.append("]");
            } else {
                sb.append(")");
            }
            sb.append("'");
            sb.append("::int4range");
            return sb.toString();
        }

        @Override
        public PostgresSchema.PostgresDataType getExpressionType() {
            return PostgresSchema.PostgresDataType.RANGE;
        }
    }

    public static class BitConstant
    extends PostgresConstantBase {
        private final long val;

        public BitConstant(long val) {
            this.val = val;
        }

        @Override
        public String getTextRepresentation() {
            return String.format("B'%s'", Long.toBinaryString(this.val));
        }

        @Override
        public PostgresSchema.PostgresDataType getExpressionType() {
            return PostgresSchema.PostgresDataType.BIT;
        }
    }

    public static class DoubleConstant
    extends PostgresConstantBase {
        private final double val;

        public DoubleConstant(double val) {
            this.val = val;
        }

        @Override
        public String getTextRepresentation() {
            if (Double.isFinite(this.val)) {
                return String.valueOf(this.val);
            }
            return "'" + this.val + "'";
        }

        @Override
        public PostgresSchema.PostgresDataType getExpressionType() {
            return PostgresSchema.PostgresDataType.FLOAT;
        }
    }

    public static class FloatConstant
    extends PostgresConstantBase {
        private final float val;

        public FloatConstant(float val) {
            this.val = val;
        }

        @Override
        public String getTextRepresentation() {
            if (Double.isFinite(this.val)) {
                return String.valueOf(this.val);
            }
            return "'" + this.val + "'";
        }

        @Override
        public PostgresSchema.PostgresDataType getExpressionType() {
            return PostgresSchema.PostgresDataType.FLOAT;
        }
    }

    public static class InetConstant
    extends PostgresConstantBase {
        private final String val;

        public InetConstant(String val) {
            this.val = "'" + val + "'";
        }

        @Override
        public String getTextRepresentation() {
            return String.valueOf(this.val);
        }

        @Override
        public PostgresSchema.PostgresDataType getExpressionType() {
            return PostgresSchema.PostgresDataType.INET;
        }
    }

    public static class DecimalConstant
    extends PostgresConstantBase {
        private final BigDecimal val;

        public DecimalConstant(BigDecimal val) {
            this.val = val;
        }

        @Override
        public String getTextRepresentation() {
            return String.valueOf(this.val);
        }

        @Override
        public PostgresSchema.PostgresDataType getExpressionType() {
            return PostgresSchema.PostgresDataType.DECIMAL;
        }
    }

    public static abstract class PostgresConstantBase
    extends PostgresConstant {
        @Override
        public String getUnquotedTextRepresentation() {
            return null;
        }

        @Override
        public PostgresConstant isEquals(PostgresConstant rightVal) {
            return null;
        }

        @Override
        protected PostgresConstant isLessThan(PostgresConstant rightVal) {
            return null;
        }

        @Override
        public PostgresConstant cast(PostgresSchema.PostgresDataType type) {
            return null;
        }
    }

    public static class IntConstant
    extends PostgresConstant {
        private final long val;

        public IntConstant(long val) {
            this.val = val;
        }

        @Override
        public String getTextRepresentation() {
            return String.valueOf(this.val);
        }

        @Override
        public PostgresSchema.PostgresDataType getExpressionType() {
            return PostgresSchema.PostgresDataType.INT;
        }

        @Override
        public long asInt() {
            return this.val;
        }

        @Override
        public boolean isInt() {
            return true;
        }

        @Override
        public PostgresConstant isEquals(PostgresConstant rightVal) {
            if (rightVal.isNull()) {
                return PostgresConstant.createNullConstant();
            }
            if (rightVal.isBoolean()) {
                return this.cast(PostgresSchema.PostgresDataType.BOOLEAN).isEquals(rightVal);
            }
            if (rightVal.isInt()) {
                return PostgresConstant.createBooleanConstant(this.val == rightVal.asInt());
            }
            if (rightVal.isString()) {
                return PostgresConstant.createBooleanConstant(this.val == rightVal.cast(PostgresSchema.PostgresDataType.INT).asInt());
            }
            throw new AssertionError(rightVal);
        }

        @Override
        protected PostgresConstant isLessThan(PostgresConstant rightVal) {
            if (rightVal.isNull()) {
                return PostgresConstant.createNullConstant();
            }
            if (rightVal.isInt()) {
                return PostgresConstant.createBooleanConstant(this.val < rightVal.asInt());
            }
            if (rightVal.isBoolean()) {
                throw new AssertionError(rightVal);
            }
            if (rightVal.isString()) {
                return PostgresConstant.createBooleanConstant(this.val < rightVal.cast(PostgresSchema.PostgresDataType.INT).asInt());
            }
            throw new IgnoreMeException();
        }

        @Override
        public PostgresConstant cast(PostgresSchema.PostgresDataType type) {
            switch (type) {
                case BOOLEAN: {
                    return PostgresConstant.createBooleanConstant(this.val != 0L);
                }
                case INT: {
                    return this;
                }
                case TEXT: {
                    return PostgresConstant.createTextConstant(String.valueOf(this.val));
                }
            }
            return null;
        }

        @Override
        public String getUnquotedTextRepresentation() {
            return this.getTextRepresentation();
        }
    }

    public static class StringConstant
    extends PostgresConstant {
        private final String value;

        public StringConstant(String value) {
            this.value = value;
        }

        @Override
        public String getTextRepresentation() {
            return String.format("'%s'", this.value.replace("'", "''"));
        }

        @Override
        public PostgresConstant isEquals(PostgresConstant rightVal) {
            if (rightVal.isNull()) {
                return PostgresConstant.createNullConstant();
            }
            if (rightVal.isInt()) {
                return this.cast(PostgresSchema.PostgresDataType.INT).isEquals(rightVal.cast(PostgresSchema.PostgresDataType.INT));
            }
            if (rightVal.isBoolean()) {
                return this.cast(PostgresSchema.PostgresDataType.BOOLEAN).isEquals(rightVal.cast(PostgresSchema.PostgresDataType.BOOLEAN));
            }
            if (rightVal.isString()) {
                return PostgresConstant.createBooleanConstant(this.value.contentEquals(rightVal.asString()));
            }
            throw new AssertionError(rightVal);
        }

        @Override
        protected PostgresConstant isLessThan(PostgresConstant rightVal) {
            if (rightVal.isNull()) {
                return PostgresConstant.createNullConstant();
            }
            if (rightVal.isInt()) {
                return this.cast(PostgresSchema.PostgresDataType.INT).isLessThan(rightVal.cast(PostgresSchema.PostgresDataType.INT));
            }
            if (rightVal.isBoolean()) {
                return this.cast(PostgresSchema.PostgresDataType.BOOLEAN).isLessThan(rightVal.cast(PostgresSchema.PostgresDataType.BOOLEAN));
            }
            if (rightVal.isString()) {
                return PostgresConstant.createBooleanConstant(this.value.compareTo(rightVal.asString()) < 0);
            }
            throw new AssertionError(rightVal);
        }

        @Override
        public PostgresConstant cast(PostgresSchema.PostgresDataType type) {
            if (type == PostgresSchema.PostgresDataType.TEXT) {
                return this;
            }
            String s = this.value.trim();
            switch (type) {
                case BOOLEAN: {
                    try {
                        return PostgresConstant.createBooleanConstant(Long.parseLong(s) != 0L);
                    }
                    catch (NumberFormatException numberFormatException) {
                        switch (s.toUpperCase()) {
                            case "T": 
                            case "TR": 
                            case "TRU": 
                            case "TRUE": 
                            case "1": 
                            case "YES": 
                            case "YE": 
                            case "Y": 
                            case "ON": {
                                return PostgresConstant.createTrue();
                            }
                        }
                        return PostgresConstant.createFalse();
                    }
                }
                case INT: {
                    try {
                        return PostgresConstant.createIntConstant(Long.parseLong(s));
                    }
                    catch (NumberFormatException e) {
                        return PostgresConstant.createIntConstant(-1L);
                    }
                }
                case TEXT: {
                    return this;
                }
            }
            return null;
        }

        @Override
        public PostgresSchema.PostgresDataType getExpressionType() {
            return PostgresSchema.PostgresDataType.TEXT;
        }

        @Override
        public boolean isString() {
            return true;
        }

        @Override
        public String asString() {
            return this.value;
        }

        @Override
        public String getUnquotedTextRepresentation() {
            return this.value;
        }
    }

    public static class PostgresNullConstant
    extends PostgresConstant {
        @Override
        public String getTextRepresentation() {
            return "NULL";
        }

        @Override
        public PostgresSchema.PostgresDataType getExpressionType() {
            return null;
        }

        @Override
        public boolean isNull() {
            return true;
        }

        @Override
        public PostgresConstant isEquals(PostgresConstant rightVal) {
            return PostgresConstant.createNullConstant();
        }

        @Override
        protected PostgresConstant isLessThan(PostgresConstant rightVal) {
            return PostgresConstant.createNullConstant();
        }

        @Override
        public PostgresConstant cast(PostgresSchema.PostgresDataType type) {
            return PostgresConstant.createNullConstant();
        }

        @Override
        public String getUnquotedTextRepresentation() {
            return this.getTextRepresentation();
        }
    }

    public static class BooleanConstant
    extends PostgresConstant {
        private final boolean value;

        public BooleanConstant(boolean value) {
            this.value = value;
        }

        @Override
        public String getTextRepresentation() {
            return this.value ? "TRUE" : "FALSE";
        }

        @Override
        public PostgresSchema.PostgresDataType getExpressionType() {
            return PostgresSchema.PostgresDataType.BOOLEAN;
        }

        @Override
        public boolean asBoolean() {
            return this.value;
        }

        @Override
        public boolean isBoolean() {
            return true;
        }

        @Override
        public PostgresConstant isEquals(PostgresConstant rightVal) {
            if (rightVal.isNull()) {
                return PostgresConstant.createNullConstant();
            }
            if (rightVal.isBoolean()) {
                return PostgresConstant.createBooleanConstant(this.value == rightVal.asBoolean());
            }
            if (rightVal.isString()) {
                return PostgresConstant.createBooleanConstant(this.value == rightVal.cast(PostgresSchema.PostgresDataType.BOOLEAN).asBoolean());
            }
            throw new AssertionError(rightVal);
        }

        @Override
        protected PostgresConstant isLessThan(PostgresConstant rightVal) {
            if (rightVal.isNull()) {
                return PostgresConstant.createNullConstant();
            }
            if (rightVal.isString()) {
                return this.isLessThan(rightVal.cast(PostgresSchema.PostgresDataType.BOOLEAN));
            }
            assert (rightVal.isBoolean());
            return PostgresConstant.createBooleanConstant((this.value ? 1 : 0) < (rightVal.asBoolean() ? 1 : 0));
        }

        @Override
        public PostgresConstant cast(PostgresSchema.PostgresDataType type) {
            switch (type) {
                case BOOLEAN: {
                    return this;
                }
                case INT: {
                    return PostgresConstant.createIntConstant(this.value ? 1L : 0L);
                }
                case TEXT: {
                    return PostgresConstant.createTextConstant(this.value ? "true" : "false");
                }
            }
            return null;
        }

        @Override
        public String getUnquotedTextRepresentation() {
            return this.getTextRepresentation();
        }
    }
}

