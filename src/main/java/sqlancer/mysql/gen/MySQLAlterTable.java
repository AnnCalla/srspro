/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.gen;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.mysql.MySQLBugs;
import sqlancer.mysql.MySQLGlobalState;
import sqlancer.mysql.MySQLSchema;

public class MySQLAlterTable {
    private final MySQLSchema schema;
    private final StringBuilder sb = new StringBuilder();
    boolean couldAffectSchema;
    private List<Action> selectedActions;

    public MySQLAlterTable(MySQLSchema newSchema) {
        this.schema = newSchema;
    }

    public static SQLQueryAdapter create(MySQLGlobalState globalState) {
        return new MySQLAlterTable((MySQLSchema)globalState.getSchema()).create();
    }

    private SQLQueryAdapter create() {
        ExpectedErrors errors = ExpectedErrors.from("does not support the create option", "doesn't have this option", "is not supported for this operation", "Data truncation", "Specified key was too long");
        errors.add("Data truncated for functional index ");
        this.sb.append("ALTER TABLE ");
        MySQLSchema.MySQLTable table = (MySQLSchema.MySQLTable)this.schema.getRandomTable();
        this.sb.append(table.getName());
        this.sb.append(" ");
        ArrayList<Action> list = new ArrayList<Action>(Arrays.asList(Action.values()));
        if (!table.hasPrimaryKey() || MySQLBugs.bug95894) {
            list.remove((Object)Action.DROP_PRIMARY_KEY);
        }
        if (table.getColumns().size() == 1) {
            list.remove((Object)Action.DROP_COLUMN);
        }
        this.selectedActions = Randomly.subset(list);
        int i = 0;
        block16: for (Action a : this.selectedActions) {
            if (i++ != 0) {
                this.sb.append(", ");
            }
            switch (a) {
                case ALGORITHM: {
                    this.sb.append("ALGORITHM ");
                    this.sb.append(Randomly.fromOptions("INSTANT", "INPLACE", "COPY", "DEFAULT"));
                    continue block16;
                }
                case CHECKSUM: {
                    this.sb.append("CHECKSUM ");
                    this.sb.append(Randomly.fromOptions(0, 1));
                    continue block16;
                }
                case COMPRESSION: {
                    this.sb.append("COMPRESSION ");
                    this.sb.append("'");
                    this.sb.append(Randomly.fromOptions("ZLIB", "LZ4", "NONE"));
                    this.sb.append("'");
                    continue block16;
                }
                case DELAY_KEY_WRITE: {
                    this.sb.append("DELAY_KEY_WRITE ");
                    this.sb.append(Randomly.fromOptions(0, 1));
                    continue block16;
                }
                case DROP_COLUMN: {
                    this.sb.append("DROP ");
                    if (Randomly.getBoolean()) {
                        this.sb.append("COLUMN ");
                    }
                    this.sb.append(((MySQLSchema.MySQLColumn)table.getRandomColumn()).getName());
                    this.couldAffectSchema = true;
                    continue block16;
                }
                case DISABLE_ENABLE_KEYS: {
                    this.sb.append(Randomly.fromOptions("DISABLE", "ENABLE"));
                    this.sb.append(" KEYS");
                    continue block16;
                }
                case DROP_PRIMARY_KEY: {
                    assert (table.hasPrimaryKey());
                    this.sb.append("DROP PRIMARY KEY");
                    this.couldAffectSchema = true;
                    continue block16;
                }
                case FORCE: {
                    this.sb.append("FORCE");
                    continue block16;
                }
                case INSERT_METHOD: {
                    this.sb.append("INSERT_METHOD ");
                    this.sb.append(Randomly.fromOptions("NO", "FIRST", "LAST"));
                    continue block16;
                }
                case ROW_FORMAT: {
                    this.sb.append("ROW_FORMAT ");
                    this.sb.append(Randomly.fromOptions("DEFAULT", "DYNAMIC", "FIXED", "COMPRESSED", "REDUNDANT", "COMPACT"));
                    continue block16;
                }
                case STATS_AUTO_RECALC: {
                    this.sb.append("STATS_AUTO_RECALC ");
                    this.sb.append(Randomly.fromOptions(0, 1, "DEFAULT"));
                    continue block16;
                }
                case STATS_PERSISTENT: {
                    this.sb.append("STATS_PERSISTENT ");
                    this.sb.append(Randomly.fromOptions(0, 1, "DEFAULT"));
                    continue block16;
                }
                case PACK_KEYS: {
                    this.sb.append("PACK_KEYS ");
                    this.sb.append(Randomly.fromOptions(0, 1, "DEFAULT"));
                    continue block16;
                }
                case RENAME: {
                    this.sb.append("RENAME ");
                    if (Randomly.getBoolean()) {
                        this.sb.append(Randomly.fromOptions("TO", "AS"));
                        this.sb.append(" ");
                    }
                    this.sb.append("t");
                    this.sb.append(Randomly.smallNumber());
                    this.couldAffectSchema = true;
                    continue block16;
                }
            }
            throw new AssertionError((Object)a);
        }
        if (Randomly.getBooleanWithSmallProbability()) {
            if (i != 0) {
                this.sb.append(", ");
            }
            this.sb.append(" ORDER BY ");
            this.sb.append(table.getRandomNonEmptyColumnSubset().stream().map(c -> c.getName()).collect(Collectors.joining(", ")));
        }
        for (Action a : this.selectedActions) {
            for (String error : a.potentialErrors) {
                errors.add(error);
            }
        }
        return new SQLQueryAdapter(this.sb.toString(), errors, this.couldAffectSchema);
    }

    private static enum Action {
        ALGORITHM(new String[0]),
        CHECKSUM(new String[0]),
        COMPRESSION(new String[0]),
        DISABLE_ENABLE_KEYS("Data truncated for functional index"),
        DROP_COLUMN("Cannot drop column", "ALGORITHM=INPLACE is not supported.", "ALGORITHM=INSTANT is not supported.", "Duplicate entry", "has a partitioning function dependency and cannot be dropped or renamed.", "A primary key index cannot be invisible", "Field in list of fields for partition function not found in table", "in 'partition function'", "has a functional index dependency and cannot be dropped or renamed."),
        FORCE(new String[0]),
        DELAY_KEY_WRITE(new String[0]),
        INSERT_METHOD(new String[0]),
        ROW_FORMAT(new String[0]),
        STATS_AUTO_RECALC(new String[0]),
        STATS_PERSISTENT(new String[0]),
        PACK_KEYS(new String[0]),
        RENAME("doesn't exist", "already exists"),
        DROP_PRIMARY_KEY("ALGORITHM=INSTANT is not supported. Reason: Dropping a primary key is not allowed without also adding a new primary key. Try ALGORITHM=COPY/INPLACE.");

        private String[] potentialErrors;

        private Action(String ... couldCauseErrors) {
            this.potentialErrors = (String[])couldCauseErrors.clone();
        }
    }
}

