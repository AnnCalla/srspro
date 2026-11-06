/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.gen;

import java.util.List;
import java.util.stream.Collectors;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.postgres.PostgresGlobalState;
import sqlancer.postgres.PostgresSchema;

public final class PostgresReindexGenerator {
    private PostgresReindexGenerator() {
    }

    public static SQLQueryAdapter create(PostgresGlobalState globalState) {
        ExpectedErrors errors = new ExpectedErrors();
        errors.add("could not create unique index");
        StringBuilder sb = new StringBuilder();
        sb.append("REINDEX");
        sb.append(" ");
        Scope scope = Randomly.fromOptions(Scope.values());
        switch (scope) {
            case INDEX: {
                List<PostgresSchema.PostgresIndex> indexes;
                sb.append("INDEX ");
                if (Randomly.getBoolean()) {
                    sb.append("CONCURRENTLY ");
                }
                if ((indexes = ((PostgresSchema.PostgresTable)((PostgresSchema)globalState.getSchema()).getRandomTable()).getIndexes()).isEmpty()) {
                    throw new IgnoreMeException();
                }
                sb.append(indexes.stream().map(i -> i.getIndexName()).collect(Collectors.joining()));
                break;
            }
            case TABLE: {
                sb.append("TABLE ");
                if (Randomly.getBoolean()) {
                    sb.append("CONCURRENTLY ");
                }
                sb.append(((PostgresSchema)globalState.getSchema()).getRandomTable(t -> !t.isView()).getName());
                break;
            }
            case DATABASE: {
                sb.append("DATABASE ");
                if (Randomly.getBoolean()) {
                    sb.append("CONCURRENTLY ");
                }
                sb.append(((PostgresSchema)globalState.getSchema()).getDatabaseName());
                break;
            }
            default: {
                throw new AssertionError((Object)scope);
            }
        }
        errors.add("already contains data");
        errors.add("does not exist");
        errors.add("REINDEX is not yet implemented for partitioned indexes");
        return new SQLQueryAdapter(sb.toString(), errors);
    }

    private static enum Scope {
        INDEX,
        TABLE,
        DATABASE;

    }
}

