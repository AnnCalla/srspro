/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.gen;

import java.util.function.Function;
import sqlancer.Randomly;
import sqlancer.cockroachdb.CockroachDBErrors;
import sqlancer.cockroachdb.CockroachDBProvider;
import sqlancer.cockroachdb.gen.CockroachDBSetSessionGenerator;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;

public final class CockroachDBSetClusterSettingGenerator {
    private CockroachDBSetClusterSettingGenerator() {
    }

    public static SQLQueryAdapter create(CockroachDBProvider.CockroachDBGlobalState globalState) {
        CockroachDBClusterSetting s = Randomly.fromOptions(CockroachDBClusterSetting.values());
        StringBuilder sb = new StringBuilder("SET CLUSTER SETTING ");
        sb.append(s.name);
        sb.append("=");
        if (Randomly.getBooleanWithRatherLowProbability()) {
            sb.append("DEFAULT");
        } else {
            sb.append(s.f.apply(globalState));
        }
        ExpectedErrors errors = new ExpectedErrors();
        CockroachDBErrors.addTransactionErrors(errors);
        errors.add("setting updated but timed out waiting to read new value");
        CockroachDBErrors.addTransactionErrors(errors);
        return new SQLQueryAdapter(sb.toString(), errors);
    }

    private static enum CockroachDBClusterSetting {
        BACKPRESSURE_RANGE_SIZE_MULTIPLIER(" kv.range.backpressure_range_size_multiplier", g -> Randomly.getNotCachedInteger(0, Integer.MAX_VALUE)),
        RANGE_DESCRIPTOR_CACHE_SIZE("kv.range_descriptor_cache.size", g -> Randomly.getNotCachedInteger(0, Integer.MAX_VALUE)),
        SQL_QUERY_CACHE_ENABLED("sql.query_cache.enabled", CockroachDBSetSessionGenerator::onOff),
        SQL_STATS_HISTOGRAM_COLLECTION_ENABLED("sql.stats.histogram_collection.enabled", CockroachDBSetSessionGenerator::onOff),
        HISTOGRAM_COLLECT("sql.stats.histogram_collection.enabled", CockroachDBSetSessionGenerator::onOff);

        private Function<CockroachDBProvider.CockroachDBGlobalState, Object> f;
        private String name;

        private CockroachDBClusterSetting(String name, Function<CockroachDBProvider.CockroachDBGlobalState, Object> f) {
            this.name = name;
            this.f = f;
        }
    }
}

