/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.ast;

import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.sqlite3.ast.SQLite3Cast;
import sqlancer.sqlite3.ast.SQLite3Constant;
import sqlancer.sqlite3.ast.SQLite3Expression;
import sqlancer.sqlite3.schema.SQLite3DataType;
import sqlancer.sqlite3.schema.SQLite3Schema;

public class SQLite3Function
extends SQLite3Expression {
    private final ComputableFunction func;
    private final SQLite3Expression[] args;

    public SQLite3Function(ComputableFunction func, SQLite3Expression ... args) {
        this.func = func;
        this.args = (SQLite3Expression[])args.clone();
    }

    @Override
    public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
        for (SQLite3Expression expr : this.args) {
            if (expr.getExplicitCollateSequence() == null) continue;
            return expr.getExplicitCollateSequence();
        }
        return null;
    }

    public SQLite3Expression[] getArgs() {
        return (SQLite3Expression[])this.args.clone();
    }

    public ComputableFunction getFunc() {
        return this.func;
    }

    @Override
    public SQLite3Constant getExpectedValue() {
        SQLite3Constant[] constants = new SQLite3Constant[this.args.length];
        for (int i = 0; i < constants.length; ++i) {
            constants[i] = this.args[i].getExpectedValue();
            if (constants[i] != null) continue;
            return null;
        }
        SQLite3Schema.SQLite3Column.SQLite3CollateSequence collate = this.getExplicitCollateSequence();
        if (collate == null) {
            for (SQLite3Expression arg : this.args) {
                if (arg.getImplicitCollateSequence() == null) continue;
                collate = arg.getImplicitCollateSequence();
                break;
            }
        }
        return this.func.apply(constants, collate);
    }

    @Override
    public SQLite3Expression.TypeAffinity getAffinity() {
        return this.func.getAffinity(this.args);
    }

    public static enum ComputableFunction {
        ABS(1, "ABS"){

            @Override
            public SQLite3Constant apply(SQLite3Constant ... args) {
                if (args[0].getDataType() == SQLite3DataType.BINARY) {
                    throw new IgnoreMeException();
                }
                SQLite3Constant castValue = args[0].getDataType() == SQLite3DataType.INT ? SQLite3Cast.castToInt(args[0]) : SQLite3Cast.castToNumericNoNumAsRealZero(args[0]);
                if (castValue.isNull()) {
                    return castValue;
                }
                if (castValue.getDataType() == SQLite3DataType.INT) {
                    long absVal = Math.abs(castValue.asInt());
                    return SQLite3Constant.createIntConstant(absVal);
                }
                assert (castValue.getDataType() == SQLite3DataType.REAL);
                double absVal = Math.abs(castValue.asDouble());
                return SQLite3Constant.createRealConstant(absVal);
            }
        }
        ,
        COALESCE(2, "COALESCE"){

            @Override
            public SQLite3Constant apply(SQLite3Constant ... args) {
                for (SQLite3Constant arg : args) {
                    if (arg.isNull()) continue;
                    return arg;
                }
                return SQLite3Constant.createNullConstant();
            }

            @Override
            public boolean isVariadic() {
                return true;
            }
        }
        ,
        HEX(1, "HEX"){

            @Override
            public SQLite3Constant apply(SQLite3Constant ... args) {
                return null;
            }
        }
        ,
        LOWER(1, "LOWER"){

            @Override
            public SQLite3Constant apply(SQLite3Constant ... args) {
                args[0] = SQLite3Cast.castToText(args[0]);
                if (args[0] == null) {
                    return null;
                }
                if (args[0].getDataType() == SQLite3DataType.TEXT) {
                    StringBuilder text = new StringBuilder(args[0].asString());
                    for (int i = 0; i < text.length(); ++i) {
                        char c = text.charAt(i);
                        if (c < 'A' || c > 'Z') continue;
                        text.setCharAt(i, Character.toLowerCase(c));
                    }
                    return SQLite3Constant.createTextConstant(text.toString());
                }
                return SQLite3Constant.createNullConstant();
            }
        }
        ,
        LIKELY(1, "LIKELY"){

            @Override
            public SQLite3Constant apply(SQLite3Constant ... args) {
                return args[0];
            }
        }
        ,
        LIKELIHOOD(2, "LIKELIHOOD"){

            @Override
            public SQLite3Constant apply(SQLite3Constant ... args) {
                return args[0];
            }
        }
        ,
        IFNULL(2, "IFNULL"){

            @Override
            public SQLite3Constant apply(SQLite3Constant ... args) {
                for (SQLite3Constant arg : args) {
                    if (((SQLite3Expression)arg).getExpectedValue().isNull()) continue;
                    return ((SQLite3Expression)arg).getExpectedValue();
                }
                return SQLite3Constant.createNullConstant();
            }
        }
        ,
        UPPER(1, "UPPER"){

            @Override
            public SQLite3Constant apply(SQLite3Constant ... args) {
                args[0] = SQLite3Cast.castToText(args[0]);
                if (args[0] == null) {
                    return null;
                }
                if (args[0].getDataType() == SQLite3DataType.TEXT) {
                    String string = SQLite3Constant.SQLite3TextConstant.toUpper(args[0].asString());
                    return SQLite3Constant.createTextConstant(string);
                }
                return SQLite3Constant.createNullConstant();
            }
        }
        ,
        NULLIF(2, "NULLIF"){

            @Override
            public SQLite3Constant apply(SQLite3Constant[] args, SQLite3Schema.SQLite3Column.SQLite3CollateSequence collateSequence) {
                SQLite3Constant equals = args[0].applyEquals(args[1], collateSequence == null ? SQLite3Schema.SQLite3Column.SQLite3CollateSequence.BINARY : collateSequence);
                if (SQLite3Cast.isTrue(equals).isPresent() && SQLite3Cast.isTrue(equals).get().booleanValue()) {
                    return SQLite3Constant.createNullConstant();
                }
                return args[0];
            }

            @Override
            public SQLite3Constant apply(SQLite3Constant ... args) {
                SQLite3Schema.SQLite3Column.SQLite3CollateSequence collateSequence = null;
                for (SQLite3Constant con : args) {
                    if (con.getExplicitCollateSequence() == null) continue;
                    collateSequence = con.getExplicitCollateSequence();
                    break;
                }
                if (collateSequence == null) {
                    for (SQLite3Constant con : args) {
                        if (con.getImplicitCollateSequence() == null) continue;
                        collateSequence = con.getImplicitCollateSequence();
                        break;
                    }
                }
                return this.apply(args, collateSequence);
            }
        }
        ,
        TRIM(1, "TRIM"){

            @Override
            public SQLite3Constant apply(SQLite3Constant ... args) {
                SQLite3Constant str = SQLite3Cast.castToText(args[0]);
                if (args[0].getDataType() == SQLite3DataType.TEXT) {
                    String text = str.asString();
                    return SQLite3Constant.createTextConstant(SQLite3Constant.SQLite3TextConstant.trim(text));
                }
                return str;
            }
        }
        ,
        TRIM_TWO_ARGS(2, "TRIM"){

            @Override
            public SQLite3Constant apply(SQLite3Constant ... args) {
                char c;
                boolean shouldRemoveChar;
                if (args[0].isNull() || args[1].isNull()) {
                    return SQLite3Constant.createNullConstant();
                }
                SQLite3Constant str = SQLite3Cast.castToText(args[0]);
                SQLite3Constant castToText = SQLite3Cast.castToText(args[1]);
                if (str == null || castToText == null) {
                    return null;
                }
                String remove = castToText.asString();
                StringBuilder text = new StringBuilder(str.asString());
                int i = 0;
                while (i < text.length()) {
                    shouldRemoveChar = false;
                    c = text.charAt(i);
                    for (char charToRemove : remove.toCharArray()) {
                        if (charToRemove != c) continue;
                        shouldRemoveChar = true;
                        break;
                    }
                    if (!shouldRemoveChar) break;
                    text.deleteCharAt(i);
                }
                for (i = text.length() - 1; i >= 0; --i) {
                    shouldRemoveChar = false;
                    c = text.charAt(i);
                    for (char charToRemove : remove.toCharArray()) {
                        if (charToRemove != c) continue;
                        shouldRemoveChar = true;
                        break;
                    }
                    if (!shouldRemoveChar) break;
                    text.deleteCharAt(i);
                }
                String string = text.toString();
                assert (string != null);
                return SQLite3Constant.createTextConstant(string);
            }
        }
        ,
        TYPEOF(1, "TYPEOF"){

            @Override
            public SQLite3Constant apply(SQLite3Constant ... args) {
                switch (args[0].getDataType()) {
                    case BINARY: {
                        return SQLite3Constant.createTextConstant("blob");
                    }
                    case INT: {
                        return SQLite3Constant.createTextConstant("integer");
                    }
                    case NULL: {
                        return SQLite3Constant.createTextConstant("null");
                    }
                    case REAL: {
                        return SQLite3Constant.createTextConstant("real");
                    }
                    case TEXT: {
                        return SQLite3Constant.createTextConstant("text");
                    }
                }
                throw new AssertionError(args[0]);
            }
        }
        ,
        UNLIKELY(1, "UNLIKELY"){

            @Override
            public SQLite3Constant apply(SQLite3Constant ... args) {
                return args[0];
            }
        };

        private String functionName;
        final int nrArgs;

        private ComputableFunction(int nrArgs, String functionName) {
            this.nrArgs = nrArgs;
            this.functionName = functionName;
        }

        public int getNrArgs() {
            return this.nrArgs;
        }

        public abstract SQLite3Constant apply(SQLite3Constant ... var1);

        public SQLite3Constant apply(SQLite3Constant[] evaluatedArgs, SQLite3Schema.SQLite3Column.SQLite3CollateSequence collate) {
            return this.apply(evaluatedArgs);
        }

        public static ComputableFunction getRandomFunction() {
            return Randomly.fromOptions(ComputableFunction.values());
        }

        public String toString() {
            return this.functionName;
        }

        public boolean isVariadic() {
            return false;
        }

        public SQLite3Expression.TypeAffinity getAffinity(SQLite3Expression ... args) {
            return SQLite3Expression.TypeAffinity.NONE;
        }
    }
}

