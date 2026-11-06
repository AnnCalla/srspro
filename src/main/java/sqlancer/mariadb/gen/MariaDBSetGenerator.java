/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mariadb.gen;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import sqlancer.MainOptions;
import sqlancer.Randomly;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.mariadb.MariaDBBugs;
import sqlancer.mariadb.MariaDBProvider;

public class MariaDBSetGenerator {
    private final Randomly r;
    private final StringBuilder sb = new StringBuilder();
    private boolean isSingleThreaded;

    public MariaDBSetGenerator(Randomly r, MainOptions options) {
        this.r = r;
        this.isSingleThreaded = options.getNumberConcurrentThreads() == 1;
    }

    public static SQLQueryAdapter set(Randomly r, MainOptions options) {
        return new MariaDBSetGenerator(r, options).get();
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
        return new SQLQueryAdapter(this.sb.toString(), ExpectedErrors.from("At least one of the 'in_to_exists' or 'materialization' optimizer_switch flags must be 'on'"));
    }

    public static SQLQueryAdapter resetOptimizer() {
        return new SQLQueryAdapter("SET optimizer_switch='default'");
    }

    public static List<SQLQueryAdapter> getAllOptimizer(MariaDBProvider.MariaDBGlobalState globalState) {
        ArrayList<SQLQueryAdapter> result = new ArrayList<SQLQueryAdapter>();
        String[] options = new String[]{"condition_pushdown_for_derived", "condition_pushdown_for_subquery", "condition_pushdown_from_having", "derived_merge", "derived_with_keys", "exists_to_in", "extended_keys", "firstmatch", "index_condition_pushdown", "hash_join_cardinality", "index_merge", "index_merge_intersection", "index_merge_sort_intersection", "index_merge_sort_union", "index_merge_union", "in_to_exists", "join_cache_bka", "join_cache_hashed", "join_cache_incremental", "loosescan", "materialization", "mrr", "mrr_cost_based", "mrr_sort_keys", "not_null_range_scan", "optimize_join_buffer_size", "orderby_uses_equalities", "outer_join_with_cache", "partial_match_rowid_merge", "partial_match_table_scan", "rowid_filter", "semijoin", "semijoin_with_cache", "split_materialized", "subquery_cache", "table_elimination"};
        ArrayList<String> availableOptions = new ArrayList<String>(Arrays.asList(options));
        if (MariaDBBugs.bug21058) {
            availableOptions.remove("in_to_exists");
        }
        if (MariaDBBugs.bug32076) {
            availableOptions.remove("not_null_range_scan");
        }
        if (MariaDBBugs.bug32099) {
            availableOptions.remove("optimize_join_buffer_size");
        }
        if (MariaDBBugs.bug32105) {
            availableOptions.remove("join_cache_hashed");
        }
        if (MariaDBBugs.bug32106) {
            availableOptions.remove("outer_join_with_cache");
        }
        if (MariaDBBugs.bug32107) {
            availableOptions.remove("table_elimination");
        }
        if (MariaDBBugs.bug32108) {
            availableOptions.remove("join_cache_incremental");
        }
        if (MariaDBBugs.bug32143) {
            availableOptions.remove("mrr");
        }
        StringBuilder sb = new StringBuilder();
        sb.append("SET SESSION optimizer_switch = '%s'");
        for (String option : availableOptions) {
            result.add(new SQLQueryAdapter(String.format(sb.toString(), option + "=on"), ExpectedErrors.from("At least one of the 'in_to_exists' or 'materialization' optimizer_switch flags must be 'on'")));
            result.add(new SQLQueryAdapter(String.format(sb.toString(), option + "=off"), ExpectedErrors.from("At least one of the 'in_to_exists' or 'materialization' optimizer_switch flags must be 'on'")));
            result.add(new SQLQueryAdapter(String.format(sb.toString(), option + "=default"), ExpectedErrors.from("At least one of the 'in_to_exists' or 'materialization' optimizer_switch flags must be 'on'")));
        }
        return result;
    }

    private static enum Action {
        AUTOCOMMIT("autocommit", r -> 1, Scope.GLOBAL, Scope.SESSION),
        COMPLETION_TYPE("completion_type", r -> Randomly.fromOptions("'NO_CHAIN'", "'CHAIN'", "'RELEASE'", "0", "1", "2"), Scope.GLOBAL),
        CONCURRENT_INSERT("concurrent_insert", r -> Randomly.fromOptions("NEVER", "AUTO", "ALWAYS", "0", "1", "2"), Scope.GLOBAL),
        DELAY_KEY_WRITE("delay_key_write", r -> Randomly.fromOptions("ON", "OFF", "ALL"), Scope.GLOBAL),
        EQ_RANGE_INDEX_DIVE_LIMIT("eq_range_index_dive_limit", r -> r.getLong(0L, 0xFFFFFFFFL), Scope.GLOBAL),
        FLUSH("flush", r -> Randomly.fromOptions("OFF", "ON"), Scope.GLOBAL),
        FOREIGN_KEY_CHECKS("foreign_key_checks", r -> Randomly.fromOptions(1, 0), Scope.GLOBAL, Scope.SESSION),
        HOST_CACHE_SIZE("host_cache_size", r -> r.getLong(0L, 65536L), Scope.GLOBAL),
        JOIN_BUFFER_SIZE("join_buffer_size", r -> r.getLong(128L, 0x200000L), Scope.GLOBAL, Scope.SESSION),
        MAX_LENGTH_FOR_SORT_DATA("max_length_for_sort_data", r -> r.getLong(4L, 0x800000L), Scope.GLOBAL, Scope.SESSION),
        MAX_SEEKS_FOR_KEY("max_seeks_for_key", r -> r.getLong(1L, Long.MAX_VALUE), Scope.GLOBAL, Scope.SESSION),
        MAX_SORT_LENGTH("max_sort_length", r -> r.getLong(4L, 0x800000L), Scope.GLOBAL, Scope.SESSION),
        MAX_SP_RECURSION_DEPTH("max_sp_recursion_depth", r -> r.getLong(0L, 255L), Scope.GLOBAL, Scope.SESSION),
        MYISAM_DATA_POINTER_SIZE("myisam_data_pointer_size", r -> r.getLong(2L, 7L), Scope.GLOBAL),
        MYISAM_MAX_SORT_FILE_SIZE("myisam_max_sort_file_size", r -> r.getLong(0L, Long.MAX_VALUE), Scope.GLOBAL),
        MYISAM_REPAIR_THREADS("myisam_repair_threads", r -> r.getLong(1L, Long.MAX_VALUE), Scope.GLOBAL, Scope.SESSION),
        MYISAM_STATS_METHOD("myisam_stats_method", r -> Randomly.fromOptions("nulls_equal", "nulls_unequal", "nulls_ignored"), Scope.GLOBAL, Scope.SESSION),
        MYISAM_USE_MMAP("myisam_use_mmap", r -> Randomly.fromOptions("OFF", "ON"), Scope.GLOBAL),
        OPTIMIZER_PRUNE_LEVEL("optimizer_prune_level", r -> Randomly.fromOptions(0, 1), Scope.GLOBAL, Scope.SESSION),
        OPTIMIZER_SEARCH_DEPTH("optimizer_search_depth", r -> r.getLong(0L, 62L), Scope.GLOBAL, Scope.SESSION),
        OPTIMIZER_SWITCH("optimizer_switch", r -> Action.getOptimizerSwitchConfiguration(r), Scope.GLOBAL, Scope.SESSION),
        SQL_AUTO_IS_NULL("sql_auto_is_null", r -> Randomly.fromOptions("OFF", "ON"), Scope.GLOBAL, Scope.SESSION),
        SQL_BUFFER_RESULT("sql_buffer_result", r -> Randomly.fromOptions("OFF", "ON"), Scope.GLOBAL, Scope.SESSION),
        SQL_LOG_OFF("sql_log_off", r -> Randomly.fromOptions("OFF", "ON"), Scope.GLOBAL, Scope.SESSION),
        SQL_QUOTE_SHOW_CREATE("sql_quote_show_create", r -> Randomly.fromOptions("OFF", "ON"), Scope.GLOBAL, Scope.SESSION),
        UNIQUE_CHECKS("unique_checks", r -> Randomly.fromOptions("OFF", "ON"), Scope.GLOBAL, Scope.SESSION),
        JOIN_CACHE_LEVEL("join_cache_level", r -> r.getInteger(1, 8), Scope.GLOBAL, Scope.SESSION);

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
            String[] options = new String[]{"condition_pushdown_for_derived", "condition_pushdown_for_subquery", "condition_pushdown_from_having", "derived_merge", "derived_with_keys", "exists_to_in", "extended_keys", "firstmatch", "index_condition_pushdown", "hash_join_cardinality", "index_merge", "index_merge_intersection", "index_merge_sort_intersection", "index_merge_sort_union", "index_merge_union", "in_to_exists", "join_cache_bka", "join_cache_hashed", "join_cache_incremental", "loosescan", "materialization", "mrr", "mrr_cost_based", "mrr_sort_keys", "not_null_range_scan", "optimize_join_buffer_size", "orderby_uses_equalities", "outer_join_with_cache", "partial_match_rowid_merge", "partial_match_table_scan", "rowid_filter", "semijoin", "semijoin_with_cache", "split_materialized", "subquery_cache", "table_elimination"};
            List<String> optionSubset = Arrays.asList(Randomly.fromOptions(options));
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

