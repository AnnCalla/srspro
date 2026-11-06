/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.gen;

import java.util.List;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.cockroachdb.CockroachDBBugs;
import sqlancer.cockroachdb.CockroachDBOptions;
import sqlancer.cockroachdb.CockroachDBProvider;
import sqlancer.cockroachdb.CockroachDBSchema;
import sqlancer.cockroachdb.gen.CockroachDBGenerator;
import sqlancer.common.query.SQLQueryAdapter;

public class CockroachDBIndexGenerator
extends CockroachDBGenerator {
    public CockroachDBIndexGenerator(CockroachDBProvider.CockroachDBGlobalState globalState) {
        super(globalState);
    }

    public static SQLQueryAdapter create(CockroachDBProvider.CockroachDBGlobalState s) {
        if (((CockroachDBSchema)s.getSchema()).getIndexCount() >= ((CockroachDBOptions)s.getDbmsSpecificOptions()).maxNumIndexes) {
            throw new IgnoreMeException();
        }
        return new CockroachDBIndexGenerator(s).getQuery();
    }

    @Override
    public void buildStatement() {
        boolean hashSharded;
        this.errors.add("is part of the primary index and therefore implicit in all indexes");
        this.errors.add("already contains column");
        this.errors.add("violates unique constraint");
        this.errors.add("schema change statement cannot follow a statement that has written in the same transaction");
        this.errors.add("and thus is not indexable");
        this.errors.add("the following columns are not indexable due to their type");
        this.errors.add("cannot determine type of empty array. Consider annotating with the desired type");
        this.errors.add("incompatible IF expression");
        if (CockroachDBBugs.bug84154) {
            this.errors.add("overflow during Encode");
            this.errors.add("of type interval");
        }
        CockroachDBSchema.CockroachDBTable table = ((CockroachDBSchema)this.globalState.getSchema()).getRandomTable(t -> !t.isView());
        this.sb.append("CREATE ");
        if (Randomly.getBoolean()) {
            this.sb.append("UNIQUE ");
        }
        this.sb.append("INDEX ON ");
        this.sb.append(table.getName());
        List<CockroachDBSchema.CockroachDBColumn> columns = table.getRandomNonEmptyColumnSubset();
        CockroachDBIndexGenerator.addColumns(this.sb, columns, true);
        boolean bl = hashSharded = ((CockroachDBOptions)this.globalState.getDbmsSpecificOptions()).testHashIndexes && Randomly.getBooleanWithSmallProbability();
        if (hashSharded) {
            this.sb.append(" USING HASH WITH BUCKET_COUNT=");
            this.sb.append(Randomly.getNotCachedInteger(2, 2048));
            this.errors.add("null value in column");
            this.errors.add("cannot create a sharded index on a computed column");
        }
        if (Randomly.getBoolean()) {
            List<CockroachDBSchema.CockroachDBColumn> columns2 = table.getRandomNonEmptyColumnSubset();
            columns2.removeAll(columns);
            if (!columns2.isEmpty()) {
                this.sb.append(" ");
                this.sb.append(Randomly.fromOptions("STORING", "COVERING"));
                this.sb.append(" ");
                CockroachDBIndexGenerator.addColumns(this.sb, columns2, false);
            }
        }
    }
}

