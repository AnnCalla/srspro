/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.ast;

import java.util.ArrayList;
import java.util.List;
import sqlancer.Randomly;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.ast.PostgresConstant;
import sqlancer.postgres.ast.PostgresExpression;
import sqlancer.postgres.gen.PostgresExpressionGenerator;

public enum PostgresFunctionWithUnknownResult {
    ABBREV("abbrev", PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.INET),
    BROADCAST("broadcast", PostgresSchema.PostgresDataType.INET, PostgresSchema.PostgresDataType.INET),
    FAMILY("family", PostgresSchema.PostgresDataType.INT, PostgresSchema.PostgresDataType.INET),
    HOSTMASK("hostmask", PostgresSchema.PostgresDataType.INET, PostgresSchema.PostgresDataType.INET),
    MASKLEN("masklen", PostgresSchema.PostgresDataType.INT, PostgresSchema.PostgresDataType.INET),
    NETMASK("netmask", PostgresSchema.PostgresDataType.INET, PostgresSchema.PostgresDataType.INET),
    SET_MASKLEN("set_masklen", PostgresSchema.PostgresDataType.INET, PostgresSchema.PostgresDataType.INET, PostgresSchema.PostgresDataType.INT),
    TEXT("text", PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.INET),
    INET_SAME_FAMILY("inet_same_family", PostgresSchema.PostgresDataType.BOOLEAN, PostgresSchema.PostgresDataType.INET, PostgresSchema.PostgresDataType.INET),
    CURRENT_DATABASE("current_database", PostgresSchema.PostgresDataType.TEXT, new PostgresSchema.PostgresDataType[0]),
    CURRENT_SCHEMA("current_schema", PostgresSchema.PostgresDataType.TEXT, new PostgresSchema.PostgresDataType[0]),
    INET_CLIENT_PORT("inet_client_port", PostgresSchema.PostgresDataType.INT, new PostgresSchema.PostgresDataType[0]),
    PG_BACKEND_PID("pg_backend_pid", PostgresSchema.PostgresDataType.INT, new PostgresSchema.PostgresDataType[0]),
    PG_CURRENT_LOGFILE("pg_current_logfile", PostgresSchema.PostgresDataType.TEXT, new PostgresSchema.PostgresDataType[0]),
    PG_IS_OTHER_TEMP_SCHEMA("pg_is_other_temp_schema", PostgresSchema.PostgresDataType.BOOLEAN, new PostgresSchema.PostgresDataType[0]),
    PG_JIT_AVAILABLE("pg_jit_available", PostgresSchema.PostgresDataType.BOOLEAN, new PostgresSchema.PostgresDataType[0]),
    PG_NOTIFICATION_QUEUE_USAGE("pg_notification_queue_usage", PostgresSchema.PostgresDataType.REAL, new PostgresSchema.PostgresDataType[0]),
    PG_TRIGGER_DEPTH("pg_trigger_depth", PostgresSchema.PostgresDataType.INT, new PostgresSchema.PostgresDataType[0]),
    VERSION("version", PostgresSchema.PostgresDataType.TEXT, new PostgresSchema.PostgresDataType[0]),
    TO_CHAR("to_char", PostgresSchema.PostgresDataType.TEXT, new PostgresSchema.PostgresDataType[]{PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.TEXT}){

        @Override
        public PostgresExpression[] getArguments(PostgresSchema.PostgresDataType returnType, PostgresExpressionGenerator gen, int depth) {
            PostgresExpression[] args = super.getArguments(returnType, gen, depth);
            args[0] = gen.generateExpression(PostgresSchema.PostgresDataType.getRandomType());
            return args;
        }
    }
    ,
    ASCII("ascii", PostgresSchema.PostgresDataType.INT, PostgresSchema.PostgresDataType.TEXT),
    BTRIM("btrim", PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.TEXT),
    CHR("chr", PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.INT),
    CONVERT_FROM("convert_from", PostgresSchema.PostgresDataType.TEXT, new PostgresSchema.PostgresDataType[]{PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.TEXT}){

        @Override
        public PostgresExpression[] getArguments(PostgresSchema.PostgresDataType returnType, PostgresExpressionGenerator gen, int depth) {
            PostgresExpression[] args = super.getArguments(returnType, gen, depth);
            args[1] = PostgresConstant.createTextConstant(Randomly.fromOptions("UTF8", "LATIN1"));
            return args;
        }
    }
    ,
    INITCAP("initcap", PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.TEXT),
    LEFT("left", PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.INT, PostgresSchema.PostgresDataType.TEXT),
    LOWER("lower", PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.TEXT),
    MD5("md5", PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.TEXT),
    UPPER("upper", PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.TEXT),
    QUOTE_LITERAL("quote_literal", PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.TEXT),
    QUOTE_IDENT("quote_ident", PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.TEXT),
    REGEX_REPLACE("regex_replace", PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.TEXT),
    REPLACE("replace", PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.TEXT),
    REVERSE("reverse", PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.TEXT),
    RIGHT("right", PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.INT),
    RPAD("rpad", PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.INT, PostgresSchema.PostgresDataType.TEXT),
    RTRIM("rtrim", PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.TEXT),
    SPLIT_PART("split_part", PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.INT),
    STRPOS("strpos", PostgresSchema.PostgresDataType.INT, PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.TEXT),
    SUBSTR("substr", PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.INT, PostgresSchema.PostgresDataType.INT),
    TO_ASCII("to_ascii", PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.TEXT),
    TO_HEX("to_hex", PostgresSchema.PostgresDataType.INT, PostgresSchema.PostgresDataType.TEXT),
    TRANSLATE("translate", PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.TEXT),
    ABS("abs", PostgresSchema.PostgresDataType.REAL, PostgresSchema.PostgresDataType.REAL),
    CBRT("cbrt", PostgresSchema.PostgresDataType.REAL, PostgresSchema.PostgresDataType.REAL),
    CEILING("ceiling", PostgresSchema.PostgresDataType.REAL, new PostgresSchema.PostgresDataType[0]),
    DEGREES("degrees", PostgresSchema.PostgresDataType.REAL, new PostgresSchema.PostgresDataType[0]),
    EXP("exp", PostgresSchema.PostgresDataType.REAL, new PostgresSchema.PostgresDataType[0]),
    LN("ln", PostgresSchema.PostgresDataType.REAL, new PostgresSchema.PostgresDataType[0]),
    LOG("log", PostgresSchema.PostgresDataType.REAL, new PostgresSchema.PostgresDataType[0]),
    LOG2("log", PostgresSchema.PostgresDataType.REAL, PostgresSchema.PostgresDataType.REAL),
    PI("pi", PostgresSchema.PostgresDataType.REAL, new PostgresSchema.PostgresDataType[0]),
    POWER("power", PostgresSchema.PostgresDataType.REAL, PostgresSchema.PostgresDataType.REAL),
    TRUNC("trunc", PostgresSchema.PostgresDataType.REAL, PostgresSchema.PostgresDataType.INT),
    TRUNC2("trunc", PostgresSchema.PostgresDataType.REAL, PostgresSchema.PostgresDataType.INT, PostgresSchema.PostgresDataType.REAL),
    FLOOR("floor", PostgresSchema.PostgresDataType.REAL, new PostgresSchema.PostgresDataType[0]),
    ACOS("acos", PostgresSchema.PostgresDataType.REAL, new PostgresSchema.PostgresDataType[0]),
    ACOSD("acosd", PostgresSchema.PostgresDataType.REAL, new PostgresSchema.PostgresDataType[0]),
    ASIN("asin", PostgresSchema.PostgresDataType.REAL, new PostgresSchema.PostgresDataType[0]),
    ASIND("asind", PostgresSchema.PostgresDataType.REAL, new PostgresSchema.PostgresDataType[0]),
    ATAN("atan", PostgresSchema.PostgresDataType.REAL, new PostgresSchema.PostgresDataType[0]),
    ATAND("atand", PostgresSchema.PostgresDataType.REAL, new PostgresSchema.PostgresDataType[0]),
    ATAN2("atan2", PostgresSchema.PostgresDataType.REAL, PostgresSchema.PostgresDataType.REAL),
    ATAN2D("atan2d", PostgresSchema.PostgresDataType.REAL, PostgresSchema.PostgresDataType.REAL),
    COS("cos", PostgresSchema.PostgresDataType.REAL, new PostgresSchema.PostgresDataType[0]),
    COSD("cosd", PostgresSchema.PostgresDataType.REAL, new PostgresSchema.PostgresDataType[0]),
    COT("cot", PostgresSchema.PostgresDataType.REAL, new PostgresSchema.PostgresDataType[0]),
    COTD("cotd", PostgresSchema.PostgresDataType.REAL, new PostgresSchema.PostgresDataType[0]),
    SIN("sin", PostgresSchema.PostgresDataType.REAL, new PostgresSchema.PostgresDataType[0]),
    SIND("sind", PostgresSchema.PostgresDataType.REAL, new PostgresSchema.PostgresDataType[0]),
    TAN("tan", PostgresSchema.PostgresDataType.REAL, new PostgresSchema.PostgresDataType[0]),
    TAND("tand", PostgresSchema.PostgresDataType.REAL, new PostgresSchema.PostgresDataType[0]),
    SINH("sinh", PostgresSchema.PostgresDataType.REAL, new PostgresSchema.PostgresDataType[0]),
    COSH("cosh", PostgresSchema.PostgresDataType.REAL, new PostgresSchema.PostgresDataType[0]),
    TANH("tanh", PostgresSchema.PostgresDataType.REAL, new PostgresSchema.PostgresDataType[0]),
    ASINH("asinh", PostgresSchema.PostgresDataType.REAL, new PostgresSchema.PostgresDataType[0]),
    ACOSH("acosh", PostgresSchema.PostgresDataType.REAL, new PostgresSchema.PostgresDataType[0]),
    ATANH("atanh", PostgresSchema.PostgresDataType.REAL, new PostgresSchema.PostgresDataType[0]),
    GET_BIT("get_bit", PostgresSchema.PostgresDataType.INT, PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.INT),
    GET_BYTE("get_byte", PostgresSchema.PostgresDataType.INT, PostgresSchema.PostgresDataType.TEXT, PostgresSchema.PostgresDataType.INT),
    RANGE_LOWER("lower", PostgresSchema.PostgresDataType.INT, PostgresSchema.PostgresDataType.RANGE),
    RANGE_UPPER("upper", PostgresSchema.PostgresDataType.INT, PostgresSchema.PostgresDataType.RANGE),
    RANGE_ISEMPTY("isempty", PostgresSchema.PostgresDataType.BOOLEAN, PostgresSchema.PostgresDataType.RANGE),
    RANGE_LOWER_INC("lower_inc", PostgresSchema.PostgresDataType.BOOLEAN, PostgresSchema.PostgresDataType.RANGE),
    RANGE_UPPER_INC("upper_inc", PostgresSchema.PostgresDataType.BOOLEAN, PostgresSchema.PostgresDataType.RANGE),
    RANGE_LOWER_INF("lower_inf", PostgresSchema.PostgresDataType.BOOLEAN, PostgresSchema.PostgresDataType.RANGE),
    RANGE_UPPER_INF("upper_inf", PostgresSchema.PostgresDataType.BOOLEAN, PostgresSchema.PostgresDataType.RANGE),
    RANGE_MERGE("range_merge", PostgresSchema.PostgresDataType.RANGE, PostgresSchema.PostgresDataType.RANGE, PostgresSchema.PostgresDataType.RANGE),
    GET_COLUMN_SIZE("get_column_size", PostgresSchema.PostgresDataType.INT, PostgresSchema.PostgresDataType.TEXT);

    private String functionName;
    private PostgresSchema.PostgresDataType returnType;
    private PostgresSchema.PostgresDataType[] argTypes;

    private PostgresFunctionWithUnknownResult(String functionName, PostgresSchema.PostgresDataType returnType, PostgresSchema.PostgresDataType ... indexType) {
        this.functionName = functionName;
        this.returnType = returnType;
        this.argTypes = (PostgresSchema.PostgresDataType[])indexType.clone();
    }

    public boolean isCompatibleWithReturnType(PostgresSchema.PostgresDataType t) {
        return t == this.returnType;
    }

    public PostgresExpression[] getArguments(PostgresSchema.PostgresDataType returnType, PostgresExpressionGenerator gen, int depth) {
        PostgresExpression[] args = new PostgresExpression[this.argTypes.length];
        for (int i = 0; i < args.length; ++i) {
            args[i] = gen.generateExpression(depth, this.argTypes[i]);
        }
        return args;
    }

    public String getName() {
        return this.functionName;
    }

    public static List<PostgresFunctionWithUnknownResult> getSupportedFunctions(PostgresSchema.PostgresDataType type) {
        ArrayList<PostgresFunctionWithUnknownResult> functions = new ArrayList<PostgresFunctionWithUnknownResult>();
        for (PostgresFunctionWithUnknownResult func : PostgresFunctionWithUnknownResult.values()) {
            if (!func.isCompatibleWithReturnType(type)) continue;
            functions.add(func);
        }
        return functions;
    }
}

