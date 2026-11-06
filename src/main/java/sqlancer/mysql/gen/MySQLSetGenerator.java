/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.gen;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import sqlancer.MainOptions;
import sqlancer.Randomly;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.mysql.MySQLGlobalState;

public class MySQLSetGenerator {
    private final Randomly r;
    private final StringBuilder sb = new StringBuilder();
    private boolean isSingleThreaded;

    public MySQLSetGenerator(Randomly r, MainOptions options) {
        this.r = r;
        this.isSingleThreaded = options.getNumberConcurrentThreads() == 1;
    }

    public static SQLQueryAdapter set(MySQLGlobalState globalState) {
        return new MySQLSetGenerator(globalState.getRandomly(), globalState.getOptions()).get();
    }

    private SQLQueryAdapter get() {
        Action a;
        this.sb.append("SET ");
        if (this.isSingleThreaded) {
            a = Randomly.fromOptions(Action.values());
            Scope[] scopes = a.getScopes();
            Scope randomScope = Randomly.fromOptions(scopes);
            switch (randomScope) {
                case GLOBAL: {
                    this.sb.append("GLOBAL");
                    break;
                }
                case SESSION: {
                    this.sb.append("SESSION");
                    break;
                }
                default: {
                    throw new AssertionError((Object)randomScope);
                }
            }
        } else {
            while (!(a = Randomly.fromOptions(Action.values())).canBeUsedInScope(Scope.SESSION)) {
            }
            this.sb.append("SESSION");
        }
        this.sb.append(" ");
        this.sb.append(a.name);
        this.sb.append(" = ");
        this.sb.append(a.prod.apply(this.r));
        return new SQLQueryAdapter(this.sb.toString());
    }

    private static enum Action {
        AUTOCOMMIT("autocommit", r -> 1, Scope.GLOBAL, Scope.SESSION),
        BIG_TABLES("big_tables", r -> Randomly.fromOptions("OFF", "ON"), Scope.GLOBAL, Scope.SESSION),
        COMPLETION_TYPE("completion_type", r -> Randomly.fromOptions("'NO_CHAIN'", "'CHAIN'", "'RELEASE'", 0, 1, 2), Scope.GLOBAL),
        BULK_INSERT_CACHE_SIZE("bulk_insert_buffer_size", r -> r.getLong(0L, Long.MAX_VALUE), Scope.GLOBAL, Scope.SESSION),
        CONCURRENT_INSERT("concurrent_insert", r -> Randomly.fromOptions("NEVER", "AUTO", "ALWAYS", 0, 1, 2), Scope.GLOBAL),
        CTE_MAX_RECURSION_DEPTH("cte_max_recursion_depth", r -> r.getLong(0L, 0xFFFFFFFFL), Scope.GLOBAL),
        DELAY_KEY_WRITE("delay_key_write", r -> Randomly.fromOptions("ON", "OFF", "ALL"), Scope.GLOBAL),
        EQ_RANGE_INDEX_DIVE_LIMIT("eq_range_index_dive_limit", r -> r.getLong(0L, 0xFFFFFFFFL), Scope.GLOBAL),
        FLUSH("flush", r -> Randomly.fromOptions("OFF", "ON"), Scope.GLOBAL),
        FOREIGN_KEY_CHECKS("foreign_key_checks", r -> Randomly.fromOptions(1, 0), Scope.GLOBAL, Scope.SESSION),
        HISTOGRAM_GENERATION_MAX_MEM_SIZE("histogram_generation_max_mem_size", r -> r.getLong(1000000L, Long.MAX_VALUE), Scope.GLOBAL, Scope.SESSION),
        HOST_CACHE_SIZE("host_cache_size", r -> r.getLong(0L, 65536L), Scope.GLOBAL),
        INTERNAL_TMP_MEM_STORAGE_ENGINE("internal_tmp_mem_storage_engine", r -> Randomly.fromOptions("TempTable", "MEMORY"), Scope.GLOBAL, Scope.SESSION),
        JOIN_BUFFER_SIZE("join_buffer_size", r -> r.getLong(128L, Long.MAX_VALUE), Scope.GLOBAL, Scope.SESSION),
        MAX_HEAP_TABLE_SIZE("max_heap_table_size", r -> r.getLong(16384L, Long.MAX_VALUE), Scope.GLOBAL, Scope.SESSION),
        MAX_LENGTH_FOR_SORT_DATA("max_length_for_sort_data", r -> r.getLong(4L, 0x800000L), Scope.GLOBAL, Scope.SESSION),
        MAX_POINTS_IN_GEOMETRY("max_points_in_geometry", r -> r.getLong(4L, 0x100000L), Scope.GLOBAL, Scope.SESSION),
        MAX_SEEKS_FOR_KEY("max_seeks_for_key", r -> r.getLong(1L, Long.MAX_VALUE), Scope.GLOBAL, Scope.SESSION),
        MAX_SORT_LENGTH("max_sort_length", r -> r.getLong(4L, 0x800000L), Scope.GLOBAL, Scope.SESSION),
        MAX_SP_RECURSION_DEPTH("max_sp_recursion_depth", r -> r.getLong(0L, 255L), Scope.GLOBAL, Scope.SESSION),
        MYISAM_DATA_POINTER_SIZE("myisam_data_pointer_size", r -> r.getLong(2L, 7L), Scope.GLOBAL),
        MYISAM_MAX_SORT_FILE_SIZE("myisam_max_sort_file_size", r -> r.getLong(0L, Long.MAX_VALUE), Scope.GLOBAL),
        MYISAM_SORT_BUFFER_SIZE("myisam_sort_buffer_size", r -> r.getLong(4096L, Long.MAX_VALUE), Scope.GLOBAL, Scope.SESSION),
        MYISAM_STATS_METHOD("myisam_stats_method", r -> Randomly.fromOptions("nulls_equal", "nulls_unequal", "nulls_ignored"), Scope.GLOBAL, Scope.SESSION),
        MYISAM_USE_MMAP("myisam_use_mmap", r -> Randomly.fromOptions("OFF", "ON"), Scope.GLOBAL),
        OLD_ALTER_TABLE("old_alter_table", r -> Randomly.fromOptions("OFF", "ON"), Scope.GLOBAL, Scope.SESSION),
        OPTIMIZER_PRUNE_LEVEL("optimizer_prune_level", r -> Randomly.fromOptions(0, 1), Scope.GLOBAL, Scope.SESSION),
        OPTIMIZER_SEARCH_DEPTH("optimizer_search_depth", r -> r.getLong(0L, 62L), Scope.GLOBAL, Scope.SESSION),
        OPTIMIZER_SWITCH("optimizer_switch", r -> Action.getOptimizerSwitchConfiguration(r), Scope.GLOBAL, Scope.SESSION),
        PARSER_MAX_MEM_SIZE("parser_max_mem_size", r -> r.getLong(10000000L, Long.MAX_VALUE), Scope.GLOBAL, Scope.SESSION),
        PRELOAD_BUFFER_SIZE("preload_buffer_size", r -> r.getLong(1024L, 0x40000000L), Scope.GLOBAL, Scope.SESSION),
        QUERY_ALLOC_BLOCK_SIZE("query_alloc_block_size", r -> r.getLong(1024L, 0xFFFFFFFFL), Scope.GLOBAL, Scope.SESSION),
        QUERY_PREALLOC_SIZE("query_prealloc_size", r -> r.getLong(8192L, Long.MAX_VALUE), Scope.GLOBAL, Scope.SESSION),
        RANGE_ALLOC_BLOCK_SIZE("range_alloc_block_size", r -> r.getLong(4096L, Long.MAX_VALUE), Scope.GLOBAL, Scope.SESSION),
        RANGE_OPTIMIZER_MAX_MEM_SIZE("range_optimizer_max_mem_size", r -> r.getLong(0L, Long.MAX_VALUE), Scope.GLOBAL, Scope.SESSION),
        RBR_EXEC_MODE("rbr_exec_mode", r -> Randomly.fromOptions("IDEMPOTENT", "STRICT"), Scope.SESSION),
        READ_BUFFER_SIZE("read_buffer_size", r -> r.getLong(8200L, 0x7FFFF000L), Scope.GLOBAL, Scope.SESSION),
        READ_RND_BUFFER_SIZE("read_rnd_buffer_size", r -> r.getLong(1L, Integer.MAX_VALUE), Scope.GLOBAL, Scope.SESSION),
        SCHEMA_DEFINITION_CACHE("schema_definition_cache", r -> r.getLong(256L, 524288L), Scope.GLOBAL),
        SHOW_CREATE_TABLE_VERBOSITY("show_create_table_verbosity", r -> Randomly.fromOptions("OFF", "ON"), Scope.GLOBAL, Scope.SESSION),
        SQL_AUTO_IS_NULL("sql_auto_is_null", r -> Randomly.fromOptions("OFF", "ON"), Scope.GLOBAL, Scope.SESSION),
        SQL_BUFFER_RESULT("sql_buffer_result", r -> Randomly.fromOptions("OFF", "ON"), Scope.GLOBAL, Scope.SESSION),
        SQL_LOG_OFF("sql_log_off", r -> Randomly.fromOptions("OFF", "ON"), Scope.GLOBAL, Scope.SESSION),
        SQL_QUOTE_SHOW_CREATE("sql_quote_show_create", r -> Randomly.fromOptions("OFF", "ON"), Scope.GLOBAL, Scope.SESSION),
        TMP_TABLE_SIZE("tmp_table_size", r -> r.getLong(1024L, Long.MAX_VALUE), Scope.GLOBAL, Scope.SESSION),
        UNIQUE_CHECKS("unique_checks", r -> Randomly.fromOptions("OFF", "ON"), Scope.GLOBAL, Scope.SESSION);

        private String name;
        private Function<Randomly, Object> prod;
        private final Scope[] scopes;

        private Action(String name, Function<Randomly, Object> prod, Scope ... scopes) {
            if (scopes.length == 0) {
                throw new AssertionError((Object)name);
            }
            this.name = name;
            this.prod = prod;
            this.scopes = (Scope[])scopes.clone();
        }

        private static String getOptimizerSwitchConfiguration(Randomly r) {
            StringBuilder sb = new StringBuilder();
            sb.append("'");
            String[] options = new String[]{"batched_key_access", "block_nested_loop", "condition_fanout_filter", "derived_merge", "engine_condition_pushdown", "index_condition_pushdown", "use_index_extensions", "index_merge", "index_merge_intersection", "index_merge_sort_union", "index_merge_union", "use_invisible_indexes", "mrr", "mrr_cost_based", "skip_scan", "semijoin", "duplicateweedout", "firstmatch", "loosescan", "materialization", "subquery_materialization_cost_based"};
            List<String> optionSubset = Randomly.nonEmptySubset(options);
            sb.append(optionSubset.stream().map(s -> s + "=" + Randomly.fromOptions("on", "off")).collect(Collectors.joining(",")));
            sb.append("'");
            return sb.toString();
        }

        public boolean canBeUsedInScope(Scope session) {
            for (Scope scope : this.scopes) {
                if (scope != session) continue;
                return true;
            }
            return false;
        }

        public Scope[] getScopes() {
            return (Scope[])this.scopes.clone();
        }
    }

    private static enum Scope {
        GLOBAL,
        SESSION;

    }
}

