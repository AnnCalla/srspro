/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.gen;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.postgres.PostgresGlobalState;
import sqlancer.postgres.PostgresSchema;

public final class PostgresVacuumGenerator {
    private PostgresVacuumGenerator() {
    }

    public static SQLQueryAdapter create(PostgresGlobalState globalState) {
        PostgresSchema.PostgresTable table = (PostgresSchema.PostgresTable)((PostgresSchema)globalState.getSchema()).getRandomTable();
        StringBuilder sb = new StringBuilder("VACUUM ");
        boolean tableNamed = false;
        if (Randomly.getBoolean()) {
            sb.append("(");
            for (int i = 0; i < Randomly.smallNumber() + 1; ++i) {
                ArrayList<String> opts = new ArrayList<String>(Arrays.asList("FULL", "FREEZE", "ANALYZE", "VERBOSE", "DISABLE_PAGE_SKIPPING", "SKIP_LOCKED", "INDEX_CLEANUP", "TRUNCATE"));
                String option = Randomly.fromList(opts);
                if (i != 0) {
                    sb.append(", ");
                }
                sb.append(option);
                if (!Randomly.getBoolean()) continue;
                sb.append(" ");
                sb.append(Randomly.fromOptions(1, 0));
            }
            sb.append(")");
            if (Randomly.getBoolean()) {
                PostgresVacuumGenerator.addTableAndColumns(table, sb);
                tableNamed = true;
            }
        } else {
            String firstOption = Randomly.fromOptions("FULL", "FREEZE", "VERBOSE");
            sb.append(firstOption);
            if (Randomly.getBoolean()) {
                sb.append(" ANALYZE");
                PostgresVacuumGenerator.addTableAndColumns(table, sb);
                tableNamed = true;
            } else if (Randomly.getBoolean()) {
                sb.append(" ");
                sb.append(table.getName());
                tableNamed = true;
            }
        }
        // A database-wide VACUUM FULL rewrites the shared catalogs under exclusive locks. Run concurrently with
        // DROP DATABASE from another thread it can leave PostgreSQL 18 waiting forever for a ProcSignalBarrier,
        // which blocks every session on the server, so FULL always names a table.
        if (!tableNamed && sb.indexOf("FULL") != -1) {
            sb.append(" ");
            sb.append(table.getName());
        }
        ExpectedErrors errors = new ExpectedErrors();
        errors.add("VACUUM cannot run inside a transaction block");
        errors.add("deadlock");
        errors.add("ERROR: ANALYZE option must be specified when a column list is provided");
        errors.add("VACUUM option DISABLE_PAGE_SKIPPING cannot be used with FULL");
        return new SQLQueryAdapter(sb.toString(), errors);
    }

    private static void addTableAndColumns(PostgresSchema.PostgresTable table, StringBuilder sb) {
        sb.append(" ");
        sb.append(table.getName());
        if (Randomly.getBoolean()) {
            sb.append("(");
            sb.append(table.getRandomNonEmptyColumnSubset().stream().map(c -> c.getName()).collect(Collectors.joining(", ")));
            sb.append(")");
        }
    }
}

