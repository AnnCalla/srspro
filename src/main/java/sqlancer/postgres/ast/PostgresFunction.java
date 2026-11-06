/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.ast;

import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.ast.PostgresConstant;
import sqlancer.postgres.ast.PostgresExpression;
import sqlancer.postgres.ast.PostgresFunctionWithUnknownResult;

public class PostgresFunction
implements PostgresExpression {
    private final String func;
    private final PostgresExpression[] args;
    private final PostgresSchema.PostgresDataType returnType;
    private PostgresFunctionWithResult functionWithKnownResult;

    public PostgresFunction(PostgresFunctionWithResult func, PostgresSchema.PostgresDataType returnType, PostgresExpression ... args) {
        this.functionWithKnownResult = func;
        this.func = func.getName();
        this.returnType = returnType;
        this.args = (PostgresExpression[])args.clone();
    }

    public PostgresFunction(PostgresFunctionWithUnknownResult f, PostgresSchema.PostgresDataType returnType, PostgresExpression ... args) {
        this.func = f.getName();
        this.returnType = returnType;
        this.args = (PostgresExpression[])args.clone();
    }

    public String getFunctionName() {
        return this.func;
    }

    public PostgresExpression[] getArguments() {
        return (PostgresExpression[])this.args.clone();
    }

    @Override
    public PostgresConstant getExpectedValue() {
        if (this.functionWithKnownResult == null) {
            return null;
        }
        PostgresConstant[] constants = new PostgresConstant[this.args.length];
        for (int i = 0; i < constants.length; ++i) {
            constants[i] = this.args[i].getExpectedValue();
            if (constants[i] != null) continue;
            return null;
        }
        return this.functionWithKnownResult.apply(constants, this.args);
    }

    @Override
    public PostgresSchema.PostgresDataType getExpressionType() {
        return this.returnType;
    }

    public static enum PostgresFunctionWithResult {
        ABS(1, "abs"){

            @Override
            public PostgresConstant apply(PostgresConstant[] evaluatedArgs, PostgresExpression ... args) {
                if (evaluatedArgs[0].isNull()) {
                    return PostgresConstant.createNullConstant();
                }
                return PostgresConstant.createIntConstant(Math.abs(evaluatedArgs[0].cast(PostgresSchema.PostgresDataType.INT).asInt()));
            }

            @Override
            public boolean supportsReturnType(PostgresSchema.PostgresDataType type) {
                return type == PostgresSchema.PostgresDataType.INT;
            }

            @Override
            public PostgresSchema.PostgresDataType[] getInputTypesForReturnType(PostgresSchema.PostgresDataType returnType, int nrArguments) {
                return new PostgresSchema.PostgresDataType[]{returnType};
            }
        }
        ,
        LOWER(1, "lower"){

            @Override
            public PostgresConstant apply(PostgresConstant[] evaluatedArgs, PostgresExpression ... args) {
                if (evaluatedArgs[0].isNull()) {
                    return PostgresConstant.createNullConstant();
                }
                String text = evaluatedArgs[0].asString();
                return PostgresConstant.createTextConstant(text.toLowerCase());
            }

            @Override
            public boolean supportsReturnType(PostgresSchema.PostgresDataType type) {
                return type == PostgresSchema.PostgresDataType.TEXT;
            }

            @Override
            public PostgresSchema.PostgresDataType[] getInputTypesForReturnType(PostgresSchema.PostgresDataType returnType, int nrArguments) {
                return new PostgresSchema.PostgresDataType[]{PostgresSchema.PostgresDataType.TEXT};
            }
        }
        ,
        LENGTH(1, "length"){

            @Override
            public PostgresConstant apply(PostgresConstant[] evaluatedArgs, PostgresExpression ... args) {
                if (evaluatedArgs[0].isNull()) {
                    return PostgresConstant.createNullConstant();
                }
                String text = evaluatedArgs[0].asString();
                return PostgresConstant.createIntConstant(text.length());
            }

            @Override
            public boolean supportsReturnType(PostgresSchema.PostgresDataType type) {
                return type == PostgresSchema.PostgresDataType.INT;
            }

            @Override
            public PostgresSchema.PostgresDataType[] getInputTypesForReturnType(PostgresSchema.PostgresDataType returnType, int nrArguments) {
                return new PostgresSchema.PostgresDataType[]{PostgresSchema.PostgresDataType.TEXT};
            }
        }
        ,
        UPPER(1, "upper"){

            @Override
            public PostgresConstant apply(PostgresConstant[] evaluatedArgs, PostgresExpression ... args) {
                if (evaluatedArgs[0].isNull()) {
                    return PostgresConstant.createNullConstant();
                }
                String text = evaluatedArgs[0].asString();
                return PostgresConstant.createTextConstant(text.toUpperCase());
            }

            @Override
            public boolean supportsReturnType(PostgresSchema.PostgresDataType type) {
                return type == PostgresSchema.PostgresDataType.TEXT;
            }

            @Override
            public PostgresSchema.PostgresDataType[] getInputTypesForReturnType(PostgresSchema.PostgresDataType returnType, int nrArguments) {
                return new PostgresSchema.PostgresDataType[]{PostgresSchema.PostgresDataType.TEXT};
            }
        }
        ,
        NUM_NONNULLS(1, "num_nonnulls"){

            @Override
            public PostgresConstant apply(PostgresConstant[] args, PostgresExpression ... origArgs) {
                int nr = 0;
                for (PostgresConstant c : args) {
                    if (c.isNull()) continue;
                    ++nr;
                }
                return PostgresConstant.createIntConstant(nr);
            }

            @Override
            public PostgresSchema.PostgresDataType[] getInputTypesForReturnType(PostgresSchema.PostgresDataType returnType, int nrArguments) {
                return this.getRandomTypes(nrArguments);
            }

            @Override
            public boolean supportsReturnType(PostgresSchema.PostgresDataType type) {
                return type == PostgresSchema.PostgresDataType.INT;
            }

            @Override
            public boolean isVariadic() {
                return true;
            }
        }
        ,
        NUM_NULLS(1, "num_nulls"){

            @Override
            public PostgresConstant apply(PostgresConstant[] args, PostgresExpression ... origArgs) {
                int nr = 0;
                for (PostgresConstant c : args) {
                    if (!c.isNull()) continue;
                    ++nr;
                }
                return PostgresConstant.createIntConstant(nr);
            }

            @Override
            public PostgresSchema.PostgresDataType[] getInputTypesForReturnType(PostgresSchema.PostgresDataType returnType, int nrArguments) {
                return this.getRandomTypes(nrArguments);
            }

            @Override
            public boolean supportsReturnType(PostgresSchema.PostgresDataType type) {
                return type == PostgresSchema.PostgresDataType.INT;
            }

            @Override
            public boolean isVariadic() {
                return true;
            }
        };

        private String functionName;
        final int nrArgs;
        private final boolean variadic;

        public PostgresSchema.PostgresDataType[] getRandomTypes(int nr) {
            PostgresSchema.PostgresDataType[] types = new PostgresSchema.PostgresDataType[nr];
            for (int i = 0; i < types.length; ++i) {
                types[i] = PostgresSchema.PostgresDataType.getRandomType();
            }
            return types;
        }

        private PostgresFunctionWithResult(int nrArgs, String functionName) {
            this.nrArgs = nrArgs;
            this.functionName = functionName;
            this.variadic = false;
        }

        public int getNrArgs() {
            return this.nrArgs;
        }

        public abstract PostgresConstant apply(PostgresConstant[] var1, PostgresExpression ... var2);

        public String toString() {
            return this.functionName;
        }

        public boolean isVariadic() {
            return this.variadic;
        }

        public String getName() {
            return this.functionName;
        }

        public abstract boolean supportsReturnType(PostgresSchema.PostgresDataType var1);

        public abstract PostgresSchema.PostgresDataType[] getInputTypesForReturnType(PostgresSchema.PostgresDataType var1, int var2);

        public boolean checkArguments(PostgresExpression ... constants) {
            return true;
        }
    }
}

