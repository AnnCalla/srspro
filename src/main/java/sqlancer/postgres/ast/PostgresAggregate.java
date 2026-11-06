/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.ast;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.common.ast.FunctionNode;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.ast.PostgresExpression;

public class PostgresAggregate
extends FunctionNode<PostgresAggregate.PostgresAggregateFunction, PostgresExpression>
implements PostgresExpression {
    public PostgresAggregate(List<PostgresExpression> args, PostgresAggregateFunction func) {
        super(func, args);
    }

    public static enum PostgresAggregateFunction {
        AVG(PostgresSchema.PostgresDataType.INT, PostgresSchema.PostgresDataType.FLOAT, PostgresSchema.PostgresDataType.REAL, PostgresSchema.PostgresDataType.DECIMAL),
        BIT_AND(PostgresSchema.PostgresDataType.INT),
        BIT_OR(PostgresSchema.PostgresDataType.INT),
        BOOL_AND(PostgresSchema.PostgresDataType.BOOLEAN),
        BOOL_OR(PostgresSchema.PostgresDataType.BOOLEAN),
        COUNT(PostgresSchema.PostgresDataType.INT),
        EVERY(PostgresSchema.PostgresDataType.BOOLEAN),
        MAX(new PostgresSchema.PostgresDataType[0]),
        MIN(new PostgresSchema.PostgresDataType[0]),
        SUM(PostgresSchema.PostgresDataType.INT, PostgresSchema.PostgresDataType.FLOAT, PostgresSchema.PostgresDataType.REAL, PostgresSchema.PostgresDataType.DECIMAL);

        private PostgresSchema.PostgresDataType[] supportedReturnTypes;

        private PostgresAggregateFunction(PostgresSchema.PostgresDataType ... supportedReturnTypes) {
            this.supportedReturnTypes = (PostgresSchema.PostgresDataType[])supportedReturnTypes.clone();
        }

        public List<PostgresSchema.PostgresDataType> getTypes(PostgresSchema.PostgresDataType returnType) {
            return Arrays.asList(returnType);
        }

        public boolean supportsReturnType(PostgresSchema.PostgresDataType returnType) {
            return Arrays.asList(this.supportedReturnTypes).stream().anyMatch(t -> t == returnType) || this.supportedReturnTypes.length == 0;
        }

        public static List<PostgresAggregateFunction> getAggregates(PostgresSchema.PostgresDataType type) {
            return Arrays.asList(PostgresAggregateFunction.values()).stream().filter(p -> p.supportsReturnType(type)).collect(Collectors.toList());
        }

        public PostgresSchema.PostgresDataType getRandomReturnType() {
            if (this.supportedReturnTypes.length == 0) {
                return Randomly.fromOptions(PostgresSchema.PostgresDataType.getRandomType());
            }
            return Randomly.fromOptions(this.supportedReturnTypes);
        }
    }
}

