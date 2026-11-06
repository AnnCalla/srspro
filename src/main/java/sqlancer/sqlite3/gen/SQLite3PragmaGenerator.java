/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.gen;

import java.sql.SQLException;
import java.util.function.Supplier;
import sqlancer.Randomly;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.sqlite3.SQLite3GlobalState;

public class SQLite3PragmaGenerator {
    private final StringBuilder sb = new StringBuilder();
    private final ExpectedErrors errors = new ExpectedErrors();

    public void createPragma(String pragmaName, Supplier<Object> supplier) {
        Object value;
        boolean setSchema = Randomly.getBoolean();
        boolean setValue = Randomly.getBoolean();
        this.sb.append("PRAGMA ");
        if (setSchema) {
            this.sb.append(Randomly.fromOptions("main.", "temp."));
        }
        this.sb.append(pragmaName);
        if (setValue && (value = supplier.get()) != null) {
            this.sb.append(" = ");
            this.sb.append(supplier.get());
        }
    }

    public SQLQueryAdapter insert(SQLite3GlobalState globalState) {
        Randomly r = globalState.getRandomly();
        Pragma p = Randomly.fromOptions(Pragma.values());
        switch (p) {
            case APPLICATION_ID: {
                this.createPragma("application_id", () -> Randomly.getNonCachedInteger());
                break;
            }
            case AUTO_VACUUM: {
                this.createPragma("auto_vacuum", () -> Randomly.fromOptions("NONE", "FULL", "INCREMENTAL"));
                break;
            }
            case AUTOMATIC_INDEX: {
                this.createPragma("automatic_index", () -> SQLite3PragmaGenerator.getRandomTextBoolean());
                break;
            }
            case BUSY_TIMEOUT: {
                this.createPragma("busy_timeout", () -> {
                    if (Randomly.getBoolean()) {
                        return 0;
                    }
                    return Math.max(10000L, Randomly.getNonCachedInteger());
                });
                break;
            }
            case CACHE_SIZE: {
                this.createPragma("cache_size", () -> {
                    if (Randomly.getBoolean()) {
                        return 0;
                    }
                    return Randomly.getNonCachedInteger();
                });
                break;
            }
            case CACHE_SPILL_ENABLED: {
                this.createPragma("cache_spill", () -> SQLite3PragmaGenerator.getRandomTextBoolean());
                break;
            }
            case CACHE_SPILL_SIZE: {
                this.createPragma("cache_spill", () -> Randomly.getNonCachedInteger());
                break;
            }
            case CELL_SIZE_CHECK: {
                this.createPragma("cell_size_check", () -> SQLite3PragmaGenerator.getRandomTextBoolean());
                break;
            }
            case CHECKPOINT_FULLSYNC: {
                this.createPragma("checkpoint_fullfsync", () -> SQLite3PragmaGenerator.getRandomTextBoolean());
                break;
            }
            case DEFAULT_CACHE_SIZE: {
                this.createPragma("default_cache_size", () -> r.getInteger());
                break;
            }
            case DEFER_FOREIGN_KEY: {
                this.createPragma("defer_foreign_keys", () -> SQLite3PragmaGenerator.getRandomTextBoolean());
                break;
            }
            case FOREIGN_KEYS: {
                this.createPragma("foreign_keys", () -> SQLite3PragmaGenerator.getRandomTextBoolean());
                break;
            }
            case IGNORE_CHECK_CONSTRAINTS: {
                this.createPragma("ignore_check_constraints", () -> SQLite3PragmaGenerator.getRandomTextBoolean());
                break;
            }
            case INCREMENTAL_VACUUM: {
                if (Randomly.getBoolean()) {
                    this.createPragma("incremental_vacuum", () -> null);
                    break;
                }
                this.sb.append(String.format("PRAGMA incremental_vacuum(%d)", r.getInteger()));
                break;
            }
            case INTEGRITY_CHECK: {
                this.createPragma("integrity_check", () -> null);
                break;
            }
            case JOURNAL_MODE: {
                this.createPragma("journal_mode", () -> Randomly.fromOptions("DELETE", "TRUNCATE", "PERSIST", "MEMORY", "WAL"));
                this.errors.add("from within a transaction");
                break;
            }
            case JOURNAL_SIZE_LIMIT: {
                this.createPragma("journal_size_limit", () -> {
                    if (Randomly.getBoolean()) {
                        return 0;
                    }
                    return Randomly.getNonCachedInteger();
                });
                break;
            }
            case LEGACY_FORMAT: {
                this.createPragma("legacy_file_format", () -> SQLite3PragmaGenerator.getRandomTextBoolean());
                break;
            }
            case LOCKING_MODE: {
                this.createPragma("locking_mode", () -> Randomly.fromOptions("NORMAL", "EXCLUSIVE"));
                break;
            }
            case MMAP_SIZE: {
                this.createPragma("mmap_size", () -> Randomly.getNonCachedInteger());
                break;
            }
            case OPTIMIZE: {
                this.createPragma("optimize", () -> null);
                break;
            }
            case RECURSIVE_TRIGGERS: {
                this.createPragma("recursive_triggers", () -> SQLite3PragmaGenerator.getRandomTextBoolean());
                break;
            }
            case REVERSE_UNORDERED_SELECTS: {
                this.createPragma("reverse_unordered_selects", () -> SQLite3PragmaGenerator.getRandomTextBoolean());
                break;
            }
            case SECURE_DELETE: {
                this.createPragma("secure_delete", () -> Randomly.fromOptions("true", "false", "FAST"));
                break;
            }
            case SHORT_COLUMN_NAMES: {
                this.createPragma("short_column_names", () -> SQLite3PragmaGenerator.getRandomTextBoolean());
                break;
            }
            case SHRINK_MEMORY: {
                this.createPragma("shrink_memory", () -> null);
                break;
            }
            case SOFT_HEAP_LIMIT: {
                this.createPragma("soft_heap_limit", () -> {
                    if (Randomly.getBoolean()) {
                        return 0;
                    }
                    return r.getPositiveInteger();
                });
                break;
            }
            case STATS: {
                this.createPragma("stats", () -> null);
                break;
            }
            case THREADS: {
                this.createPragma("threads", () -> Randomly.getNonCachedInteger());
                break;
            }
            case WAL_AUTOCHECKPOINT: {
                this.createPragma("wal_autocheckpoint", () -> Randomly.getNonCachedInteger());
                break;
            }
            case WAL_CHECKPOINT: {
                this.sb.append("PRAGMA wal_checkpoint(");
                this.sb.append(Randomly.fromOptions("PASSIVE", "FULL", "RESTART", "TRUNCATE"));
                this.sb.append(")");
                this.errors.add("database table is locked");
                break;
            }
            default: {
                throw new AssertionError((Object)p);
            }
        }
        this.sb.append(";");
        String pragmaString = this.sb.toString();
        this.errors.add("The database file is locked");
        return new SQLQueryAdapter(pragmaString, this.errors);
    }

    public static SQLQueryAdapter insertPragma(SQLite3GlobalState globalState) throws SQLException {
        return new SQLite3PragmaGenerator().insert(globalState);
    }

    private static String getRandomTextBoolean() {
        return Randomly.fromOptions("true", "false");
    }

    private static enum Pragma {
        APPLICATION_ID,
        AUTO_VACUUM,
        AUTOMATIC_INDEX,
        BUSY_TIMEOUT,
        CACHE_SIZE,
        CACHE_SPILL_ENABLED,
        CACHE_SPILL_SIZE,
        CELL_SIZE_CHECK,
        CHECKPOINT_FULLSYNC,
        DEFAULT_CACHE_SIZE,
        DEFER_FOREIGN_KEY,
        FOREIGN_KEYS,
        IGNORE_CHECK_CONSTRAINTS,
        INCREMENTAL_VACUUM,
        INTEGRITY_CHECK,
        JOURNAL_MODE,
        JOURNAL_SIZE_LIMIT,
        OPTIMIZE,
        LEGACY_FORMAT,
        LOCKING_MODE,
        MMAP_SIZE,
        RECURSIVE_TRIGGERS,
        REVERSE_UNORDERED_SELECTS,
        SECURE_DELETE,
        SHRINK_MEMORY,
        SOFT_HEAP_LIMIT,
        STATS,
        SHORT_COLUMN_NAMES,
        THREADS,
        WAL_AUTOCHECKPOINT,
        WAL_CHECKPOINT;

    }
}

