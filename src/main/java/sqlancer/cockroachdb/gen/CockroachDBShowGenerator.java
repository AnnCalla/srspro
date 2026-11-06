/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.gen;

import sqlancer.Randomly;
import sqlancer.cockroachdb.CockroachDBErrors;
import sqlancer.cockroachdb.CockroachDBProvider;
import sqlancer.cockroachdb.CockroachDBSchema;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;

public final class CockroachDBShowGenerator {
    private CockroachDBShowGenerator() {
    }

    public static SQLQueryAdapter show(CockroachDBProvider.CockroachDBGlobalState globalState) {
        ExpectedErrors errors = new ExpectedErrors();
        StringBuilder sb = new StringBuilder();
        switch (Randomly.fromOptions(Option.values())) {
            case EXPERIMENTAL_FINGERPRINTS: {
                sb.append("SHOW EXPERIMENTAL_FINGERPRINTS FROM TABLE ");
                sb.append(((CockroachDBSchema)globalState.getSchema()).getRandomTable(t -> !t.isView()).getName());
                errors.add("bytea encoded value ends with incomplete escape sequence");
                errors.add("invalid bytea escape sequence");
                break;
            }
            case DATABASES: {
                sb.append("SHOW DATABASES");
                break;
            }
            case RANGES: {
                sb.append("SHOW RANGES FROM TABLE ");
                sb.append(((CockroachDBSchema)globalState.getSchema()).getRandomTable(t -> !t.isView()).getName());
                break;
            }
            case LOCALITY: {
                sb.append("SHOW LOCALITY");
                break;
            }
            case SEQUENCES: {
                sb.append("SHOW SEQUENCES");
                break;
            }
            case TRACE_FOR_SESSION: {
                sb.append("SHOW ");
                if (Randomly.getBoolean()) {
                    sb.append("COMPACT ");
                }
                if (Randomly.getBoolean()) {
                    sb.append("KV ");
                }
                sb.append("TRACE FOR SESSION;");
                break;
            }
            default: {
                throw new AssertionError();
            }
        }
        CockroachDBErrors.addTransactionErrors(errors);
        return new SQLQueryAdapter(sb.toString(), errors);
    }

    private static enum Option {
        EXPERIMENTAL_FINGERPRINTS,
        DATABASES,
        RANGES,
        LOCALITY,
        SEQUENCES,
        TRACE_FOR_SESSION;

    }
}

