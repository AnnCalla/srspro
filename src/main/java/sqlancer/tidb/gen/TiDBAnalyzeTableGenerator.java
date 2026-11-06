/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.gen;

import java.sql.SQLException;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.common.schema.TableIndex;
import sqlancer.tidb.TiDBErrors;
import sqlancer.tidb.TiDBProvider;
import sqlancer.tidb.TiDBSchema;

public final class TiDBAnalyzeTableGenerator {
    private TiDBAnalyzeTableGenerator() {
    }

    public static SQLQueryAdapter getQuery(TiDBProvider.TiDBGlobalState globalState) throws SQLException {
        ExpectedErrors errors = new ExpectedErrors();
        TiDBErrors.addCommonErrors(errors);
        TiDBSchema.TiDBTable table = ((TiDBSchema)globalState.getSchema()).getRandomTable(t -> !t.isView());
        List analyzableIndexes = table.getIndexes().stream().filter(index -> !index.getIndexName().equalsIgnoreCase("PRIMARY")).collect(Collectors.toList());
        boolean analyzeIndex = !analyzableIndexes.isEmpty() && Randomly.getBoolean();
        StringBuilder sb = new StringBuilder("ANALYZE TABLE ");
        sb.append(table.getName());
        if (analyzeIndex) {
            sb.append(" INDEX ");
            sb.append(((TableIndex)Randomly.fromList(analyzableIndexes)).getIndexName());
        }
        if (Randomly.getBoolean()) {
            sb.append(" WITH ");
            sb.append(Randomly.getNotCachedInteger(1, 1024));
            sb.append(" BUCKETS");
        }
        errors.add("Fast analyze hasn't reached General Availability and only support analyze version 1 currently");
        return new SQLQueryAdapter(sb.toString(), errors);
    }
}

