/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.ast;

import sqlancer.tidb.ast.TiDBExpression;

public class TiDBConstant
implements TiDBExpression {
    private TiDBConstant() {
    }

    public static TiDBTextConstant createStringConstant(String text) {
        return new TiDBTextConstant(text);
    }

    public static TiDBDoubleConstant createFloatConstant(double val) {
        return new TiDBDoubleConstant(val);
    }

    public static TiDBIntConstant createIntConstant(long val) {
        return new TiDBIntConstant(val);
    }

    public static TiDBNullConstant createNullConstant() {
        return new TiDBNullConstant();
    }

    public static TiDBConstant createBooleanConstant(boolean val) {
        return new TiDBBooleanConstant(val);
    }

    public static class TiDBBooleanConstant
    extends TiDBConstant {
        private final boolean value;

        public TiDBBooleanConstant(boolean value) {
            this.value = value;
        }

        public boolean getValue() {
            return this.value;
        }

        public String toString() {
            return String.valueOf(this.value);
        }
    }

    public static class TiDBBitConstant
    extends TiDBConstant {
        private final String value;

        public TiDBBitConstant(long value) {
            this.value = Long.toBinaryString(value);
        }

        public String getValue() {
            return this.value;
        }

        public String toString() {
            return "B'" + this.value + "'";
        }
    }

    public static class TiDBTextConstant
    extends TiDBConstant {
        private final String value;

        public TiDBTextConstant(String value) {
            this.value = value;
        }

        public String getValue() {
            return this.value;
        }

        public String toString() {
            return "'" + this.value.replace("\\", "\\\\").replace("'", "\\'") + "'";
        }
    }

    public static class TiDBDoubleConstant
    extends TiDBConstant {
        private final double value;

        public TiDBDoubleConstant(double value) {
            this.value = value;
        }

        public double getValue() {
            return this.value;
        }

        public String toString() {
            if (this.value == Double.POSITIVE_INFINITY) {
                return "'+Inf'";
            }
            if (this.value == Double.NEGATIVE_INFINITY) {
                return "'-Inf'";
            }
            return String.valueOf(this.value);
        }
    }

    public static class TiDBIntConstant
    extends TiDBConstant {
        private final long value;

        public TiDBIntConstant(long value) {
            this.value = value;
        }

        public String toString() {
            return String.valueOf(this.value);
        }

        public long getValue() {
            return this.value;
        }
    }

    public static class TiDBNullConstant
    extends TiDBConstant {
        public String toString() {
            return "NULL";
        }
    }
}

