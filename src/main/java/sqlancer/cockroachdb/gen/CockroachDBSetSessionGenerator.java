/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.gen;

import java.util.function.Function;
import sqlancer.Randomly;
import sqlancer.cockroachdb.CockroachDBErrors;
import sqlancer.cockroachdb.CockroachDBProvider;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;

public final class CockroachDBSetSessionGenerator {
    private CockroachDBSetSessionGenerator() {
    }

    public static String onOff(CockroachDBProvider.CockroachDBGlobalState globalState) {
        return Randomly.fromOptions("true", "false");
    }

    public static SQLQueryAdapter create(CockroachDBProvider.CockroachDBGlobalState globalState) {
        CockroachDBSetting s = Randomly.fromOptions(CockroachDBSetting.values());
        StringBuilder sb = new StringBuilder("SET SESSION ");
        sb.append((Object)s);
        sb.append("=");
        sb.append(s.f.apply(globalState));
        ExpectedErrors errors = new ExpectedErrors();
        CockroachDBErrors.addTransactionErrors(errors);
        return new SQLQueryAdapter(sb.toString(), errors);
    }

    private static enum CockroachDBSetting {
        BYTEA_OUTPUT(g -> Randomly.fromOptions("hex", "escape", "base64")),
        DEFAULT_INT_SIZE(g -> Randomly.fromOptions(4, 8)),
        DISTSQL(g -> Randomly.fromOptions("on", "off", "auto", "always")),
        ENABLE_IMPLICIT_SELECT_FOR_UPDATE(CockroachDBSetSessionGenerator::onOff),
        ENABLE_INSERT_FAST_PATH(CockroachDBSetSessionGenerator::onOff),
        ENABLE_ZIGZAG_JOIN(CockroachDBSetSessionGenerator::onOff),
        SERIAL_NORMALIZATION(g -> Randomly.fromOptions("'rowid'", "'virtual_sequence'")),
        REORDER_JOINS_LIMIT(g -> g.getRandomly().getInteger(0, Integer.MAX_VALUE)),
        SQL_SAFE_UPDATES(g -> "off"),
        TRACING(CockroachDBSetSessionGenerator::onOff),
        VECTORIZE(g -> Randomly.fromOptions("on", "off"));

        private Function<CockroachDBProvider.CockroachDBGlobalState, Object> f;

        private CockroachDBSetting(Function<CockroachDBProvider.CockroachDBGlobalState, Object> f) {
            this.f = f;
        }
    }
}

