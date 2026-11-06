/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mariadb.ast;

import sqlancer.mariadb.ast.MariaDBExpression;

public class MariaDBConstant
implements MariaDBExpression {
    private MariaDBConstant() {
    }

    public static MariaDBTextConstant createTextConstant(String text) {
        return new MariaDBTextConstant(text);
    }

    public static MariaDBIntConstant createIntConstant(long val) {
        return new MariaDBIntConstant(val);
    }

    public static MariaDBNullConstant createNullConstant() {
        return new MariaDBNullConstant();
    }

    public static MariaDBConstant createBooleanConstant(boolean val) {
        return new MariaDBBooleanConstant(val);
    }

    public static class MariaDBBooleanConstant
    extends MariaDBConstant {
        private final boolean value;

        public MariaDBBooleanConstant(boolean value) {
            this.value = value;
        }

        public boolean getValue() {
            return this.value;
        }

        public String toString() {
            return String.valueOf(this.value);
        }
    }

    public static class MariaDBTextConstant
    extends MariaDBConstant {
        private final String value;

        public MariaDBTextConstant(String value) {
            this.value = value;
        }

        public String getValue() {
            return this.value;
        }

        public String toString() {
            return "'" + this.value.replace("'", "''").replace("\\", "\\\\") + "'";
        }
    }

    public static class MariaDBDoubleConstant
    extends MariaDBConstant {
        private final double value;

        public MariaDBDoubleConstant(double value) {
            this.value = value;
        }

        public double getValue() {
            return this.value;
        }

        public String toString() {
            return String.valueOf(this.value);
        }
    }

    public static class MariaDBIntConstant
    extends MariaDBConstant {
        private final long value;

        public MariaDBIntConstant(long value) {
            this.value = value;
        }

        public String toString() {
            return String.valueOf(this.value);
        }

        public long getValue() {
            return this.value;
        }
    }

    public static class MariaDBNullConstant
    extends MariaDBConstant {
        public String toString() {
            return "NULL";
        }
    }
}

