/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres;

import java.util.Optional;
import sqlancer.postgres.PostgresSchema;

public final class PostgresCompoundDataType {
    private final PostgresSchema.PostgresDataType dataType;
    private final PostgresCompoundDataType elemType;
    private final Integer size;

    private PostgresCompoundDataType(PostgresSchema.PostgresDataType dataType, PostgresCompoundDataType elemType, Integer size) {
        this.dataType = dataType;
        this.elemType = elemType;
        this.size = size;
    }

    public PostgresSchema.PostgresDataType getDataType() {
        return this.dataType;
    }

    public PostgresCompoundDataType getElemType() {
        if (this.elemType == null) {
            throw new AssertionError();
        }
        return this.elemType;
    }

    public Optional<Integer> getSize() {
        if (this.size == null) {
            return Optional.empty();
        }
        return Optional.of(this.size);
    }

    public static PostgresCompoundDataType create(PostgresSchema.PostgresDataType type, int size) {
        return new PostgresCompoundDataType(type, null, size);
    }

    public static PostgresCompoundDataType create(PostgresSchema.PostgresDataType type) {
        return new PostgresCompoundDataType(type, null, null);
    }
}

