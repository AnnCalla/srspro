/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.gen;

import java.sql.SQLException;
import java.util.List;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.tidb.TiDBErrors;
import sqlancer.tidb.TiDBOptions;
import sqlancer.tidb.TiDBProvider;
import sqlancer.tidb.TiDBSchema;
import sqlancer.tidb.gen.TiDBTableGenerator;

public final class TiDBIndexGenerator {
    private TiDBIndexGenerator() {
    }

    public static SQLQueryAdapter getQuery(TiDBProvider.TiDBGlobalState globalState) throws SQLException {
        if (((TiDBSchema)globalState.getSchema()).getIndexCount() > ((TiDBOptions)globalState.getDbmsSpecificOptions()).maxNumIndexes) {
            throw new IgnoreMeException();
        }
        ExpectedErrors errors = new ExpectedErrors();
        TiDBErrors.addCommonErrors(errors);
        TiDBSchema.TiDBTable randomTable = ((TiDBSchema)globalState.getSchema()).getRandomTable(t -> !t.isView());
        String indexName = ((TiDBSchema)globalState.getSchema()).getFreeIndexName();
        StringBuilder sb = new StringBuilder("CREATE ");
        boolean unique = Randomly.getBooleanWithRatherLowProbability();
        if (unique) {
            sb.append("UNIQUE ");
            errors.add("Duplicate for key");
            errors.add("Duplicate entry ");
            errors.add("A UNIQUE INDEX must include all columns in the table's partitioning function");
        }
        sb.append("INDEX ");
        sb.append(indexName);
        sb.append(" ON ");
        sb.append(randomTable.getName());
        sb.append("(");
        int nr = Math.min(Randomly.smallNumber() + 1, randomTable.getColumns().size());
        List subset = unique && randomTable.isPartitioned() ? randomTable.getColumns() : Randomly.extractNrRandomColumns(randomTable.getColumns(), nr);
        for (int i = 0; i < subset.size(); ++i) {
            if (i != 0) {
                sb.append(", ");
            }
            sb.append(((TiDBSchema.TiDBColumn)subset.get(i)).getName());
            if (!randomTable.isView()) {
                TiDBTableGenerator.appendSpecifiers(sb, ((TiDBSchema.TiDBCompositeDataType)((TiDBSchema.TiDBColumn)subset.get(i)).getType()).getPrimitiveDataType());
            }
            if (!Randomly.getBoolean()) continue;
            sb.append(" ");
            sb.append(Randomly.fromOptions("ASC", "DESC"));
        }
        sb.append(")");
        if (Randomly.getBooleanWithRatherLowProbability()) {
            sb.append(" KEY_BLOCK_SIZE ");
            sb.append(Randomly.getPositiveOrZeroNonCachedInteger());
        }
        errors.add("Cannot decode index value, because");
        errors.add("index already exist");
        errors.add("Data truncation");
        errors.add("key was too long");
        return new SQLQueryAdapter(sb.toString(), errors, true);
    }
}

