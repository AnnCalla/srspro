package sqlancer.common.oracle;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import sqlancer.ComparatorHelper;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.SQLGlobalState;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.common.schema.AbstractTable;
import sqlancer.common.schema.AbstractTableColumn;

/** Dialect-independent plumbing of the SRSPro oracles: inputs, identifier rebinding, probe scoring, relation checks. */
public final class SRSProSupport {
    private SRSProSupport() {
    }

    /** The four relation forms of a synthesized family, in the order of the rule inventory. */
    public enum Form {
        EQUAL, UNION, INTERSECT, DISJOINT
    }

    /** How the returned rows of the two sides are compared (results checking, Section III-D). */
    public enum Check {
        BAG, SET, SEQUENCE, INTERSECTION, DISJOINT
    }

    @FunctionalInterface
    public interface Rule {
        void run() throws SQLException;
    }

    /** A query input under a fixed alias; {@code from} is a base table or a derived table with the same columns. */
    public static final class Table {
        public final AbstractTable<?, ?, ?> raw;
        public final String name;
        public final String alias;
        public final List<Column> columns = new ArrayList<>();
        public String from;

        public Table(AbstractTable<?, ?, ?> raw, String alias, String from, Function<AbstractTableColumn<?, ?>, String> typeOf) {
            this.raw = raw;
            this.name = raw.getName();
            this.alias = alias;
            this.from = from;
            for (AbstractTableColumn<?, ?> column : raw.getColumns()) {
                this.columns.add(new Column(this, column, typeOf.apply(column)));
            }
        }
    }

    public static final class Column {
        public final Table table;
        public final String name;
        public final String type;
        public final AbstractTableColumn<?, ?> raw;
        /** The value prints differently after a UNION or a derived table (e.g. ZEROFILL), so condition (a) of Proposition 2 fails. */
        public boolean lossy;

        Column(Table table, AbstractTableColumn<?, ?> raw, String type) {
            this.table = table;
            this.raw = raw;
            this.name = raw.getName();
            this.type = type;
        }

        public String key() {
            return this.table.name + "." + this.name;
        }
    }

    @FunctionalInterface
    public interface Probe {
        List<byte[]> sample(List<String> candidates) throws SQLException;
    }

    /** Runs one check under the statistics, which record it as completed, skipped (with the reason) or failed. */
    public static void counted(SRSProStatistics statistics, Consumer<SRSProStatistics.Attempt> current, Rule check) throws SQLException {
        SRSProStatistics.Attempt attempt = statistics == null ? null : statistics.start();
        current.accept(attempt);
        SRSProStatistics.Outcome outcome = SRSProStatistics.Outcome.FAILED;
        try {
            check.run();
            outcome = SRSProStatistics.Outcome.COMPLETED;
        } catch (IgnoreMeException skipped) {
            outcome = SRSProStatistics.Outcome.SKIPPED;
            if (attempt != null) {
                attempt.skipped(skipped.getMessage());
            }
            throw skipped;
        } finally {
            if (attempt != null) {
                statistics.finish(attempt, outcome);
            }
        }
    }

    /**
     * The truth values (1 TRUE, 0 FALSE, 2 UNKNOWN) of the candidates on the rows of {@code source} (FROM .. LIMIT n):
     * empty after a timeout, null when a candidate fails with an expected error.
     */
    public static List<byte[]> probe(SQLGlobalState<?, ?> state, List<String> candidates, String source, int timeoutSeconds, ExpectedErrors expected, Predicate<SQLException> timedOut)
            throws SQLException {
        String query = "SELECT " + candidates.stream().map(p -> "CASE WHEN (" + p + ") THEN 1 WHEN NOT (" + p + ") THEN 0 ELSE 2 END").collect(Collectors.joining(", ")) + source;
        List<byte[]> rows = new ArrayList<>();
        try (Statement statement = state.getConnection().createStatement()) {
            if (timeoutSeconds > 0) {
                statement.setQueryTimeout(timeoutSeconds);
            }
            try (ResultSet result = statement.executeQuery(query)) {
                while (result.next()) {
                    byte[] row = new byte[candidates.size()];
                    for (int i = 0; i < row.length; ++i) {
                        row[i] = result.getByte(i + 1);
                    }
                    rows.add(row);
                }
            }
        } catch (SQLException error) {
            if (timedOut.test(error)) {
                return Collections.emptyList();
            } else if (error.getMessage() != null && expected.errorIsExpected(error.getMessage())) {
                return null;
            }
            throw error;
        }
        return rows;
    }

    /** Probe-guided choice: drops the candidates that fail to evaluate, then keeps the {@code arity} best-scoring ones. */
    public static List<String> choose(List<String> candidates, int arity, Probe probe) throws SQLException {
        List<byte[]> sample = probe.sample(candidates);
        if (sample == null) {
            List<String> valid = new ArrayList<>();
            for (String candidate : candidates) {
                if (probe.sample(Collections.singletonList(candidate)) != null) {
                    valid.add(candidate);
                }
            }
            if (valid.size() < arity) {
                throw new IgnoreMeException("TOO_FEW_VALID_PREDICATES");
            }
            candidates = valid;
            sample = probe.sample(candidates);
        }
        if (sample == null || sample.isEmpty()) {
            return Randomly.nonEmptySubset(candidates, arity);
        }
        List<String> pool = candidates;
        return Arrays.stream(best(sample, pool.size(), arity)).mapToObj(pool::get).collect(Collectors.toList());
    }

    /** A join key pair of X and Y: same type preferred, then comparable types; any pair when {@code any}, else the check is skipped. */
    public static Column[] keyPair(List<Column> left, List<Column> right, BiPredicate<Column, Column> compatible, boolean any) {
        List<Column[]> same = new ArrayList<>();
        List<Column[]> comparable = new ArrayList<>();
        for (Column a : left) {
            for (Column b : right) {
                (a.type.equals(b.type) ? same : compatible.test(a, b) ? comparable : new ArrayList<Column[]>()).add(new Column[] { a, b });
            }
        }
        if (!same.isEmpty() && (comparable.isEmpty() || pick(4) > 0)) {
            return Randomly.fromList(same);
        } else if (!comparable.isEmpty()) {
            return Randomly.fromList(comparable);
        } else if (!any) {
            throw new IgnoreMeException("NO_JOINABLE_KEY");
        }
        return new Column[] { Randomly.fromList(left), Randomly.fromList(right) };
    }

    @FunctionalInterface
    public interface Reader {
        void read(ResultSet row) throws SQLException;
    }

    /** The forced rule if it is supported, else a random supported one; the statistics note which. */
    public static int rule(int forced, int[] supported, SRSProStatistics.Attempt attempt) {
        if (forced != -1 && Arrays.stream(supported).noneMatch(rule -> rule == forced)) {
            throw new IllegalArgumentException("Unsupported SRSPro rule ID: " + forced);
        }
        int rule = forced != -1 ? forced : supported[pick(supported.length)];
        if (attempt != null) {
            attempt.rule(rule);
        }
        return rule;
    }

    /** Hands every row of a query to the reader. */
    public static void query(SQLGlobalState<?, ?> state, String sql, Reader reader) throws SQLException {
        try (Statement statement = state.getConnection().createStatement(); ResultSet result = statement.executeQuery(sql)) {
            while (result.next()) {
                reader.read(result);
            }
        }
    }

    /** Runs scratch statements, recording each in the reproduction log; false when the DBMS rejects one with an expected error. */
    public static boolean ddl(SQLGlobalState<?, ?> state, ExpectedErrors expected, String... statements) throws SQLException {
        for (String sql : statements) {
            state.getState().logStatement(sql);
            if (!new SQLQueryAdapter(sql, expected, true).execute(state)) {
                return false;
            }
        }
        return true;
    }

    /** Keeps up to 16 distinct observed literals per column for data-aware predicates. */
    public static void remember(Map<String, List<String>> observed, Column column, String literal) {
        List<String> values = observed.computeIfAbsent(column.key(), key -> new ArrayList<>());
        if (!values.contains(literal) && values.size() < 16) {
            values.add(literal);
        }
    }

    /** A random AND/OR tree over {@code atoms} atomic predicates; one node in ten is negated. */
    public static String tree(int atoms, Supplier<String> atom) {
        int cut = atoms == 1 ? 0 : 1 + pick(atoms - 1);
        String sql = atoms == 1 ? atom.get() : Randomly.getBoolean() ? and(tree(cut, atom), tree(atoms - cut, atom)) : or(tree(cut, atom), tree(atoms - cut, atom));
        return pick(10) == 0 ? not(sql) : sql;
    }

    @FunctionalInterface
    public interface Executor {
        List<List<String>> rows(String role, String query) throws SQLException;
    }

    /** The results of the queries of one side, each under its numbered role. */
    public static List<List<List<String>>> run(String role, List<String> queries, Executor executor) throws SQLException {
        List<List<List<String>>> rows = new ArrayList<>();
        for (String query : queries) {
            rows.add(executor.rows(role + rows.size(), query));
        }
        return rows;
    }

    /** Rewrites a predicate over source columns to the columns alias.f0.. of a query with the given output. */
    public static String onOutput(String sql, List<Column> out, String alias, Function<Column, String> name, String quotes, boolean backslashEscapes) {
        for (int i = 0; i < out.size(); ++i) {
            if (out.get(i) != null) {
                sql = rebind(sql, name.apply(out.get(i)), alias + ".f" + i, quotes, backslashEscapes);
            }
        }
        return sql;
    }

    /** Runs a query and returns its canonical rows; an expected error skips the check, and the statistics get the row count and the time. */
    public static List<List<String>> fetch(String sql, ExpectedErrors errors, SQLGlobalState<?, ?> state, int maxRows, SRSProStatistics.Attempt attempt, String role) throws SQLException {
        long started = System.nanoTime();
        List<List<String>> rows;
        try {
            rows = ComparatorHelper.getResultSetAllColumnAsStringExact(sql, errors, state, true, maxRows);
        } catch (IgnoreMeException skipped) {
            throw skipped.getMessage() == null ? new IgnoreMeException("EXPECTED_QUERY_ERROR") : skipped;
        }
        if (attempt != null) {
            attempt.query(role, rows.size(), System.nanoTime() - started);
        }
        return rows;
    }

    /** Replaces {@code target} wherever it is a whole identifier outside string literals delimited by {@code quotes}. */
    public static String rebind(String sql, String target, String replacement, String quotes, boolean backslashEscapes) {
        StringBuilder result = new StringBuilder(sql.length());
        char open = 0;
        for (int i = 0; i < sql.length(); ++i) {
            char current = sql.charAt(i);
            if (open != 0) {
                result.append(current);
                if (current == '\\' && backslashEscapes && i + 1 < sql.length()) {
                    result.append(sql.charAt(++i));
                } else if (current == open && i + 1 < sql.length() && sql.charAt(i + 1) == open) {
                    result.append(sql.charAt(++i));
                } else if (current == open) {
                    open = 0;
                }
            } else if (quotes.indexOf(current) >= 0) {
                open = current;
                result.append(current);
            } else if (sql.startsWith(target, i) && (i == 0 || !isIdentifierPart(sql.charAt(i - 1)))
                    && (i + target.length() == sql.length() || !isIdentifierPart(sql.charAt(i + target.length())))) {
                result.append(replacement);
                i += target.length() - 1;
            } else {
                result.append(current);
            }
        }
        return result.toString();
    }

    private static boolean isIdentifierPart(char value) {
        return Character.isLetterOrDigit(value) || value == '_' || value == '$';
    }

    /** False when the predicate calls a function whose value changes between two evaluations. */
    public static boolean isRepeatable(String sql) {
        return !sql.toUpperCase(Locale.ROOT).matches("(?s).*(^|[^A-Z_])(RAND|RANDOM|UUID|GEN_RANDOM_UUID|NOW|CLOCK_TIMESTAMP"
                + "|STATEMENT_TIMESTAMP|TRANSACTION_TIMESTAMP|CURRENT_TIMESTAMP|CURRENT_TIME|CURRENT_DATE|SYSDATE|SETSEED"
                + "|CONNECTION_ID|LAST_INSERT_ID|SLEEP|BENCHMARK|NEXTVAL|TXID_CURRENT)([^A-Z_]|$).*");
    }

    /**
     * Picks the {@code arity} candidates whose sampled truth values (1 TRUE, 0 FALSE, 2 UNKNOWN) populate the most
     * parts: a passing row for one predicate, overlap and both differences for two, both branches for three.
     */
    public static int[] best(List<byte[]> rows, int width, int arity) {
        long bestScore = Long.MIN_VALUE;
        int[] best = null;
        int[] ids = new int[arity];
        int combinations = (int) Math.pow(width, arity);
        for (int code = 0; code < combinations; ++code) {
            boolean distinct = true;
            for (int i = 0, rest = code; i < arity; ++i, rest /= width) {
                ids[i] = rest % width;
                for (int j = 0; j < i; ++j) {
                    distinct &= ids[j] != ids[i];
                }
            }
            if (!distinct) {
                continue;
            }
            long score = score(rows, ids);
            if (score > bestScore || score == bestScore && Randomly.getBoolean()) {
                bestScore = score;
                best = ids.clone();
            }
        }
        return best;
    }

    private static long score(List<byte[]> rows, int[] ids) {
        int a = 0;
        int b = 0;
        int c = 0;
        int overlap = 0;
        int union = 0;
        boolean unknown = false;
        for (byte[] row : rows) {
            for (int id : ids) {
                unknown |= row[id] == 2;
            }
            boolean p = row[ids[0]] == 1;
            if (ids.length == 1) {
                a += bit(p);
            } else if (ids.length == 2) {
                boolean q = row[ids[1]] == 1;
                a += bit(p && q);
                b += bit(p && !q);
                c += bit(!p && q);
            } else {
                boolean pq = p && row[ids[1]] == 1;
                boolean pr = p && row[ids[2]] == 1;
                a += bit(pq);
                b += bit(pr);
                overlap += bit(pq && pr);
                union += bit(pq || pr);
                c += bit(pq != pr);
            }
        }
        if (ids.length == 1) {
            return 10000L * bit(a > 0) + 1000L * bit(a > 0 && a < rows.size()) + bit(unknown);
        }
        if (ids.length == 2) {
            return 10000L * bit(a > 0) + 1000L * bit(a > 0 && a < rows.size()) + 100L * (bit(b > 0) + bit(c > 0)) + bit(unknown);
        }
        return 10000L * (bit(a > 0) + bit(b > 0)) + 1000L * bit(overlap > 0) + 100L * bit(union > 0 && union < rows.size())
                + 10L * bit(c > 0) + bit(unknown);
    }

    private static int bit(boolean value) {
        return value ? 1 : 0;
    }

    /**
     * Row results: compares the rows of the left queries with those of the right queries as the check requires. Zero
     * signs compare equal, except in a disjointness check: a predicate can tell -0 from 0, so each side may hold one.
     */
    public static void verify(Check check, List<List<List<String>>> left, List<List<List<String>>> right, String leftQueries, String rightQueries, SQLGlobalState<?, ?> state) {
        if (check != Check.DISJOINT) {
            left = unsigned(left);
            right = unsigned(right);
        }
        switch (check) {
        case BAG:
            ComparatorHelper.assumeTwoResultSetsAreExactlyEqual(flatten(left), flatten(right), leftQueries, rightQueries, state);
            break;
        case SET:
            ComparatorHelper.assumeTwoResultSetsAreExactlyEqual(new ArrayList<>(new HashSet<>(flatten(left))), new ArrayList<>(new HashSet<>(flatten(right))), leftQueries, rightQueries, state);
            break;
        case SEQUENCE:
            ComparatorHelper.assumeResultSequencesAreExactlyEqual(left.get(0), right.get(0), leftQueries, rightQueries, state);
            break;
        case INTERSECTION:
            ComparatorHelper.assumeBagIntersectionRelation(left.get(0), right.get(0), right.get(1), leftQueries, rightQueries, rightQueries, state);
            break;
        default:
            Set<List<String>> common = new HashSet<>(left.get(0));
            common.retainAll(new HashSet<>(right.get(0)));
            ComparatorHelper.assumeResultSetIsEmpty(new ArrayList<>(common), leftQueries + " <> " + rightQueries, state);
        }
    }

    /** Value results: per key, the combined aggregates of the left queries equal those of the right ones, and the key sets agree. */
    public static void verifyValues(List<List<List<String>>> left, List<List<List<String>>> right, int keys, String kinds, String leftQueries, String rightQueries, SQLGlobalState<?, ?> state) {
        String difference = valueDifference(unsigned(left), unsigned(right), keys, kinds);
        if (difference != null) {
            ComparatorHelper.failStrictRelation("GROUP_VALUES", difference, state, leftQueries, rightQueries);
        }
    }

    private static List<List<List<String>>> unsigned(List<List<List<String>>> results) {
        return results.stream().map(rows -> rows.stream().map(row -> row.stream().map(value -> "N:-0".equals(value) ? "N:0" : value).collect(Collectors.toList()))
                .collect(Collectors.toList())).collect(Collectors.toList());
    }

    /** False when an output column has a signed zero: rows that a set operation merges can then differ for a predicate. */
    public static boolean signless(List<Column> out) {
        return out.stream().noneMatch(column -> column != null && Arrays.asList("FLOAT", "DOUBLE", "REAL", "FLOATING").contains(column.type));
    }

    private static List<List<String>> flatten(List<List<List<String>>> results) {
        List<List<String>> all = new ArrayList<>();
        results.forEach(all::addAll);
        return all;
    }

    /**
     * Aggregate-level union: every result holds {@code keys} key columns followed by one value per character of
     * {@code kinds} ('+' COUNT or SUM, '<' MIN, '>' MAX). Combines the results of each side per key and requires
     * equal key sets and equal values; returns the difference or null.
     */
    static String valueDifference(List<List<List<String>>> left, List<List<List<String>>> right, int keys, String kinds) {
        Map<List<String>, BigDecimal[]> l = combine(left, keys, kinds);
        Map<List<String>, BigDecimal[]> r = combine(right, keys, kinds);
        Set<List<String>> all = new HashSet<>(l.keySet());
        all.addAll(r.keySet());
        for (List<String> key : all) {
            BigDecimal[] a = l.get(key);
            BigDecimal[] b = r.get(key);
            for (int i = 0; a == null || b == null || i < a.length; ++i) {
                if (a == null || b == null || (a[i] == null ? b[i] != null : b[i] == null || a[i].compareTo(b[i]) != 0)) {
                    return "key=" + key + ", left=" + java.util.Arrays.toString(a) + ", right=" + java.util.Arrays.toString(b);
                }
            }
        }
        return null;
    }

    private static Map<List<String>, BigDecimal[]> combine(List<List<List<String>>> results, int keys, String kinds) {
        Map<List<String>, BigDecimal[]> combined = new HashMap<>();
        for (List<List<String>> result : results) {
            for (List<String> row : result) {
                BigDecimal[] values = combined.computeIfAbsent(new ArrayList<>(row.subList(0, keys)), k -> new BigDecimal[kinds.length()]);
                for (int i = 0; i < kinds.length(); ++i) {
                    String text = row.get(keys + i);
                    if (text == null) {
                        continue;
                    }
                    BigDecimal value;
                    try {
                        value = new BigDecimal(text.startsWith("N:") ? text.substring(2) : text);
                    } catch (NumberFormatException nonFinite) {
                        throw new IgnoreMeException("NON_FINITE_AGGREGATE");
                    }
                    char kind = kinds.charAt(i);
                    values[i] = values[i] == null ? value : kind == '+' ? values[i].add(value) : kind == '<' ? values[i].min(value) : values[i].max(value);
                }
            }
        }
        return combined;
    }

    public static String and(String first, String second) {
        return "(" + first + ") AND (" + second + ")";
    }

    public static String or(String first, String second) {
        return "(" + first + ") OR (" + second + ")";
    }

    public static String not(String predicate) {
        return "NOT (" + predicate + ")";
    }

    public static String is(String predicate, String truth) {
        return "(" + predicate + ") IS " + truth;
    }

    @SafeVarargs
    public static <T> List<T> list(T... elements) {
        return new ArrayList<>(Arrays.asList(elements));
    }

    public static <T> List<T> concat(List<T> first, List<T> second) {
        List<T> all = new ArrayList<>(first);
        all.addAll(second);
        return all;
    }

    public static int pick(int bound) {
        return (int) Randomly.getNotCachedInteger(0, bound);
    }

    public static boolean chance(int percent) {
        return pick(100) < percent;
    }
}
