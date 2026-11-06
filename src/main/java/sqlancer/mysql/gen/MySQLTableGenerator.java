/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.gen;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.common.DBMSCommon;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.mysql.MySQLBugs;
import sqlancer.mysql.MySQLGlobalState;
import sqlancer.mysql.MySQLSchema;

public class MySQLTableGenerator {
    private final StringBuilder sb = new StringBuilder();
    private final boolean allowPrimaryKey;
    private boolean setPrimaryKey;
    private final String tableName;
    private final Randomly r;
    private boolean tableHasNullableColumn;
    private MySQLSchema.MySQLTable.MySQLEngine engine;
    private int keysSpecified;
    private final List<String> columns = new ArrayList<String>();
    private final MySQLSchema schema;
    private final MySQLGlobalState globalState;

    public MySQLTableGenerator(MySQLGlobalState globalState, String tableName) {
        this.tableName = tableName;
        this.r = globalState.getRandomly();
        this.schema = (MySQLSchema)globalState.getSchema();
        this.allowPrimaryKey = Randomly.getBoolean();
        this.globalState = globalState;
    }

    public static SQLQueryAdapter generate(MySQLGlobalState globalState, String tableName) {
        return new MySQLTableGenerator(globalState, tableName).create();
    }

    private SQLQueryAdapter create() {
        ExpectedErrors errors = new ExpectedErrors();
        this.sb.append("CREATE");
        this.sb.append(" TABLE");
        if (Randomly.getBoolean()) {
            this.sb.append(" IF NOT EXISTS");
        }
        this.sb.append(" ");
        this.sb.append(this.tableName);
        if (Randomly.getBoolean() && !this.schema.getDatabaseTables().isEmpty()) {
            this.sb.append(" LIKE ");
            this.sb.append(((MySQLSchema.MySQLTable)this.schema.getRandomTable()).getName());
            return new SQLQueryAdapter(this.sb.toString(), true);
        }
        this.sb.append("(");
        for (int i = 0; i < 1 + Randomly.smallNumber(); ++i) {
            if (i != 0) {
                this.sb.append(", ");
            }
            this.appendColumn(i);
        }
        this.sb.append(")");
        this.sb.append(" ");
        this.appendTableOptions();
        this.appendPartitionOptions();
        if (this.engine == MySQLSchema.MySQLTable.MySQLEngine.CSV && (this.tableHasNullableColumn || this.setPrimaryKey)) {
            throw new IgnoreMeException();
        }
        if (this.engine == MySQLSchema.MySQLTable.MySQLEngine.ARCHIVE && (this.tableHasNullableColumn || this.keysSpecified > 1)) {
            errors.add("Too many keys specified; max 1 keys allowed");
            errors.add("Table handler doesn't support NULL in given index");
            this.addCommonErrors(errors);
            return new SQLQueryAdapter(this.sb.toString(), errors, true);
        }
        this.addCommonErrors(errors);
        return new SQLQueryAdapter(this.sb.toString(), errors, true);
    }

    private void addCommonErrors(ExpectedErrors list) {
        list.add("The storage engine for the table doesn't support");
        list.add("doesn't have this option");
        list.add("must include all columns");
        list.add("not allowed type for this type of partitioning");
        list.add("doesn't support BLOB/TEXT columns");
        list.add("A BLOB field is not allowed in partition function");
        list.add("Too many keys specified; max 1 keys allowed");
        list.add("The total length of the partitioning fields is too large");
        list.add("Got error -1 - 'Unknown error -1' from storage engine");
    }

    private void appendPartitionOptions() {
        if (this.engine != MySQLSchema.MySQLTable.MySQLEngine.INNO_DB) {
            return;
        }
        if (Randomly.getBoolean()) {
            return;
        }
        this.sb.append(" PARTITION BY");
        switch (Randomly.fromOptions(PartitionOptions.values())) {
            case HASH: {
                if (Randomly.getBoolean()) {
                    this.sb.append(" LINEAR");
                }
                this.sb.append(" HASH(");
                this.sb.append(Randomly.fromList(this.columns));
                this.sb.append(")");
                break;
            }
            case KEY: {
                if (Randomly.getBoolean()) {
                    this.sb.append(" LINEAR");
                }
                this.sb.append(" KEY");
                if (Randomly.getBoolean()) {
                    this.sb.append(" ALGORITHM=");
                    this.sb.append(Randomly.fromOptions(1, 2));
                }
                this.sb.append(" (");
                this.sb.append(Randomly.nonEmptySubset(this.columns).stream().collect(Collectors.joining(", ")));
                this.sb.append(")");
                break;
            }
            default: {
                throw new AssertionError();
            }
        }
    }

    private void appendTableOptions() {
        List<TableOptions> tableOptions = TableOptions.getRandomTableOptions();
        int i = 0;
        block16: for (TableOptions o : tableOptions) {
            if (i++ != 0) {
                this.sb.append(", ");
            }
            switch (o) {
                case AUTO_INCREMENT: {
                    this.sb.append("AUTO_INCREMENT = ");
                    this.sb.append(this.r.getPositiveInteger());
                    continue block16;
                }
                case AVG_ROW_LENGTH: {
                    this.sb.append("AVG_ROW_LENGTH = ");
                    this.sb.append(this.r.getLong(0L, 0x100000000L));
                    continue block16;
                }
                case CHECKSUM: {
                    this.sb.append("CHECKSUM = 1");
                    continue block16;
                }
                case COMPRESSION: {
                    this.sb.append("COMPRESSION = '");
                    this.sb.append(Randomly.fromOptions("ZLIB", "LZ4", "NONE"));
                    this.sb.append("'");
                    continue block16;
                }
                case DELAY_KEY_WRITE: {
                    this.sb.append("DELAY_KEY_WRITE = ");
                    this.sb.append(Randomly.fromOptions(0, 1));
                    continue block16;
                }
                case ENGINE: {
                    String fromOptions = Randomly.fromOptions("InnoDB", "MyISAM", "MEMORY", "HEAP", "CSV", "ARCHIVE");
                    this.engine = MySQLSchema.MySQLTable.MySQLEngine.get(fromOptions);
                    this.sb.append("ENGINE = ");
                    this.sb.append(fromOptions);
                    continue block16;
                }
                case INSERT_METHOD: {
                    this.sb.append("INSERT_METHOD = ");
                    this.sb.append(Randomly.fromOptions("NO", "FIRST", "LAST"));
                    continue block16;
                }
                case KEY_BLOCK_SIZE: {
                    this.sb.append("KEY_BLOCK_SIZE = ");
                    this.sb.append(this.r.getInteger(0, 65536));
                    continue block16;
                }
                case MAX_ROWS: {
                    this.sb.append("MAX_ROWS = ");
                    this.sb.append(this.r.getLong(0L, Long.MAX_VALUE));
                    continue block16;
                }
                case MIN_ROWS: {
                    this.sb.append("MIN_ROWS = ");
                    this.sb.append(this.r.getLong(1L, Long.MAX_VALUE));
                    continue block16;
                }
                case PACK_KEYS: {
                    this.sb.append("PACK_KEYS = ");
                    this.sb.append(Randomly.fromOptions("1", "0", "DEFAULT"));
                    continue block16;
                }
                case STATS_AUTO_RECALC: {
                    this.sb.append("STATS_AUTO_RECALC = ");
                    this.sb.append(Randomly.fromOptions("1", "0", "DEFAULT"));
                    continue block16;
                }
                case STATS_PERSISTENT: {
                    this.sb.append("STATS_PERSISTENT = ");
                    this.sb.append(Randomly.fromOptions("1", "0", "DEFAULT"));
                    continue block16;
                }
                case STATS_SAMPLE_PAGES: {
                    this.sb.append("STATS_SAMPLE_PAGES = ");
                    this.sb.append(this.r.getInteger(1, Short.MAX_VALUE));
                    continue block16;
                }
            }
            throw new AssertionError((Object)o);
        }
    }

    private void appendColumn(int columnId) {
        String columnName = DBMSCommon.createColumnName(columnId);
        this.columns.add(columnName);
        this.sb.append(columnName);
        this.appendColumnDefinition();
    }

    private void appendColumnOption(MySQLSchema.MySQLDataType type) {
        boolean isTextType = type == MySQLSchema.MySQLDataType.VARCHAR;
        boolean isNull = false;
        boolean columnHasPrimaryKey = false;
        List<ColumnOptions> columnOptions = Randomly.subset(ColumnOptions.values());
        if (!columnOptions.contains((Object)ColumnOptions.NULL_OR_NOT_NULL)) {
            this.tableHasNullableColumn = true;
        }
        if (isTextType) {
            columnOptions.remove((Object)ColumnOptions.PRIMARY_KEY);
            columnOptions.remove((Object)ColumnOptions.UNIQUE);
        }
        block8: for (ColumnOptions o : columnOptions) {
            this.sb.append(" ");
            switch (o) {
                case NULL_OR_NOT_NULL: {
                    if (!columnHasPrimaryKey) {
                        if (Randomly.getBoolean()) {
                            this.sb.append("NULL");
                        }
                        this.tableHasNullableColumn = true;
                        isNull = true;
                        continue block8;
                    }
                    this.sb.append("NOT NULL");
                    continue block8;
                }
                case UNIQUE: {
                    this.sb.append("UNIQUE");
                    ++this.keysSpecified;
                    if (!Randomly.getBoolean()) continue block8;
                    this.sb.append(" KEY");
                    continue block8;
                }
                case COMMENT: {
                    this.sb.append(String.format("COMMENT '%s' ", "asdf"));
                    continue block8;
                }
                case COLUMN_FORMAT: {
                    this.sb.append("COLUMN_FORMAT ");
                    this.sb.append(Randomly.fromOptions("FIXED", "DYNAMIC", "DEFAULT"));
                    continue block8;
                }
                case STORAGE: {
                    this.sb.append("STORAGE ");
                    this.sb.append(Randomly.fromOptions("DISK", "MEMORY"));
                    continue block8;
                }
                case PRIMARY_KEY: {
                    if (!this.allowPrimaryKey || this.setPrimaryKey || isNull) continue block8;
                    this.sb.append("PRIMARY KEY");
                    this.setPrimaryKey = true;
                    columnHasPrimaryKey = true;
                    continue block8;
                }
            }
            throw new AssertionError();
        }
    }

    private void appendColumnDefinition() {
        this.sb.append(" ");
        MySQLSchema.MySQLDataType randomType = MySQLSchema.MySQLDataType.getRandom(this.globalState);
        this.appendType(randomType);
        this.sb.append(" ");
        this.appendColumnOption(randomType);
    }

    private void appendType(MySQLSchema.MySQLDataType randomType) {
        switch (randomType) {
            case DECIMAL: {
                this.sb.append("DECIMAL");
                MySQLTableGenerator.optionallyAddPrecisionAndScale(this.sb);
                break;
            }
            case INT: {
                this.sb.append(Randomly.fromOptions("TINYINT", "SMALLINT", "MEDIUMINT", "INT", "BIGINT"));
                if (!Randomly.getBoolean()) break;
                this.sb.append("(");
                this.sb.append(Randomly.getNotCachedInteger(0, 255));
                this.sb.append(")");
                break;
            }
            case VARCHAR: {
                this.sb.append(Randomly.fromOptions("VARCHAR(500)", "TINYTEXT", "TEXT", "MEDIUMTEXT", "LONGTEXT"));
                break;
            }
            case FLOAT: {
                this.sb.append("FLOAT");
                MySQLTableGenerator.optionallyAddPrecisionAndScale(this.sb);
                break;
            }
            case DOUBLE: {
                this.sb.append(Randomly.fromOptions("DOUBLE", "FLOAT"));
                MySQLTableGenerator.optionallyAddPrecisionAndScale(this.sb);
                break;
            }
            default: {
                throw new AssertionError();
            }
        }
        if (randomType.isNumeric()) {
            if (Randomly.getBoolean() && randomType != MySQLSchema.MySQLDataType.INT && !MySQLBugs.bug99127) {
                this.sb.append(" UNSIGNED");
            }
            if (!this.globalState.usesPQS() && !MySQLBugs.bug107608 && Randomly.getBoolean()) {
                this.sb.append(" ZEROFILL");
            }
        }
    }

    public static void optionallyAddPrecisionAndScale(StringBuilder sb) {
        if (Randomly.getBoolean() && !MySQLBugs.bug99183) {
            sb.append("(");
            long m = Randomly.getNotCachedInteger(1, 65);
            sb.append(m);
            sb.append(", ");
            long nCandidate = Randomly.getNotCachedInteger(1, 30);
            long n = Math.min(nCandidate, m);
            sb.append(n);
            sb.append(")");
        }
    }

    private static enum ColumnOptions {
        NULL_OR_NOT_NULL,
        UNIQUE,
        COMMENT,
        COLUMN_FORMAT,
        STORAGE,
        PRIMARY_KEY;

    }

    private static enum TableOptions {
        AUTO_INCREMENT,
        AVG_ROW_LENGTH,
        CHECKSUM,
        COMPRESSION,
        DELAY_KEY_WRITE,
        ENGINE,
        INSERT_METHOD,
        KEY_BLOCK_SIZE,
        MAX_ROWS,
        MIN_ROWS,
        PACK_KEYS,
        STATS_AUTO_RECALC,
        STATS_PERSISTENT,
        STATS_SAMPLE_PAGES;


        public static List<TableOptions> getRandomTableOptions() {
            List<TableOptions> options = Randomly.getBooleanWithSmallProbability() ? Randomly.subset(TableOptions.values()) : (Randomly.getBoolean() ? Collections.emptyList() : Randomly.nonEmptySubset(Arrays.asList(TableOptions.values()), Randomly.smallNumber()));
            return options;
        }
    }

    private static enum PartitionOptions {
        HASH,
        KEY;

    }
}

