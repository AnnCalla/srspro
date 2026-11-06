/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.ast;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.cockroachdb.CockroachDBSchema;
import sqlancer.cockroachdb.ast.CockroachDBExpression;

public class CockroachDBAggregate
implements CockroachDBExpression {
    private CockroachDBAggregateFunction func;
    private List<CockroachDBExpression> expr;

    public CockroachDBAggregate(CockroachDBAggregateFunction func, List<CockroachDBExpression> expr) {
        this.func = func;
        this.expr = expr;
    }

    public CockroachDBAggregateFunction getFunc() {
        return this.func;
    }

    public List<CockroachDBExpression> getExpr() {
        return this.expr;
    }

    public static enum CockroachDBAggregateFunction {
        SUM(CockroachDBSchema.CockroachDBDataType.INT, CockroachDBSchema.CockroachDBDataType.FLOAT, CockroachDBSchema.CockroachDBDataType.DECIMAL),
        SUM_INT(CockroachDBSchema.CockroachDBDataType.INT),
        AVG(CockroachDBSchema.CockroachDBDataType.INT, CockroachDBSchema.CockroachDBDataType.FLOAT, CockroachDBSchema.CockroachDBDataType.DECIMAL),
        MIN(new CockroachDBSchema.CockroachDBDataType[0]){

            @Override
            public boolean supportsReturnType(CockroachDBSchema.CockroachDBDataType returnType) {
                return true;
            }
        }
        ,
        MAX(new CockroachDBSchema.CockroachDBDataType[0]){

            @Override
            public boolean supportsReturnType(CockroachDBSchema.CockroachDBDataType returnType) {
                return true;
            }
        }
        ,
        COUNT_ROWS(new CockroachDBSchema.CockroachDBDataType[]{CockroachDBSchema.CockroachDBDataType.INT}){

            @Override
            public List<CockroachDBSchema.CockroachDBDataType> getTypes(CockroachDBSchema.CockroachDBDataType returnType) {
                return Collections.emptyList();
            }
        }
        ,
        COUNT(new CockroachDBSchema.CockroachDBDataType[]{CockroachDBSchema.CockroachDBDataType.INT}){

            @Override
            public List<CockroachDBSchema.CockroachDBDataType> getTypes(CockroachDBSchema.CockroachDBDataType returnType) {
                return Arrays.asList(CockroachDBSchema.CockroachDBDataType.getRandom());
            }
        }
        ,
        SQRDIFF(CockroachDBSchema.CockroachDBDataType.INT, CockroachDBSchema.CockroachDBDataType.FLOAT, CockroachDBSchema.CockroachDBDataType.DECIMAL),
        STDDEV(CockroachDBSchema.CockroachDBDataType.INT, CockroachDBSchema.CockroachDBDataType.FLOAT, CockroachDBSchema.CockroachDBDataType.DECIMAL),
        VARIANCE(CockroachDBSchema.CockroachDBDataType.INT, CockroachDBSchema.CockroachDBDataType.FLOAT, CockroachDBSchema.CockroachDBDataType.DECIMAL),
        XOR_AGG(CockroachDBSchema.CockroachDBDataType.BYTES, CockroachDBSchema.CockroachDBDataType.INT),
        BIT_AND(CockroachDBSchema.CockroachDBDataType.INT),
        BIT_OR(CockroachDBSchema.CockroachDBDataType.INT),
        BOOL_AND(CockroachDBSchema.CockroachDBDataType.BOOL),
        BOOL_OR(CockroachDBSchema.CockroachDBDataType.BOOL),
        STRING_AGG(new CockroachDBSchema.CockroachDBDataType[]{CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.BYTES}){

            @Override
            public List<CockroachDBSchema.CockroachDBDataType> getTypes(CockroachDBSchema.CockroachDBDataType returnType) {
                return Arrays.asList(returnType, returnType);
            }
        }
        ,
        CONCAT_AGG(CockroachDBSchema.CockroachDBDataType.STRING, CockroachDBSchema.CockroachDBDataType.BYTES);

        private CockroachDBSchema.CockroachDBDataType[] supportedReturnTypes;

        public List<CockroachDBSchema.CockroachDBDataType> getTypes(CockroachDBSchema.CockroachDBDataType returnType) {
            return Arrays.asList(returnType);
        }

        public boolean supportsReturnType(CockroachDBSchema.CockroachDBDataType returnType) {
            return Arrays.asList(this.supportedReturnTypes).stream().anyMatch(t -> t == returnType) || this.supportedReturnTypes.length == 0;
        }

        public static List<CockroachDBAggregateFunction> getAggregates(CockroachDBSchema.CockroachDBDataType type) {
            return Arrays.asList(CockroachDBAggregateFunction.values()).stream().filter(p -> p.supportsReturnType(type)).collect(Collectors.toList());
        }

        private CockroachDBAggregateFunction(CockroachDBSchema.CockroachDBDataType ... supportedReturnTypes) {
            this.supportedReturnTypes = (CockroachDBSchema.CockroachDBDataType[])supportedReturnTypes.clone();
        }

        public static CockroachDBAggregateFunction getRandomMetamorphicOracle() {
            return Randomly.fromOptions(SUM, SUM_INT, MIN, MAX, XOR_AGG, BIT_AND, BIT_OR, BOOL_AND, BOOL_OR, COUNT, AVG, COUNT_ROWS);
        }

        public CockroachDBSchema.CockroachDBDataType getRandomReturnType() {
            if (this.supportedReturnTypes.length == 0) {
                return Randomly.fromOptions(CockroachDBSchema.CockroachDBDataType.getRandom());
            }
            return Randomly.fromOptions(this.supportedReturnTypes);
        }
    }
}

