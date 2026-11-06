/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.ast;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import sqlancer.Randomly;
import sqlancer.cockroachdb.CockroachDBSchema;
import sqlancer.cockroachdb.ast.CockroachDBConstant;
import sqlancer.cockroachdb.ast.CockroachDBExpression;
import sqlancer.cockroachdb.ast.CockroachDBFunctionCall;
import sqlancer.cockroachdb.gen.CockroachDBExpressionGenerator;

public enum CockroachDBFunction {
    IF(null){

        @Override
        public boolean isCompatibleWithReturnType(CockroachDBSchema.CockroachDBCompositeDataType returnType) {
            return true;
        }

        @Override
        public CockroachDBSchema.CockroachDBDataType[] getArgumentTypes(CockroachDBSchema.CockroachDBCompositeDataType returnType) {
            return new CockroachDBSchema.CockroachDBDataType[]{CockroachDBSchema.CockroachDBDataType.BOOL, returnType.getPrimitiveDataType(), returnType.getPrimitiveDataType()};
        }
    }
    ,
    NULLIF(null){

        @Override
        public boolean isCompatibleWithReturnType(CockroachDBSchema.CockroachDBCompositeDataType returnType) {
            return true;
        }

        @Override
        public CockroachDBSchema.CockroachDBDataType[] getArgumentTypes(CockroachDBSchema.CockroachDBCompositeDataType returnType) {
            return new CockroachDBSchema.CockroachDBDataType[]{returnType.getPrimitiveDataType(), returnType.getPrimitiveDataType()};
        }
    }
    ,
    ILIKE_ESCAPE(CockroachDBSchema.CockroachDBDataType.BOOL, new CockroachDBSchema.CockroachDBDataType[]{CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING}){

        @Override
        List<CockroachDBExpression> getArgumentsForReturnType(CockroachDBExpressionGenerator gen, int depth, CockroachDBSchema.CockroachDBDataType[] argumentTypes2, CockroachDBSchema.CockroachDBCompositeDataType returnType2) {
            return this.getLastArgAsConstantString(gen, depth, argumentTypes2, returnType2);
        }

        private List<CockroachDBExpression> getLastArgAsConstantString(CockroachDBExpressionGenerator gen, int depth, CockroachDBSchema.CockroachDBDataType[] argumentTypes2, CockroachDBSchema.CockroachDBCompositeDataType returnType2) {
            List<CockroachDBExpression> args = super.getArgumentsForReturnType(gen, depth, argumentTypes2, returnType2);
            args.set(2, CockroachDBConstant.createStringConstant(gen.getGlobalState().getRandomly().getChar()));
            return args;
        }
    }
    ,
    ABS_INT("ABS", CockroachDBSchema.CockroachDBDataType.INT, CockroachDBSchema.CockroachDBDataType.INT),
    ACOS(CockroachDBSchema.CockroachDBDataType.FLOAT, CockroachDBSchema.CockroachDBDataType.FLOAT),
    ASCII(CockroachDBSchema.CockroachDBDataType.INT, CockroachDBSchema.CockroachDBDataType.STRING),
    BIT_LENGTH1("BIT_LENGTH", CockroachDBSchema.CockroachDBDataType.INT, CockroachDBSchema.CockroachDBDataType.BYTES),
    BIT_LENGTH2("BIT_LENGTH", CockroachDBSchema.CockroachDBDataType.INT, CockroachDBSchema.CockroachDBDataType.STRING),
    BTRIM1("BTRIM", CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING),
    BTRIM2("BTRIM", CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING),
    CHAR_LENGTH1("CHAR_LENGTH", CockroachDBSchema.CockroachDBDataType.INT, CockroachDBSchema.CockroachDBDataType.BYTES),
    CHAR_LENGTH2("CHAR_LENGTH", CockroachDBSchema.CockroachDBDataType.INT, CockroachDBSchema.CockroachDBDataType.STRING),
    CHARACTER_LENGTH1("CHARACTER_LENGTH", CockroachDBSchema.CockroachDBDataType.INT, CockroachDBSchema.CockroachDBDataType.STRING),
    CHARACTER_LENGTH2("CHARACTER_LENGTH", CockroachDBSchema.CockroachDBDataType.INT, CockroachDBSchema.CockroachDBDataType.BYTES),
    CHR(CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.INT),
    INITCAP(CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING),
    LEFT1("LEFT", CockroachDBSchema.CockroachDBDataType.BYTES, CockroachDBSchema.CockroachDBDataType.BYTES, CockroachDBSchema.CockroachDBDataType.INT),
    LEFT2("LEFT", CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.INT),
    LENGTH1("LENGTH", CockroachDBSchema.CockroachDBDataType.INT, CockroachDBSchema.CockroachDBDataType.BYTES),
    LENGTH2("LENGTH", CockroachDBSchema.CockroachDBDataType.INT, CockroachDBSchema.CockroachDBDataType.STRING),
    LOWER(CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING),
    LTRIM(CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING),
    OVERLAY(CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.INT),
    QUOTE_IDENT(CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING),
    QUOTE_LITERAL(CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING),
    QUOTE_NULLABLE(CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING),
    REVERSE(CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING),
    STRPOS(CockroachDBSchema.CockroachDBDataType.INT, CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING),
    SPLIT_PART(CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.INT),
    SUBSTRING1("SUBSTRING", CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING),
    SUBSTRING2("SUBSTRING", CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING),
    SUBSTRING3("SUBSTRING", CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.INT),
    SUBSTRING4("SUBSTRING", CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.INT, CockroachDBSchema.CockroachDBDataType.INT),
    TO_ENGLISH(CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.INT),
    TO_HEX1("TO_HEX", CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.INT),
    TO_HEX("TO_HEX", CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.BYTES),
    TO_IP(CockroachDBSchema.CockroachDBDataType.BYTES, CockroachDBSchema.CockroachDBDataType.STRING),
    TO_UUID(CockroachDBSchema.CockroachDBDataType.BYTES, CockroachDBSchema.CockroachDBDataType.STRING),
    TRANSLATE(CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING),
    UPPER(CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING),
    REGEXP_REPLACE(CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.STRING),
    MD5(CockroachDBSchema.CockroachDBDataType.STRING){

        @Override
        public CockroachDBSchema.CockroachDBDataType[] getArgumentTypes(CockroachDBSchema.CockroachDBCompositeDataType returnType) {
            int nrArgs = Randomly.smallNumber() + 1;
            CockroachDBSchema.CockroachDBDataType[] argTypes = new CockroachDBSchema.CockroachDBDataType[nrArgs];
            for (int i = 0; i < nrArgs; ++i) {
                argTypes[i] = CockroachDBSchema.CockroachDBDataType.STRING;
            }
            return argTypes;
        }
    }
    ,
    CURRENT_DATABASE(CockroachDBSchema.CockroachDBDataType.STRING),
    CURRENT_SCHEMA(CockroachDBSchema.CockroachDBDataType.STRING),
    CURRENT_USER(CockroachDBSchema.CockroachDBDataType.STRING),
    VERSION(CockroachDBSchema.CockroachDBDataType.STRING);

    private CockroachDBSchema.CockroachDBDataType returnType;
    private CockroachDBSchema.CockroachDBDataType[] argumentTypes;
    private String functionName;

    private CockroachDBFunction(CockroachDBSchema.CockroachDBDataType returnType, CockroachDBSchema.CockroachDBDataType ... argumentTypes) {
        this.returnType = returnType;
        this.argumentTypes = (CockroachDBSchema.CockroachDBDataType[])argumentTypes.clone();
        this.functionName = this.toString();
    }

    private CockroachDBFunction(CockroachDBSchema.CockroachDBDataType returnType) {
        this.returnType = returnType;
        this.argumentTypes = new CockroachDBSchema.CockroachDBDataType[0];
        this.functionName = this.toString();
    }

    public String getFunctionName() {
        return this.functionName;
    }

    private CockroachDBFunction(String functionName, CockroachDBSchema.CockroachDBDataType returnType, CockroachDBSchema.CockroachDBDataType ... argumentTypes) {
        this.functionName = functionName;
        this.returnType = returnType;
        this.argumentTypes = (CockroachDBSchema.CockroachDBDataType[])argumentTypes.clone();
    }

    public boolean isCompatibleWithReturnType(CockroachDBSchema.CockroachDBCompositeDataType returnType) {
        return this.returnType == returnType.getPrimitiveDataType();
    }

    public CockroachDBSchema.CockroachDBDataType[] getArgumentTypes(CockroachDBSchema.CockroachDBCompositeDataType returnType) {
        return (CockroachDBSchema.CockroachDBDataType[])this.argumentTypes.clone();
    }

    public CockroachDBFunctionCall getCall(CockroachDBSchema.CockroachDBCompositeDataType returnType, CockroachDBExpressionGenerator gen, int depth) {
        CockroachDBSchema.CockroachDBDataType[] argumentTypes2 = this.getArgumentTypes(returnType);
        List<CockroachDBExpression> arguments = this.getArgumentsForReturnType(gen, depth, argumentTypes2, returnType);
        return new CockroachDBFunctionCall(this, arguments);
    }

    List<CockroachDBExpression> getArgumentsForReturnType(CockroachDBExpressionGenerator gen, int depth, CockroachDBSchema.CockroachDBDataType[] argumentTypes2, CockroachDBSchema.CockroachDBCompositeDataType returnType2) {
        ArrayList<CockroachDBExpression> arguments = new ArrayList<CockroachDBExpression>();
        CockroachDBSchema.CockroachDBCompositeDataType savedArrayType = null;
        if (returnType2.getPrimitiveDataType() == CockroachDBSchema.CockroachDBDataType.ARRAY) {
            savedArrayType = returnType2;
        }
        for (CockroachDBSchema.CockroachDBDataType arg : argumentTypes2) {
            CockroachDBSchema.CockroachDBCompositeDataType type;
            if (arg == CockroachDBSchema.CockroachDBDataType.ARRAY) {
                if (savedArrayType == null) {
                    savedArrayType = arg.get();
                }
                type = savedArrayType;
            } else {
                type = arg.get();
            }
            arguments.add(gen.generateExpression(type, depth + 1));
        }
        return arguments;
    }

    public static List<CockroachDBFunction> getFunctionsCompatibleWith(CockroachDBSchema.CockroachDBCompositeDataType returnType) {
        return Stream.of(CockroachDBFunction.values()).filter(f -> f.isCompatibleWithReturnType(returnType)).collect(Collectors.toList());
    }
}

