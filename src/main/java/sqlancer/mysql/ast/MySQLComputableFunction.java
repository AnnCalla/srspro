/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.ast;

import java.util.function.BinaryOperator;
import java.util.stream.Stream;
import sqlancer.Randomly;
import sqlancer.mysql.MySQLSchema;
import sqlancer.mysql.ast.MySQLCastOperation;
import sqlancer.mysql.ast.MySQLColumnReference;
import sqlancer.mysql.ast.MySQLConstant;
import sqlancer.mysql.ast.MySQLExpression;

public class MySQLComputableFunction
implements MySQLExpression {
    private final MySQLFunction func;
    private final MySQLExpression[] args;

    public MySQLComputableFunction(MySQLFunction func, MySQLExpression ... args) {
        this.func = func;
        this.args = (MySQLExpression[])args.clone();
    }

    public MySQLFunction getFunction() {
        return this.func;
    }

    public MySQLExpression[] getArguments() {
        return (MySQLExpression[])this.args.clone();
    }

    @Override
    public MySQLConstant getExpectedValue() {
        MySQLConstant[] constants = new MySQLConstant[this.args.length];
        for (int i = 0; i < constants.length; ++i) {
            constants[i] = this.args[i].getExpectedValue();
            if (constants[i].getExpectedValue() != null) continue;
            return null;
        }
        return this.func.apply(constants, this.args);
    }

    public static MySQLConstant castToMostGeneralType(MySQLConstant cons, MySQLExpression ... typeExpressions) {
        if (cons.isNull()) {
            return cons;
        }
        MySQLSchema.MySQLDataType type = MySQLComputableFunction.getMostGeneralType(typeExpressions);
        switch (type) {
            case INT: {
                if (cons.isInt()) {
                    return cons;
                }
                return MySQLConstant.createIntConstant(cons.castAs(MySQLCastOperation.CastType.SIGNED).getInt());
            }
            case VARCHAR: {
                return MySQLConstant.createStringConstant(cons.castAsString());
            }
        }
        throw new AssertionError((Object)type);
    }

    public static MySQLSchema.MySQLDataType getMostGeneralType(MySQLExpression ... expressions) {
        MySQLSchema.MySQLDataType type = null;
        for (MySQLExpression expr : expressions) {
            MySQLSchema.MySQLDataType exprType = expr instanceof MySQLColumnReference ? (MySQLSchema.MySQLDataType)((Object)((MySQLColumnReference)expr).getColumn().getType()) : expr.getExpectedValue().getType();
            if (type == null) {
                type = exprType;
                continue;
            }
            if (exprType != MySQLSchema.MySQLDataType.VARCHAR) continue;
            type = MySQLSchema.MySQLDataType.VARCHAR;
        }
        return type;
    }

    public static enum MySQLFunction {
        BIT_COUNT(1, "BIT_COUNT"){

            @Override
            public MySQLConstant apply(MySQLConstant[] evaluatedArgs, MySQLExpression ... args) {
                MySQLConstant arg = evaluatedArgs[0];
                if (arg.isNull()) {
                    return MySQLConstant.createNullConstant();
                }
                long val = arg.castAs(MySQLCastOperation.CastType.SIGNED).getInt();
                return MySQLConstant.createIntConstant(Long.bitCount(val));
            }
        }
        ,
        COALESCE(2, "COALESCE"){

            @Override
            public MySQLConstant apply(MySQLConstant[] args, MySQLExpression ... origArgs) {
                MySQLConstant result = MySQLConstant.createNullConstant();
                for (MySQLConstant arg : args) {
                    if (arg.isNull()) continue;
                    result = MySQLConstant.createStringConstant(arg.castAsString());
                    break;
                }
                return MySQLComputableFunction.castToMostGeneralType(result, origArgs);
            }

            @Override
            public boolean isVariadic() {
                return true;
            }
        }
        ,
        IF(3, "IF"){

            @Override
            public MySQLConstant apply(MySQLConstant[] args, MySQLExpression ... origArgs) {
                MySQLConstant cond = args[0];
                MySQLConstant left = args[1];
                MySQLConstant right = args[2];
                MySQLConstant result = cond.isNull() || !cond.asBooleanNotNull() ? right : left;
                return MySQLComputableFunction.castToMostGeneralType(result, origArgs[1], origArgs[2]);
            }
        }
        ,
        IFNULL(2, "IFNULL"){

            @Override
            public MySQLConstant apply(MySQLConstant[] args, MySQLExpression ... origArgs) {
                MySQLConstant result = args[0].isNull() ? args[1] : args[0];
                return MySQLComputableFunction.castToMostGeneralType(result, origArgs);
            }
        }
        ,
        LEAST(2, "LEAST", true){

            @Override
            public MySQLConstant apply(MySQLConstant[] evaluatedArgs, MySQLExpression ... args) {
                return MySQLFunction.aggregate(evaluatedArgs, (min, cur) -> cur.isLessThan((MySQLConstant)min).asBooleanNotNull() ? cur : min);
            }
        }
        ,
        GREATEST(2, "GREATEST", true){

            @Override
            public MySQLConstant apply(MySQLConstant[] evaluatedArgs, MySQLExpression ... args) {
                return MySQLFunction.aggregate(evaluatedArgs, (max, cur) -> cur.isLessThan((MySQLConstant)max).asBooleanNotNull() ? max : cur);
            }
        };

        private String functionName;
        final int nrArgs;
        private final boolean variadic;

        private static MySQLConstant aggregate(MySQLConstant[] evaluatedArgs, BinaryOperator<MySQLConstant> op) {
            boolean containsNull = Stream.of(evaluatedArgs).anyMatch(arg -> arg.isNull());
            if (containsNull) {
                return MySQLConstant.createNullConstant();
            }
            MySQLConstant least = evaluatedArgs[1];
            for (MySQLConstant arg2 : evaluatedArgs) {
                MySQLConstant left = MySQLComputableFunction.castToMostGeneralType(least, evaluatedArgs);
                MySQLConstant right = MySQLComputableFunction.castToMostGeneralType(arg2, evaluatedArgs);
                least = (MySQLConstant)op.apply(right, left);
            }
            return MySQLComputableFunction.castToMostGeneralType(least, evaluatedArgs);
        }

        private MySQLFunction(int nrArgs, String functionName) {
            this.nrArgs = nrArgs;
            this.functionName = functionName;
            this.variadic = false;
        }

        private MySQLFunction(int nrArgs, String functionName, boolean variadic) {
            this.nrArgs = nrArgs;
            this.functionName = functionName;
            this.variadic = variadic;
        }

        public int getNrArgs() {
            return this.nrArgs;
        }

        public abstract MySQLConstant apply(MySQLConstant[] var1, MySQLExpression ... var2);

        public static MySQLFunction getRandomFunction() {
            return Randomly.fromOptions(MySQLFunction.values());
        }

        public String toString() {
            return this.functionName;
        }

        public boolean isVariadic() {
            return this.variadic;
        }

        public String getName() {
            return this.functionName;
        }
    }
}

