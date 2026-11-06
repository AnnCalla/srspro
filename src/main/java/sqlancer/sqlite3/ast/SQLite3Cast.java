/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.ast;

import java.math.BigDecimal;
import java.nio.charset.Charset;
import java.sql.Connection;
import java.util.Optional;
import java.util.regex.Pattern;
import sqlancer.IgnoreMeException;
import sqlancer.sqlite3.ast.SQLite3Constant;
import sqlancer.sqlite3.schema.SQLite3DataType;

public final class SQLite3Cast {
    private static final double MAX_INT_FOR_WHICH_CONVERSION_TO_INT_IS_TRIED = Math.pow(2.0, 50.0) - 1.0;
    private static final double MIN_INT_FOR_WHICH_CONVERSION_TO_INT_IS_TRIED = -Math.pow(2.0, 50.0);
    public static final Charset DEFAULT_ENCODING = Charset.forName("UTF-8");
    private static final byte FILE_SEPARATOR = 28;
    private static final byte GROUP_SEPARATOR = 29;
    private static final byte RECORD_SEPARATOR = 30;
    private static final byte UNIT_SEPARATOR = 31;
    private static final byte SYNCHRONOUS_IDLE = 22;
    static Connection castDatabase;

    private SQLite3Cast() {
    }

    public static Optional<Boolean> isTrue(SQLite3Constant value) {
        if (value.getDataType() == SQLite3DataType.NULL) {
            return Optional.empty();
        }
        SQLite3Constant numericValue = value.getDataType() == SQLite3DataType.TEXT || value.getDataType() == SQLite3DataType.BINARY ? SQLite3Cast.castToNumeric(value) : value;
        assert (numericValue.getDataType() != SQLite3DataType.TEXT) : String.valueOf(numericValue) + "should have been converted";
        switch (numericValue.getDataType()) {
            case INT: {
                return Optional.of(numericValue.asInt() != 0L);
            }
            case REAL: {
                double doubleVal = numericValue.asDouble();
                return Optional.of(doubleVal != 0.0 && !Double.isNaN(doubleVal));
            }
        }
        throw new AssertionError(numericValue);
    }

    public static void checkDoubleIsInsideDangerousRange(double doubleVal) {
        if (Math.abs(doubleVal) > 1.0E15) {
            throw new IgnoreMeException();
        }
    }

    public static SQLite3Constant castToInt(SQLite3Constant originalCons) {
        SQLite3Constant cons = originalCons;
        if (cons.getDataType() == SQLite3DataType.BINARY) {
            String text = new String(cons.asBinary(), DEFAULT_ENCODING);
            cons = SQLite3Constant.createTextConstant(text);
        }
        switch (cons.getDataType()) {
            case NULL: {
                return SQLite3Constant.createNullConstant();
            }
            case INT: {
                return cons;
            }
            case REAL: {
                SQLite3Cast.checkDoubleIsInsideDangerousRange(cons.asDouble());
                return SQLite3Constant.createIntConstant((long)cons.asDouble());
            }
            case TEXT: {
                String asString = cons.asString();
                while (SQLite3Cast.startsWithWhitespace(asString)) {
                    asString = asString.substring(1);
                }
                if (!asString.isEmpty() && SQLite3Cast.unprintAbleCharThatLetsBecomeNumberZero(asString)) {
                    return SQLite3Constant.createIntConstant(0L);
                }
                for (int i = asString.length(); i >= 0; --i) {
                    try {
                        long result;
                        String substring = asString.substring(0, i);
                        Pattern p = Pattern.compile("[+-]?\\d\\d*");
                        if (!p.matcher(substring).matches()) continue;
                        BigDecimal bg = new BigDecimal(substring);
                        try {
                            result = bg.longValueExact();
                        }
                        catch (ArithmeticException e) {
                            result = substring.startsWith("-") ? Long.MIN_VALUE : Long.MAX_VALUE;
                        }
                        return SQLite3Constant.createIntConstant(result);
                    }
                    catch (Exception exception) {
                        // empty catch block
                    }
                }
                return SQLite3Constant.createIntConstant(0L);
            }
        }
        throw new AssertionError();
    }

    public static SQLite3Constant castToReal(SQLite3Constant cons) {
        SQLite3Constant numericValue = SQLite3Cast.castToNumeric(cons);
        if (numericValue.getDataType() == SQLite3DataType.INT) {
            double val = numericValue.asInt();
            SQLite3Cast.checkDoubleIsInsideDangerousRange(val);
            return SQLite3Constant.createRealConstant(val);
        }
        return numericValue;
    }

    public static SQLite3Constant castToNumericNoNumAsRealZero(SQLite3Constant value) {
        return SQLite3Cast.convertInternal(value, false, true, true);
    }

    public static SQLite3Constant castToNumericFromNumOperand(SQLite3Constant value) {
        return SQLite3Cast.convertInternal(value, false, false, false);
    }

    public static SQLite3Constant castToNumeric(SQLite3Constant value) {
        return SQLite3Cast.convertInternal(value, true, false, false);
    }

    private static SQLite3Constant convertInternal(SQLite3Constant originalValue, boolean convertRealToInt, boolean noNumIsRealZero, boolean convertIntToReal) throws AssertionError {
        SQLite3Constant value = originalValue;
        if (value.getDataType() == SQLite3DataType.BINARY) {
            String text = new String(value.asBinary(), DEFAULT_ENCODING);
            value = SQLite3Constant.createTextConstant(text);
        }
        switch (value.getDataType()) {
            case NULL: {
                return SQLite3Constant.createNullConstant();
            }
            case INT: 
            case REAL: {
                return value;
            }
            case TEXT: {
                String asString = value.asString();
                while (SQLite3Cast.startsWithWhitespace(asString)) {
                    asString = asString.substring(1);
                }
                if (!asString.isEmpty() && SQLite3Cast.unprintAbleCharThatLetsBecomeNumberZero(asString)) {
                    return SQLite3Constant.createIntConstant(0L);
                }
                if (asString.toLowerCase().startsWith("-infinity") || asString.toLowerCase().startsWith("infinity") || asString.startsWith("NaN")) {
                    return SQLite3Constant.createIntConstant(0L);
                }
                for (int i = asString.length(); i >= 0; --i) {
                    try {
                        boolean isInteger;
                        String substring = asString.substring(0, i);
                        double d = Double.parseDouble(substring);
                        BigDecimal first = new BigDecimal(substring);
                        long longValue = first.longValue();
                        BigDecimal second = BigDecimal.valueOf(longValue);
                        boolean isWithinConvertibleRange = (double)longValue >= MIN_INT_FOR_WHICH_CONVERSION_TO_INT_IS_TRIED && (double)longValue <= MAX_INT_FOR_WHICH_CONVERSION_TO_INT_IS_TRIED && convertRealToInt;
                        boolean isFloatingPointNumber = substring.contains(".") || substring.toUpperCase().contains("E");
                        boolean doubleShouldBeConvertedToInt = isFloatingPointNumber && first.compareTo(second) == 0 && isWithinConvertibleRange;
                        boolean bl = isInteger = !isFloatingPointNumber && first.compareTo(second) == 0;
                        if (doubleShouldBeConvertedToInt || isInteger && !convertIntToReal) {
                            return SQLite3Constant.createIntConstant(first.longValue());
                        }
                        return SQLite3Constant.createRealConstant(d);
                    }
                    catch (Exception exception) {
                        continue;
                    }
                }
                if (noNumIsRealZero) {
                    return SQLite3Constant.createRealConstant(0.0);
                }
                return SQLite3Constant.createIntConstant(0L);
            }
        }
        throw new AssertionError(value);
    }

    private static boolean startsWithWhitespace(String asString) {
        if (asString.isEmpty()) {
            return false;
        }
        char c = asString.charAt(0);
        switch (c) {
            case '\t': 
            case '\n': 
            case '\u000b': 
            case '\f': 
            case '\r': 
            case ' ': {
                return true;
            }
        }
        return false;
    }

    private static boolean unprintAbleCharThatLetsBecomeNumberZero(String s) {
        for (int i = 0; i < s.length(); ++i) {
            char charAt = s.charAt(i);
            if (!Character.isISOControl(charAt) && !Character.isWhitespace(charAt)) {
                return false;
            }
            switch (charAt) {
                case '\u0016': 
                case '\u001c': 
                case '\u001d': 
                case '\u001e': 
                case '\u001f': {
                    return true;
                }
            }
            if (Character.isWhitespace(charAt)) continue;
            return true;
        }
        return false;
    }

    public static SQLite3Constant castToText(SQLite3Constant cons) {
        if (cons.getDataType() == SQLite3DataType.TEXT) {
            return cons;
        }
        if (cons.getDataType() == SQLite3DataType.NULL) {
            return cons;
        }
        if (cons.getDataType() == SQLite3DataType.REAL) {
            if (cons.asDouble() == Double.POSITIVE_INFINITY) {
                return SQLite3Constant.createTextConstant("Inf");
            }
            if (cons.asDouble() == Double.NEGATIVE_INFINITY) {
                return SQLite3Constant.createTextConstant("-Inf");
            }
            return null;
        }
        if (cons.getDataType() == SQLite3DataType.INT) {
            return SQLite3Constant.createTextConstant(String.valueOf(cons.asInt()));
        }
        return null;
    }

    public static SQLite3Constant asBoolean(SQLite3Constant val) {
        Optional<Boolean> boolVal = SQLite3Cast.isTrue(val);
        if (boolVal.isPresent()) {
            return SQLite3Constant.createBoolean(boolVal.get());
        }
        return SQLite3Constant.createNullConstant();
    }

    public static SQLite3Constant castToBlob(SQLite3Constant cons) {
        if (cons.isNull()) {
            return cons;
        }
        SQLite3Constant stringVal = SQLite3Cast.castToText(cons);
        if (stringVal == null) {
            return null;
        }
        return SQLite3Constant.createBinaryConstant(stringVal.asString().getBytes(DEFAULT_ENCODING));
    }
}

