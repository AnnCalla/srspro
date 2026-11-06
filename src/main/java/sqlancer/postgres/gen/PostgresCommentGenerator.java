/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.gen;

import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.postgres.PostgresGlobalState;
import sqlancer.postgres.PostgresSchema;

public final class PostgresCommentGenerator {
    private PostgresCommentGenerator() {
    }

    public static SQLQueryAdapter generate(PostgresGlobalState globalState) {
        StringBuilder sb = new StringBuilder();
        sb.append("COMMENT ON ");
        Action type = Randomly.fromOptions(Action.values());
        PostgresSchema.PostgresTable randomTable = (PostgresSchema.PostgresTable)((PostgresSchema)globalState.getSchema()).getRandomTable();
        switch (type) {
            case INDEX: {
                sb.append("INDEX ");
                if (randomTable.getIndexes().isEmpty()) {
                    throw new IgnoreMeException();
                }
                sb.append(randomTable.getRandomIndex().getIndexName());
                break;
            }
            case COLUMN: {
                sb.append("COLUMN ");
                sb.append(((PostgresSchema.PostgresColumn)randomTable.getRandomColumn()).getFullQualifiedName());
                break;
            }
            case STATISTICS: {
                sb.append("STATISTICS ");
                if (randomTable.getStatistics().isEmpty()) {
                    throw new IgnoreMeException();
                }
                sb.append(randomTable.getStatistics().get(0).getName());
                break;
            }
            case TABLE: {
                sb.append("TABLE ");
                if (randomTable.isView()) {
                    throw new IgnoreMeException();
                }
                sb.append(randomTable.getName());
                break;
            }
            default: {
                throw new AssertionError((Object)type);
            }
        }
        sb.append(" IS ");
        if (Randomly.getBoolean()) {
            sb.append("NULL");
        } else {
            sb.append("'");
            sb.append(globalState.getRandomly().getString().replace("'", "''"));
            sb.append("'");
        }
        return new SQLQueryAdapter(sb.toString());
    }

    private static enum Action {
        INDEX,
        COLUMN,
        STATISTICS,
        TABLE;

    }
}

