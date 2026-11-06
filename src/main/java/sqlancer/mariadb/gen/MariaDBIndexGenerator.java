/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mariadb.gen;

import java.util.List;
import sqlancer.Randomly;
import sqlancer.common.DBMSCommon;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.mariadb.MariaDBSchema;

public final class MariaDBIndexGenerator {
    private MariaDBIndexGenerator() {
    }

    public static SQLQueryAdapter generate(MariaDBSchema s) {
        ExpectedErrors errors = new ExpectedErrors();
        StringBuilder sb = new StringBuilder("CREATE ");
        errors.add("Key/Index cannot be defined on a virtual generated column");
        errors.add("Specified key was too long");
        if (Randomly.getBoolean()) {
            errors.add("Duplicate entry");
            errors.add("Key/Index cannot be defined on a virtual generated column");
            sb.append("UNIQUE ");
        }
        sb.append("INDEX ");
        sb.append("i");
        sb.append(DBMSCommon.createColumnName(Randomly.smallNumber()));
        if (Randomly.getBoolean()) {
            sb.append(" USING ");
            sb.append(Randomly.fromOptions("BTREE", "HASH"));
        }
        sb.append(" ON ");
        MariaDBSchema.MariaDBTable randomTable = (MariaDBSchema.MariaDBTable)s.getRandomTable();
        sb.append(randomTable.getName());
        sb.append("(");
        List columns = Randomly.nonEmptySubset(randomTable.getColumns());
        for (int i = 0; i < columns.size(); ++i) {
            if (i != 0) {
                sb.append(", ");
            }
            sb.append(((MariaDBSchema.MariaDBColumn)columns.get(i)).getName());
            if (!Randomly.getBoolean()) continue;
            sb.append(" ");
            sb.append(Randomly.fromOptions("ASC", "DESC"));
        }
        sb.append(")");
        return new SQLQueryAdapter(sb.toString(), errors, true);
    }
}

