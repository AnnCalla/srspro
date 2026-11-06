/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.ast;

import java.math.BigInteger;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.mysql.MySQLSchema;
import sqlancer.mysql.ast.MySQLCastOperation;
import sqlancer.mysql.ast.MySQLExpression;

public abstract class MySQLConstant
implements MySQLExpression {
    public boolean isInt() {
        return false;
    }

    public boolean isNull() {
        return false;
    }

    public long getInt() {
        throw new UnsupportedOperationException();
    }

    public boolean isSigned() {
        return false;
    }

    public String getString() {
        throw new UnsupportedOperationException();
    }

    public boolean isString() {
        return false;
    }

    public static MySQLConstant createNullConstant() {
        return new MySQLNullConstant();
    }

    public static MySQLConstant createIntConstant(long value) {
        return new MySQLIntConstant(value, true);
    }

    public static MySQLConstant createIntConstant(long value, boolean signed) {
        return new MySQLIntConstant(value, signed);
    }

    public static MySQLConstant createUnsignedIntConstant(long value) {
        return new MySQLIntConstant(value, false);
    }

    public static MySQLConstant createIntConstantNotAsBoolean(long value) {
        return new MySQLIntConstant(value, String.valueOf(value));
    }

    @Override
    public MySQLConstant getExpectedValue() {
        return this;
    }

    public abstract boolean asBooleanNotNull();

    public abstract String getTextRepresentation();

    public static MySQLConstant createFalse() {
        return MySQLConstant.createIntConstant(0L);
    }

    public static MySQLConstant createBoolean(boolean isTrue) {
        return MySQLConstant.createIntConstant(isTrue ? 1L : 0L);
    }

    public static MySQLConstant createTrue() {
        return MySQLConstant.createIntConstant(1L);
    }

    public String toString() {
        return this.getTextRepresentation();
    }

    public abstract MySQLConstant isEquals(MySQLConstant var1);

    public abstract MySQLConstant castAs(MySQLCastOperation.CastType var1);

    public abstract String castAsString();

    public static MySQLConstant createStringConstant(String string) {
        return new MySQLTextConstant(string);
    }

    public abstract MySQLSchema.MySQLDataType getType();

    protected abstract MySQLConstant isLessThan(MySQLConstant var1);

    public static class MySQLNullConstant
    extends MySQLConstant {
        @Override
        public boolean isNull() {
            return true;
        }

        @Override
        public boolean asBooleanNotNull() {
            throw new UnsupportedOperationException(this.toString());
        }

        @Override
        public String getTextRepresentation() {
            return "NULL";
        }

        @Override
        public MySQLConstant isEquals(MySQLConstant rightVal) {
            return MySQLConstant.createNullConstant();
        }

        @Override
        public MySQLConstant castAs(MySQLCastOperation.CastType type) {
            return this;
        }

        @Override
        public String castAsString() {
            return "NULL";
        }

        @Override
        public MySQLSchema.MySQLDataType getType() {
            return null;
        }

        @Override
        protected MySQLConstant isLessThan(MySQLConstant rightVal) {
            return this;
        }
    }

    public static class MySQLIntConstant
    extends MySQLConstant {
        private final long value;
        private final String stringRepresentation;
        private final boolean isSigned;

        public MySQLIntConstant(long value, boolean isSigned) {
            this.value = value;
            this.isSigned = isSigned;
            this.stringRepresentation = isSigned ? String.valueOf(value) : Long.toUnsignedString(value);
        }

        public MySQLIntConstant(long value, String stringRepresentation) {
            this.value = value;
            this.stringRepresentation = stringRepresentation;
            this.isSigned = true;
        }

        @Override
        public boolean isInt() {
            return true;
        }

        @Override
        public long getInt() {
            return this.value;
        }

        @Override
        public boolean asBooleanNotNull() {
            return this.value != 0L;
        }

        @Override
        public String getTextRepresentation() {
            return this.stringRepresentation;
        }

        @Override
        public MySQLConstant isEquals(MySQLConstant rightVal) {
            if (rightVal.isInt()) {
                return MySQLConstant.createBoolean(new BigInteger(this.getStringRepr()).compareTo(new BigInteger(((MySQLIntConstant)rightVal).getStringRepr())) == 0);
            }
            if (rightVal.isNull()) {
                return MySQLConstant.createNullConstant();
            }
            if (rightVal.isString()) {
                if (rightVal.asBooleanNotNull()) {
                    throw new IgnoreMeException();
                }
                return this.isEquals(rightVal.castAs(MySQLCastOperation.CastType.SIGNED));
            }
            throw new AssertionError(rightVal);
        }

        @Override
        public MySQLConstant castAs(MySQLCastOperation.CastType type) {
            if (type == MySQLCastOperation.CastType.SIGNED) {
                return new MySQLIntConstant(this.value, true);
            }
            if (type == MySQLCastOperation.CastType.UNSIGNED) {
                return new MySQLIntConstant(this.value, false);
            }
            throw new AssertionError();
        }

        @Override
        public String castAsString() {
            if (this.isSigned) {
                return String.valueOf(this.value);
            }
            return Long.toUnsignedString(this.value);
        }

        @Override
        public MySQLSchema.MySQLDataType getType() {
            return MySQLSchema.MySQLDataType.INT;
        }

        @Override
        public boolean isSigned() {
            return this.isSigned;
        }

        private String getStringRepr() {
            if (this.isSigned) {
                return String.valueOf(this.value);
            }
            return Long.toUnsignedString(this.value);
        }

        @Override
        protected MySQLConstant isLessThan(MySQLConstant rightVal) {
            if (rightVal.isInt()) {
                long intVal = rightVal.getInt();
                if (this.isSigned && rightVal.isSigned()) {
                    return MySQLConstant.createBoolean(this.value < intVal);
                }
                return MySQLConstant.createBoolean(new BigInteger(this.getStringRepr()).compareTo(new BigInteger(((MySQLIntConstant)rightVal).getStringRepr())) < 0);
            }
            if (rightVal.isNull()) {
                return MySQLConstant.createNullConstant();
            }
            if (rightVal.isString()) {
                if (rightVal.asBooleanNotNull()) {
                    throw new IgnoreMeException();
                }
                return this.isLessThan(rightVal.castAs(this.isSigned ? MySQLCastOperation.CastType.SIGNED : MySQLCastOperation.CastType.UNSIGNED));
            }
            throw new AssertionError(rightVal);
        }
    }

    public static class MySQLTextConstant
    extends MySQLConstant {
        private final String value;
        private final boolean singleQuotes;

        public MySQLTextConstant(String value) {
            this.value = value;
            this.singleQuotes = Randomly.getBoolean();
        }

        private void checkIfSmallFloatingPointText() {
            boolean isSmallFloatingPointText;
            boolean bl = isSmallFloatingPointText = this.isString() && this.asBooleanNotNull() && this.castAs(MySQLCastOperation.CastType.SIGNED).getInt() == 0L;
            if (isSmallFloatingPointText) {
                throw new IgnoreMeException();
            }
        }

        @Override
        public boolean asBooleanNotNull() {
            for (int i = this.value.length(); i >= 0; --i) {
                try {
                    String substring = this.value.substring(0, i);
                    Double val = Double.valueOf(substring);
                    return val != 0.0 && !Double.isNaN(val);
                }
                catch (NumberFormatException numberFormatException) {
                    continue;
                }
            }
            return false;
        }

        @Override
        public String getTextRepresentation() {
            StringBuilder sb = new StringBuilder();
            String quotes = this.singleQuotes ? "'" : "\"";
            sb.append(quotes);
            String text = this.value.replace(quotes, quotes + quotes).replace("\\", "\\\\");
            sb.append(text);
            sb.append(quotes);
            return sb.toString();
        }

        @Override
        public MySQLConstant isEquals(MySQLConstant rightVal) {
            if (rightVal.isNull()) {
                return MySQLConstant.createNullConstant();
            }
            if (rightVal.isInt()) {
                this.checkIfSmallFloatingPointText();
                if (this.asBooleanNotNull()) {
                    throw new IgnoreMeException();
                }
                return this.castAs(MySQLCastOperation.CastType.SIGNED).isEquals(rightVal);
            }
            if (rightVal.isString()) {
                return MySQLConstant.createBoolean(this.value.equalsIgnoreCase(rightVal.getString()));
            }
            throw new AssertionError(rightVal);
        }

        @Override
        public String getString() {
            return this.value;
        }

        @Override
        public boolean isString() {
            return true;
        }

        @Override
        public MySQLConstant castAs(MySQLCastOperation.CastType type) {
            if (type == MySQLCastOperation.CastType.SIGNED || type == MySQLCastOperation.CastType.UNSIGNED) {
                String value = this.value;
                while (value.startsWith(" ") || value.startsWith("\t") || value.startsWith("\n")) {
                    if (value.startsWith("\n")) {
                        throw new IgnoreMeException();
                    }
                    value = value.substring(1);
                }
                for (int i = value.length(); i >= 0; --i) {
                    try {
                        String substring = value.substring(0, i);
                        long val = Long.parseLong(substring);
                        return MySQLConstant.createIntConstant(val, type == MySQLCastOperation.CastType.SIGNED);
                    }
                    catch (NumberFormatException numberFormatException) {
                        continue;
                    }
                }
                return MySQLConstant.createIntConstant(0L, type == MySQLCastOperation.CastType.SIGNED);
            }
            throw new AssertionError();
        }

        @Override
        public String castAsString() {
            return this.value;
        }

        @Override
        public MySQLSchema.MySQLDataType getType() {
            return MySQLSchema.MySQLDataType.VARCHAR;
        }

        @Override
        protected MySQLConstant isLessThan(MySQLConstant rightVal) {
            if (rightVal.isNull()) {
                return MySQLConstant.createNullConstant();
            }
            if (rightVal.isInt()) {
                if (this.asBooleanNotNull()) {
                    throw new IgnoreMeException();
                }
                this.checkIfSmallFloatingPointText();
                return this.castAs(rightVal.isSigned() ? MySQLCastOperation.CastType.SIGNED : MySQLCastOperation.CastType.UNSIGNED).isLessThan(rightVal);
            }
            if (rightVal.isString()) {
                throw new IgnoreMeException();
            }
            throw new AssertionError(rightVal);
        }
    }

    public static class MySQLDoubleConstant
    extends MySQLNoPQSConstant {
        private final double val;

        public MySQLDoubleConstant(double val) {
            this.val = val;
            if (Double.isInfinite(val) || Double.isNaN(val)) {
                throw new IgnoreMeException();
            }
        }

        @Override
        public String getTextRepresentation() {
            return String.valueOf(this.val);
        }
    }

    public static abstract class MySQLNoPQSConstant
    extends MySQLConstant {
        @Override
        public boolean asBooleanNotNull() {
            throw this.throwException();
        }

        private RuntimeException throwException() {
            throw new UnsupportedOperationException("not applicable for PQS evaluation!");
        }

        @Override
        public MySQLConstant isEquals(MySQLConstant rightVal) {
            return null;
        }

        @Override
        public MySQLConstant castAs(MySQLCastOperation.CastType type) {
            throw this.throwException();
        }

        @Override
        public String castAsString() {
            throw this.throwException();
        }

        @Override
        public MySQLSchema.MySQLDataType getType() {
            throw this.throwException();
        }

        @Override
        protected MySQLConstant isLessThan(MySQLConstant rightVal) {
            throw this.throwException();
        }
    }
}

