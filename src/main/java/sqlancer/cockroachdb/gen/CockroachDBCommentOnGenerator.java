/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.gen;

import java.util.List;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.cockroachdb.CockroachDBErrors;
import sqlancer.cockroachdb.CockroachDBProvider;
import sqlancer.cockroachdb.CockroachDBSchema;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.common.schema.TableIndex;

public final class CockroachDBCommentOnGenerator {
    private CockroachDBCommentOnGenerator() {
    }

    public static SQLQueryAdapter comment(CockroachDBProvider.CockroachDBGlobalState globalState) {
        StringBuilder sb = new StringBuilder("COMMENT ON ");
        CockroachDBSchema.CockroachDBTable randomTable = ((CockroachDBSchema)globalState.getSchema()).getRandomTable(t -> !t.isView());
        switch (Randomly.fromOptions(Option.values())) {
            case TABLE: {
                sb.append("TABLE ");
                sb.append(randomTable.getName());
                break;
            }
            case INDEX: {
                List indexes = randomTable.getIndexes();
                if (indexes.isEmpty()) {
                    throw new IgnoreMeException();
                }
                TableIndex index = (TableIndex)Randomly.fromList(indexes);
                if (index.getIndexName().contains("primary")) {
                    throw new IgnoreMeException();
                }
                sb.append("INDEX ");
                sb.append(index.getIndexName());
                break;
            }
            case COLUMN: {
                sb.append("COLUMN ");
                CockroachDBSchema.CockroachDBColumn randomColumn = (CockroachDBSchema.CockroachDBColumn)randomTable.getRandomColumn();
                sb.append(randomColumn.getFullQualifiedName());
                break;
            }
            default: {
                throw new AssertionError();
            }
        }
        sb.append(" IS '");
        sb.append(globalState.getRandomly().getString().replace("'", "''"));
        sb.append("'");
        ExpectedErrors errors = new ExpectedErrors();
        CockroachDBErrors.addTransactionErrors(errors);
        return new SQLQueryAdapter(sb.toString(), errors);
    }

    private static enum Option {
        TABLE,
        INDEX,
        COLUMN;

    }
}

