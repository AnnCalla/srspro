/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.gen;

import java.util.List;
import sqlancer.Randomly;
import sqlancer.cockroachdb.CockroachDBProvider;
import sqlancer.cockroachdb.CockroachDBSchema;
import sqlancer.common.gen.AbstractGenerator;

public abstract class CockroachDBGenerator
extends AbstractGenerator {
    protected final CockroachDBProvider.CockroachDBGlobalState globalState;

    public CockroachDBGenerator(CockroachDBProvider.CockroachDBGlobalState globalState) {
        this.globalState = globalState;
    }

    static void addColumns(StringBuilder sb, List<CockroachDBSchema.CockroachDBColumn> columns, boolean allowOrdering) {
        sb.append("(");
        for (int i = 0; i < columns.size(); ++i) {
            if (i != 0) {
                sb.append(", ");
            }
            sb.append(columns.get(i).getName());
            if (!allowOrdering || !Randomly.getBoolean()) continue;
            sb.append(" ");
            sb.append(Randomly.fromOptions("ASC", "DESC"));
        }
        sb.append(")");
    }
}

