package sqlancer.mysql.oracle;

import java.sql.Statement;
import java.util.Collections;
import static sqlancer.common.oracle.SRSProSupport.concat;
import static sqlancer.common.oracle.SRSProSupport.chance;
import static sqlancer.common.oracle.SRSProSupport.list;
import static sqlancer.common.oracle.SRSProSupport.not;
import static sqlancer.common.oracle.SRSProSupport.pick;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.sql.SQLTimeoutException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import sqlancer.ComparatorHelper;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.SRSProCore;
import sqlancer.common.oracle.SRSProSupport;
import sqlancer.common.oracle.SRSProSupport.Check;
import sqlancer.common.oracle.SRSProSupport.Column;
import sqlancer.common.oracle.SRSProSupport.Form;
import sqlancer.common.oracle.SRSProSupport.Table;
import sqlancer.mysql.MySQLBugs;
import sqlancer.mysql.MySQLErrors;
import sqlancer.mysql.MySQLGlobalState;
import sqlancer.mysql.MySQLOptions;
import sqlancer.mysql.MySQLSchema.MySQLColumn;
import sqlancer.mysql.MySQLSchema.MySQLTable;
import sqlancer.mysql.MySQLVisitor;
import sqlancer.mysql.ast.MySQLConstant;
import sqlancer.mysql.gen.MySQLExpressionGenerator;

/**
 * SRSPro oracle for MySQL (8.0.31 or later) on the shared core {@link SRSProCore}. By default it draws the rules that found bugs in
 * MySQL: 1 (P1-P26), 4 (P30-P32), 6 (P35-P38, P42), 8 (J1-J4), 10 (J7-J9), 12 (J13), 13 (J14) and 14 (J15) from the
 * core, and 19 (U8-U10) and 21 (A5, A6) below. The dialect: STRAIGHT_JOIN and optimizer hints, &lt;=&gt;, collation
 * keys (HEX(WEIGHT_STRING)) for merged results, FLOAT reported as DOUBLE, ZEROFILL columns marked lossy, and the
 * switches of MySQLBugs that skip known bugs.
 * The other inventory rules it supports are registered as spares, which run only when forced with --srs-rule.
 */
public class MySQLSRSProOracle extends SRSProCore<MySQLGlobalState> {
    private static final String[] HINTS = { "NO_MERGE(s)", "MERGE(s)", "BNL(l, r)", "NO_BNL(l, r)", "NO_ICP(l)", "MRR(l)", "NO_RANGE_OPTIMIZATION(l)", "JOIN_ORDER(r, l)",
            "JOIN_FIXED_ORDER()", "SEMIJOIN(MATERIALIZATION)", "SEMIJOIN(FIRSTMATCH)", "SEMIJOIN(LOOSESCAN)", "SEMIJOIN(DUPSWEEDOUT)", "NO_SEMIJOIN()", "INDEX_MERGE(l)", "NO_INDEX_MERGE(l)",
            "SKIP_SCAN(l)", "NO_SKIP_SCAN(l)", "NO_DERIVED_CONDITION_PUSHDOWN(s)", "SET_VAR(optimizer_switch='derived_merge=off')", "SET_VAR(optimizer_switch='materialization=off')",
            "SET_VAR(optimizer_switch='semijoin=off')", "SET_VAR(optimizer_switch='subquery_to_derived=on')", "SET_VAR(optimizer_switch='block_nested_loop=off')",
            "SET_VAR(optimizer_switch='batched_key_access=on,mrr_cost_based=off')", "SET_VAR(optimizer_switch='condition_fanout_filter=off')",
            "SET_VAR(optimizer_switch='prefer_ordering_index=off')", "SET_VAR(optimizer_switch='hash_set_operations=off')", "SET_VAR(big_tables=1)" };

    private final MySQLOptions options;
    private final Map<String, Set<String>> zerofill = new HashMap<>();
    private final Map<String, MySQLSRSProResultComparator.ResultMetadata> metadata = new HashMap<>();

    public MySQLSRSProOracle(MySQLGlobalState state) {
        super(state, state.getDbmsSpecificOptions().getSRSProStatistics(), "MySQL");
        this.options = state.getDbmsSpecificOptions();
        MySQLErrors.addExpressionErrors(this.errors);
        this.errors.addAll(Arrays.asList("Out of sort memory", "Truncated incorrect", "Data truncation", "Incorrect DECIMAL value", "Query execution was interrupted", "Invalid JSON text", "Cannot convert string",
                "Statement requires a transform of a subquery"));
        rule(1, this::filterForms);
        rule(4, this::filterPartition);
        rule(6, this::filterAcrossJoins);
        rule(8, this::joinCommutation);
        rule(10, this::semiJoinForms);
        rule(12, this::outerJoinIntersection);
        rule(13, this::semiAntiDisjointness);
        rule(14, this::semiAntiPartition);
        rule(19, this::setOperationPartition);
        rule(21, this::aggregateAcrossJoin);
        spare(2, this::filterIntersection);
        spare(3, this::filterDisjointness);
        spare(5, this::filterAcrossSetOperations);
        spare(7, this::filterAcrossGrouping);
        spare(9, this::joinForms);
        spare(11, this::outerJoinSimplification);
        spare(15, this::outerJoinDecomposition);
        spare(16, this::joinReassociation);
        spare(17, this::setOperationForms);
        spare(18, this::setOperationAsJoin);
        spare(20, this::aggregateForms);
        spare(22, this::distinctAcrossJoinAndUnion);
        spare(23, this::limitForms);
        spare(24, this::prefixRelations);
        spare(25, this::projectionCascade);
    }

    @Override
    protected int forcedRule() {
        return this.options.getSRSRule();
    }

    @Override
    protected int rawPredicateProbability() {
        return this.options.getSRSPredicateRawProbability();
    }

    @Override
    protected void drawInputs() throws SQLException {
        List<MySQLTable> tables = this.state.getSchema().getDatabaseTables();
        if (tables.size() < 2) {
            throw new IgnoreMeException("FEWER_THAN_TWO_TABLES");
        }
        List<MySQLTable> picked = Randomly.nonEmptySubset(tables, 2);
        this.left = input(picked.get(0), "l");
        this.right = input(picked.get(1), "r");
        this.extra = input(Randomly.fromList(tables), "z");
    }

    @Override
    protected void newSchema() {
        this.zerofill.clear();
    }

    @Override
    protected void newCheck() {
        this.metadata.clear();
    }

    @Override
    protected List<String> innerJoins() {
        return list("INNER JOIN", "INNER JOIN", "JOIN", "CROSS JOIN", "STRAIGHT_JOIN");
    }

    @Override
    protected boolean straightJoin() {
        return true;
    }

    @Override
    protected String nullSafe() {
        return "<=>";
    }

    @Override
    protected String quotes() {
        return "'\"";
    }

    @Override
    protected boolean backslashEscapes() {
        return true;
    }

    /** The grouping keys of rule 1 are written as columns, without the FLOAT conversion of value(). */
    @Override
    protected String rawCols(List<Column> columns) {
        return IntStream.range(0, columns.size()).mapToObj(i -> col(columns.get(i)) + " AS f" + i).collect(Collectors.joining(", "));
    }

    @Override
    protected Column keyOut(Column k) {
        return null;
    }

    /** A binary tiebreak, because the collation orders ≡-equal strings arbitrarily. */
    @Override
    protected String tiebreak(int width) {
        return ", " + IntStream.range(0, width).mapToObj(i -> "CAST(o.f" + i + " AS BINARY)").collect(Collectors.joining(", "));
    }

    /** While MySQL bug 117945 is open, INTERSECT and EXCEPT are kept away from columns with a signed zero. */
    @Override
    protected boolean chain(String family, List<Column> synthesized) {
        return !MySQLBugs.bug117945 || SRSProSupport.signless(synthesized) || !family.matches("(?s).*\\b(INTERSECT|EXCEPT)\\b.*");
    }

    @Override
    protected boolean semiJoinStep(String family) {
        return !MySQLBugs.weedoutOverBagSetOperation || !family.matches("(?s).*\\b(INTERSECT|EXCEPT) ALL\\b.*");
    }

    @Override
    protected boolean countDistinctStep() {
        return !MySQLBugs.countDistinctOfNullSubquery;
    }

    @Override
    protected boolean reconstructIntersection(List<Column> rows) {
        return !MySQLBugs.bug117945 || SRSProSupport.signless(rows);
    }

    /**
     * Two merged results that differ are compared again under the collation of their columns, and a set operation
     * that returns a zero of either sign is skipped while MySQL bug 117945 is open.
     */
    @Override
    protected void mismatch(Check check, List<String> left, List<String> right, List<List<List<String>>> l, List<List<List<String>>> r, AssertionError mismatch) throws SQLException {
        String a = left.get(0);
        String b = right.get(0);
        if (check == Check.BAG && left.size() == 1 && right.size() == 1 && MySQLSRSProResultComparator.isRepresentativeCandidate(a, b) && MySQLSRSProResultComparator
                .frozenResultsEqualUnderMySQLCollation(l.get(0), r.get(0), this.metadata.get(a), this.metadata.get(b), MySQLSRSProResultComparator.Kind.BAG, this.state)) {
            return;
        }
        boolean zero = Stream.concat(l.stream(), r.stream()).flatMap(List::stream).flatMap(List::stream).anyMatch("N:0"::equals);
        if (MySQLBugs.bug117945 && zero && (shown(left) + shown(right)).matches("(?s).*\\b(INTERSECT|EXCEPT)\\b.*")) {
            throw new IgnoreMeException("KNOWN_SIGNED_ZERO_SET_OPERATION");
        }
        throw mismatch;
    }

    /** One atomic predicate over the scope; safe atoms compare by collation only, so they never separate ≡-equal values. */
    @Override
    protected String atom(List<Column> scope, boolean safe) {
        Column a = Randomly.fromList(scope);
        String c = col(a);
        List<Column> peers = scope.stream().filter(b -> b != a && compatible(a, b)).collect(Collectors.toList());
        List<Column> across = peers.stream().filter(b -> b.table != a.table).collect(Collectors.toList());
        String v = peers.isEmpty() || Randomly.getBoolean() ? literal(a, false) : col(Randomly.fromList(across.isEmpty() ? peers : across));
        String op = Randomly.fromOptions("=", "!=", "<>", "<", "<=", ">", ">=", "<=>");
        switch (pick(14)) {
        case 0:
            return c + (Randomly.getBoolean() ? " IS NULL" : " IS NOT NULL");
        case 1:
            return c + (Randomly.getBoolean() ? " IN (" : " NOT IN (") + literal(a, false) + ", " + v + ")";
        case 2:
            if (isText(a) && !safe) {
                return c + (Randomly.getBoolean() ? " LIKE " : " NOT LIKE ") + Randomly.fromOptions(literal(a, false), "'%a%'", "'a%'", "'% '", "'_'");
            }
            break;
        case 3:
            String low = literal(a, false);
            String high = literal(a, false);
            String[] bounds = isNumeric(a) ? orderNumericBetweenBounds(low, high, pick(10) < 3) : new String[] { low, high };
            return c + (Randomly.getBoolean() ? " BETWEEN " : " NOT BETWEEN ") + bounds[0] + " AND " + bounds[1];
        case 4:
            if (!isText(a)) {
                return c + " IS " + Randomly.fromOptions("TRUE", "FALSE");
            }
            break;
        case 5:
            String same = c + " <=> " + (pick(3) == 0 ? "NULL" : v);
            return Randomly.getBoolean() ? same : not(same);
        case 6:
            return "COALESCE(" + c + ", " + c + ") " + op + " " + v;
        case 7:
            if (isNumeric(a)) {
                return Randomly.fromOptions("ABS(" + c + ")", "COALESCE(" + c + ", 0)") + " " + op + " " + v;
            } else if (isText(a) && !safe) {
                return Randomly.getBoolean() ? "CHAR_LENGTH(" + c + ") " + op + " " + pick(9) : "COALESCE(" + c + ", '') " + op + " " + v;
            }
            break;
        case 8:
            List<Column> others = scope.stream().filter(b -> b.table != a.table).collect(Collectors.toList());
            if (!safe && !others.isEmpty()) {
                return "CAST(" + c + " AS CHAR) " + op + " CAST(" + col(Randomly.fromList(others)) + " AS CHAR)";
            }
            break;
        case 9:
            if (pick(4) == 0) {
                return Randomly.fromOptions("TRUE", "FALSE");
            }
            break;
        default:
        }
        return c + " " + op + " " + v;
    }

    /** A predicate over the scope: an expression of MySQL's own generator, or a tree of one to four atoms. */
    @Override
    protected String predicate(List<Column> scope) {
        if (chance(this.options.getSRSRecursivePredicateProbability()) && scope.stream().noneMatch(c -> c.table == this.extra)) {
            List<MySQLColumn> columns = scope.stream().map(c -> (MySQLColumn) c.raw).collect(Collectors.toList());
            try {
                String sql = MySQLVisitor.asString(new MySQLExpressionGenerator(this.state).setColumns(columns).generateExpression());
                for (Column column : scope) {
                    sql = rebind(sql, column.raw.getFullQualifiedName(), col(column));
                }
                if (!sql.isEmpty() && SRSProSupport.isRepeatable(sql)) {
                    return sql;
                }
            } catch (IgnoreMeException rejected) {
                // the generator gave up on this expression; use a template tree instead
            }
        }
        int percentile = pick(100);
        return tree(scope, percentile < 60 ? 1 : percentile < 85 ? 2 : percentile < 95 ? 3 : 4, false);
    }

    /** A literal for comparisons with the column: an observed value or a boundary value; exact keeps the column's type. */
    @Override
    protected String literal(Column column, boolean exact) {
        List<String> seen = this.observed.get(column.key());
        if (seen != null && !seen.isEmpty() && chance(this.options.getSRSObservedLiteralProbability())) {
            return Randomly.fromList(seen);
        }
        if (isBoolean(column)) {
            return Randomly.fromOptions("TRUE", "FALSE");
        }
        if (isText(column)) {
            return Randomly.fromOptions("''", "' '", "'a'", "'A'", "'0'", "'%'", "'_'", "'a '", "'00'", "'-0'", "'" + "abcXYZ019 ".substring(pick(5), 5 + pick(6)) + "'");
        }
        String small = String.valueOf(pick(201) - 100);
        return exact && isInteger(column) ? Randomly.fromOptions("-1", "0", "1", "2", "2147483647", "-2147483648", small)
                : Randomly.fromOptions("-1", "-0.5", "-0.0", "0", "0.0", "0.5", "1", "2", "2147483647", "-2147483648", "2147483647.5", "1e10", small, String.valueOf(2147483547L + pick(200)));
    }

    /** Truth values (1 TRUE, 0 FALSE, 2 UNKNOWN) of the candidates on a sample; null on an expected error, empty on a timeout. */
    @Override
    protected List<byte[]> probe(List<String> candidates, String from, String where) throws SQLException {
        return SRSProSupport.probe(this.state, candidates, from + (where == null ? "" : " WHERE " + where) + " LIMIT " + SAMPLE_ROWS, this.options.getSRSPredicateProbeTimeoutSeconds(), this.errors, error -> error instanceof SQLTimeoutException);
    }

    /**
     * Runs one query of a family and returns its canonical rows; a result is reused
     * within a check. One query in ten carries an optimizer hint, a physical form of the same query.
     */
    @Override
    protected List<List<String>> execute(String role, String query) throws SQLException {
        List<List<String>> rows = this.results.get(query);
        if (rows != null) {
            return rows;
        }
        String sql = chance(10) && query.startsWith("SELECT ") ? "SELECT /*+ " + Randomly.fromOptions(HINTS) + " */ " + query.substring(7) : query;
        long started = System.nanoTime();
        this.executed.put(query, sql);
        try {
            rows = ComparatorHelper.getResultSetAllColumnAsStringExact(label(role, sql), this.errors, this.state, true,
                    columns -> this.metadata.put(query, MySQLSRSProResultComparator.captureMetadata(columns)), MAX_ROWS);
        } catch (IgnoreMeException skipped) {
            throw skipped.getMessage() == null ? new IgnoreMeException("EXPECTED_QUERY_ERROR") : skipped;
        }
        if (this.attempt != null) {
            this.attempt.query(role, rows.size(), System.nanoTime() - started);
        }
        this.results.put(query, rows);
        return rows;
    }

    @Override
    protected String quote(String identifier) {
        return "`" + identifier.replace("`", "``") + "`";
    }

    @Override
    protected boolean isInteger(Column column) {
        return column != null && column.type.equals("INT");
    }

    @Override
    protected boolean isNumeric(Column column) {
        return !column.type.equals("VARCHAR");
    }

    @Override
    protected boolean isText(Column column) {
        return column.type.equals("VARCHAR");
    }

    @Override
    protected boolean compatible(Column first, Column second) {
        return isNumeric(first) == isNumeric(second) && isText(first) == isText(second);
    }

    /** A column as a result value; FLOAT is reported as DOUBLE (keeping its sign) because MySQL prints a FLOAT column with six digits but its aggregates exactly. */
    @Override
    protected String value(Column column) {
        return col(column) + (column.type.equals("FLOAT") ? " * 1E0" : "");
    }

    /** The collation key of a text value, so that ≡-equal values (case, accents) have the same key; FLOAT is reported as DOUBLE. */
    @Override
    protected String key(String expression, Column column) {
        return column == null ? expression : isText(column) ? "HEX(WEIGHT_STRING(" + expression + "))" : column.type.equals("FLOAT") ? "(" + expression + " * 1E0)" : expression;
    }

    /** Reports the columns f0.. of a merged result by collation key (comparison modulo ≡). */
    @Override
    protected String keyed(String query, List<Column> out) {
        return "SELECT " + IntStream.range(0, out.size()).mapToObj(i -> key("d.f" + i, out.get(i)) + " AS f" + i).collect(Collectors.joining(", ")) + " FROM (" + query + ") d";
    }

    @Override
    protected List<Column> keyless(List<Column> out) {
        return out.stream().map(c -> c == null || isText(c) ? null : c).collect(Collectors.toList());
    }

    @Override
    protected boolean faithful(List<Column> out) {
        return SRSProSupport.signless(out) && out.stream().noneMatch(c -> c != null && isText(c));
    }

    /** The columns that a predicate may read above a projection: not FLOAT or ZEROFILL, whose text changes there. */
    @Override
    protected List<Column> stable(List<Column> scope) {
        List<Column> stable = scope.stream().filter(c -> !c.lossy).collect(Collectors.toList());
        if (stable.isEmpty()) {
            throw new IgnoreMeException("NO_STABLE_COLUMN");
        }
        return stable;
    }

    @Override
    protected String site() {
        return Randomly.fromOptions("WHERE", "ON", "HAVING", "OUTER");
    }

    /** The number of rows on which p is TRUE, in one of MySQL's three spellings. */
    @Override
    protected String conditionalCount(String p) {
        return Randomly.fromOptions("COUNT(CASE WHEN " + p + " THEN 1 END)", "SUM(CASE WHEN " + p + " THEN 1 ELSE 0 END)", "COUNT(IF(" + p + ", 1, NULL))");
    }

    @Override
    protected long rows(Table table) {
        return Math.max(1L, ((MySQLTable) table.raw).getNrRows(this.state));
    }

    /**
     * Rule 19, set-operation partition (U8-U10).
     * U8: (A EXCEPT B) INTERSECT B is empty
     * U9: A = (A EXCEPT ALL B) UNION ALL (A INTERSECT ALL B)
     * U10: (A UNION B) UNION ALL (A INTERSECT B) = (SELECT DISTINCT * FROM A) UNION ALL (SELECT DISTINCT * FROM B)
     */
    private void setOperationPartition() throws SQLException {
        String[] ab = new String[2];
        List<Column> out = setInputs(ab);
        List<Column> keys = keyless(out);
        String a = ab[0];
        String b = ab[1];
        switch (pick(3)) {
        case 0:
            relate("U8", Form.DISJOINT, keys, list(keyed(setOp(a, "EXCEPT", b), out)), list(keyed(b, out)));
            break;
        case 1:
            relate("U9", Form.UNION, keys, list(keyed(a, out)), list(keyed(setOp(a, "EXCEPT ALL", b), out), keyed(setOp(a, "INTERSECT ALL", b), out)));
            break;
        default:
            relate("U10", Form.UNION, keys, list(keyed(setOp(a, "UNION", b), out), keyed(setOp(a, "INTERSECT", b), out)),
                    list(keyed("SELECT DISTINCT * FROM (" + a + ") a", out), keyed("SELECT DISTINCT * FROM (" + b + ") b", out)));
        }
    }

    /** Two union-compatible inputs with their columns: X under two filters, or X LEFT JOIN Y and X RIGHT JOIN Y on one θ. */
    private List<Column> setInputs(String[] ab) throws SQLException {
        if (pick(4) == 0) {
            String theta = theta();
            ab[0] = "SELECT " + cols(both()) + join("LEFT", theta);
            ab[1] = "SELECT " + cols(both()) + join("RIGHT", theta);
            return both();
        }
        List<String> qr = choose(this.left.columns, 2, from(this.left), null);
        ab[0] = filter(null, qr.get(0), "WHERE");
        ab[1] = filter(null, qr.get(1), "WHERE");
        return this.left.columns;
    }

    /**
     * Rule 21, aggregate across join (A5, A6); L(k, v) from X, R(k) from Y, ~ is = or <=>. Keys of one type are
     * compared as they are, other keys by the collation key of their text, so that a row of L matches one group of R.
     * A5: SELECT L.k, L.v, (SELECT COUNT(*) FROM R WHERE R.k ~ L.k) FROM L
     *     = SELECT L.k, L.v, COALESCE(a.n, 0) FROM L LEFT JOIN (SELECT k, COUNT(*) n FROM R GROUP BY k) a ON L.k ~ a.k
     *     = SELECT L.k, L.v, a.n FROM L LEFT JOIN LATERAL (SELECT COUNT(*) n FROM R WHERE R.k ~ L.k) a ON TRUE
     * A6: SELECT L.k, COUNT(*) FROM L LEFT JOIN R ON L.k ~ R.k GROUP BY L.k
     *     = SELECT L.k, SUM(COALESCE(a.n, 1)) FROM L LEFT JOIN (SELECT k, COUNT(*) n FROM R GROUP BY k) a ON L.k ~ a.k GROUP BY L.k
     */
    private void aggregateAcrossJoin() throws SQLException {
        Column[] pair = keyPair(true);
        Column v = Randomly.fromList(this.left.columns);
        boolean bucket = isInteger(pair[0]) && isInteger(pair[1]) && pick(4) == 0;
        Column key = bucket || !pair[0].type.equals(pair[1].type) || isText(pair[0]) ? null : pair[0];
        String l = " FROM (" + keyValue(this.left, pair[0], v, bucket, key == null && !bucket) + ") l";
        String right = keyValue(this.right, pair[1], pair[1], bucket, key == null && !bucket);
        String r = "(" + (pick(4) == 0 ? "SELECT t.k FROM (" + right + ") t WHERE FALSE" : right) + ")";
        String eq = Randomly.fromOptions(" = ", " <=> ");
        String counts = " LEFT JOIN (SELECT r0.k, COUNT(*) AS n FROM " + r + " r0 GROUP BY r0.k) a ON l.k" + eq + "a.k";
        if (Randomly.getBoolean()) {
            List<Column> out = Arrays.asList(key, v, null);
            equal("A5", out, "SELECT l.k AS f0, l.v AS f1, (SELECT COUNT(*) FROM " + r + " r WHERE r.k" + eq + "l.k) AS f2" + l,
                    "SELECT l.k AS f0, l.v AS f1, COALESCE(a.n, 0) AS f2" + l + counts,
                    "SELECT l.k AS f0, l.v AS f1, a.n AS f2" + l + " LEFT JOIN LATERAL (SELECT COUNT(*) AS n FROM " + r + " r WHERE r.k" + eq + "l.k) a ON TRUE");
        } else {
            List<Column> out = Arrays.asList(key, null);
            equal("A6", out, keyed("SELECT l.k AS f0, COUNT(*) AS f1" + l + " LEFT JOIN " + r + " r ON l.k" + eq + "r.k GROUP BY l.k", out),
                    keyed("SELECT l.k AS f0, SUM(COALESCE(a.n, 1)) AS f1" + l + counts + " GROUP BY l.k", out));
        }
    }

    /** Input T(k, v) of the aggregate rules: key (as it is, bucketed, or as a collation key) and value of a table, optionally all-NULL, filtered and duplicated. */
    private String keyValue(Table table, Column k, Column v, boolean bucket, boolean collationKey) {
        String key = bucket ? "CASE WHEN " + col(k) + " IS NULL THEN NULL ELSE " + col(k) + " % 3 END" : collationKey ? "HEX(WEIGHT_STRING(CAST(" + col(k) + " AS CHAR)))" : col(k);
        String value = pick(5) == 0 ? "CAST(NULL AS SIGNED)" : col(v);
        int filter = pick(4);
        String base = "SELECT " + key + " AS k, " + value + " AS v" + from(table) + (filter == 0 ? " WHERE " + col(k) + " IS NOT NULL" : filter == 1 ? " WHERE " + predicate(table.columns) : "");
        return pick(4) == 0 ? base + " UNION ALL " + base : base;
    }

    /** Orders two numeric BETWEEN bounds ascending, or descending for the lane that tests an empty range. */
    static String[] orderNumericBetweenBounds(String first, String second, boolean descending) {
        int order = new BigDecimal(first).compareTo(new BigDecimal(second));
        return (descending ? order < 0 : order > 0) ? new String[] { second, first } : new String[] { first, second };
    }

    private static boolean isBoolean(Column column) {
        return false;
    }

    /** An input under its alias (any input, Section III-B): the base table or, one time in five, a filtered derived table with the same columns. */
    private Table input(MySQLTable raw, String alias) throws SQLException {
        Table table = new Table(raw, alias, quote(raw.getName()), column -> String.valueOf(column.getType()));
        if (table.columns.isEmpty()) {
            throw new IgnoreMeException("NO_COLUMNS");
        }
        prime(table);
        if (chance(20)) {
            table.from = "(SELECT * FROM " + table.from + " " + alias + " WHERE " + tree(table.columns, 1, false) + ")";
        }
        return table;
    }

    /** Samples 16 rows of a table for data-aware literals, notes whether it has rows, and marks its ZEROFILL columns. */
    private void prime(Table table) throws SQLException {
        Set<String> lossy = this.zerofill.get(table.name);
        if (lossy == null) {
            lossy = new HashSet<>();
            Set<String> marked = lossy;
            try {
                SRSProSupport.query(this.state, "SELECT COLUMN_NAME FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = '"
                        + table.name + "' AND COLUMN_TYPE LIKE '%zerofill%'", row -> marked.add(row.getString(1)));
                SRSProSupport.query(this.state, "SELECT " + table.columns.stream().map(c -> quote(c.name)).collect(Collectors.joining(", ")) + " FROM " + quote(table.name) + " LIMIT 16", row -> {
                    this.nonEmpty.add(table.name);
                    for (int i = 0; i < table.columns.size(); ++i) {
                        observe(table.columns.get(i), row.getObject(i + 1));
                    }
                });
            } catch (SQLException error) {
                if (error.getMessage() == null || !this.errors.errorIsExpected(error.getMessage())) {
                    throw error;
                }
            }
            this.zerofill.put(table.name, lossy);
        }
        for (Column column : table.columns) {
            column.lossy = lossy.contains(column.name) || column.type.equals("FLOAT");
        }
    }

    private void observe(Column column, Object value) {
        if (value == null) {
            return;
        }
        String literal;
        if (isBoolean(column)) {
            literal = Boolean.parseBoolean(value.toString()) || "1".equals(value.toString()) ? "TRUE" : "FALSE";
        } else if (isText(column)) {
            literal = MySQLConstant.createStringConstant(value.toString()).getTextRepresentation();
        } else {
            try {
                literal = new BigDecimal(value.toString()).stripTrailingZeros().toPlainString();
            } catch (NumberFormatException notNumeric) {
                return;
            }
        }
        SRSProSupport.remember(this.observed, column, literal);
    }

    @Override
    protected boolean aliasInHaving() {
        return true;
    }

    @Override
    protected List<String[]> oppositeTests(String[] o) {
        return list(new String[] { " = " + o[1], " != " + o[1] }, new String[] { " LIKE " + o[2], " NOT LIKE " + o[2] });
    }

    /**
     * Rule 17, set-operation forms (U1-U3, U6, U7); A and B are union-compatible, merged results compare modulo ≡.
     * U1: A UNION ALL B = B UNION ALL A        U2: A UNION B = B UNION A; A INTERSECT B = B INTERSECT A
     * U3: A UNION B = SELECT DISTINCT * FROM (A UNION ALL B)
     * U6: A UNION A = SELECT DISTINCT * FROM A = A INTERSECT A
     * U7: (A UNION B) INTERSECT A = SELECT DISTINCT * FROM A
     */
    private void setOperationForms() throws SQLException {
        String[] ab = new String[2];
        List<Column> out = setInputs(ab);
        List<Column> keys = keyless(out);
        String a = ab[0];
        String b = ab[1];
        String distinct = keyed("SELECT DISTINCT * FROM (" + a + ") a", out);
        switch (pick(5)) {
        case 0:
            equal("U1", out, setOp(a, "UNION ALL", b), setOp(b, "UNION ALL", a));
            break;
        case 1:
            String op = Randomly.fromOptions("UNION", "INTERSECT");
            equal("U2", keys, keyed(setOp(a, op, b), out), keyed(setOp(b, op, a), out));
            break;
        case 2:
            equal("U3", keys, keyed(setOp(a, "UNION", b), out), keyed("SELECT DISTINCT * FROM (" + setOp(a, "UNION ALL", b) + ") u", out));
            break;
        case 3:
            equal("U6", keys, keyed(setOp(a, "UNION", a), out), distinct, keyed(setOp(a, "INTERSECT", a), out));
            break;
        default:
            equal("U7", keys, keyed(setOp(setOp(a, "UNION", b), "INTERSECT", a), out), distinct);
        }
    }

    /**
     * Rule 18, set operation as semi or anti join (U4, U5), matching all columns null-safely.
     * U4: A INTERSECT B = SELECT DISTINCT * FROM A WHERE EXISTS (SELECT 1 FROM B WHERE A.f0 <=> B.f0 AND ..)
     * U5: A EXCEPT B = SELECT DISTINCT * FROM A WHERE NOT EXISTS (SELECT 1 FROM B WHERE A.f0 <=> B.f0 AND ..)
     */
    private void setOperationAsJoin() throws SQLException {
        String[] ab = new String[2];
        List<Column> out = setInputs(ab);
        boolean anti = Randomly.getBoolean();
        String match = IntStream.range(0, out.size()).mapToObj(i -> "a.f" + i + " <=> b.f" + i).collect(Collectors.joining(" AND "));
        equal(anti ? "U5" : "U4", keyless(out), keyed(setOp(ab[0], anti ? "EXCEPT" : "INTERSECT", ab[1]), out), keyed("SELECT DISTINCT * FROM (" + ab[0] + ") a WHERE "
                + (anti ? "NOT " : "") + "EXISTS (SELECT 1 FROM (" + ab[1] + ") b WHERE " + match + ")", out));
    }

    /**
     * Rule 20, grouping and aggregate forms (A1-A4) over T(k, v), a key and a value of X.
     * A1: SELECT k, v FROM T GROUP BY k, v = SELECT DISTINCT k, v FROM T
     * A2: SELECT k, COUNT(DISTINCT v) FROM T GROUP BY k = SELECT k, COUNT(v) FROM (SELECT DISTINCT k, v FROM T) d GROUP BY k
     * A3: SELECT k, COUNT(v) FROM T GROUP BY k = SELECT k, SUM(CASE WHEN v IS NOT NULL THEN 1 ELSE 0 END) FROM T GROUP BY k
     * A4: SELECT k, COUNT(*), MIN(v), MAX(v), SUM(v) FROM T GROUP BY k
     *     = SELECT k, SUM(n), MIN(mn), MAX(mx), SUM(s) FROM (SELECT k, v, COUNT(*) n, MIN(v) mn, MAX(v) mx, SUM(v) s FROM T GROUP BY k, v) g GROUP BY k
     */
    private void aggregateForms() throws SQLException {
        Column k = Randomly.fromList(this.left.columns);
        Column v = Randomly.fromList(this.left.columns);
        boolean bucket = isInteger(k) && pick(4) == 0;
        String t = " FROM (" + keyValue(this.left, k, v, bucket, false) + ") t";
        Column key = bucket ? null : k;
        String group = "SELECT t.k AS f0, " + HOLE + " AS f1" + t + " GROUP BY t.k";
        List<Column> pair = Arrays.asList(key, null);
        switch (pick(4)) {
        case 0:
            equal("A1", Arrays.asList(null, null), keyed("SELECT t.k AS f0, t.v AS f1" + t + " GROUP BY t.k, t.v", Arrays.asList(key, v)),
                    keyed("SELECT DISTINCT t.k AS f0, t.v AS f1" + t, Arrays.asList(key, v)));
            break;
        case 1:
            equal("A2", pair, keyed(group.replace(HOLE, "COUNT(DISTINCT t.v)"), pair),
                    keyed("SELECT d.k AS f0, COUNT(d.v) AS f1 FROM (SELECT DISTINCT t.k, t.v" + t + ") d GROUP BY d.k", pair));
            break;
        case 2:
            equal("A3", pair, keyed(group.replace(HOLE, "COUNT(t.v)"), pair), keyed(group.replace(HOLE, "SUM(CASE WHEN t.v IS NOT NULL THEN 1 ELSE 0 END)"), pair));
            break;
        default:
            List<Column> out = aggregateOutput(key, v);
            equal("A4", keyless(out), keyed("SELECT t.k AS f0, " + aggregates("t.v", v, false) + t + " GROUP BY t.k", out),
                    keyed("SELECT g.f0, " + aggregates(null, v, true) + " FROM (SELECT t.k AS f0, " + aggregates("t.v", v, false) + t + " GROUP BY t.k, t.v) g GROUP BY g.f0", out));
        }
    }

    /**
     * Rule 22, DISTINCT and aggregates across joins and UNION ALL (A7-A9); A = X WHERE q, B = X WHERE r.
     * A7: SELECT DISTINCT * FROM X' JOIN Y' ON θ = SELECT DISTINCT * FROM (SELECT DISTINCT * FROM X') l JOIN (SELECT DISTINCT * FROM Y') r ON θ,
     *     X', Y' the columns of X, Y that are not text; likewise LEFT JOIN, and [NOT] EXISTS with DISTINCT on X' only
     * A8: SELECT DISTINCT * FROM (A UNION ALL B) = SELECT DISTINCT * FROM ((SELECT DISTINCT * FROM A) UNION ALL (SELECT DISTINCT * FROM B))
     * A9: SELECT k, COUNT(*), MIN(v), MAX(v), SUM(v) FROM (A UNION ALL B) GROUP BY k
     *     = SELECT k, SUM(n), MIN(mn), MAX(mx), SUM(s) FROM ((SELECT k, COUNT(*) n, .. FROM A GROUP BY k) UNION ALL (.. FROM B GROUP BY k)) g GROUP BY k
     */
    private void distinctAcrossJoinAndUnion() throws SQLException {
        List<Column> scope = this.left.columns;
        int variant = pick(3);
        if (variant == 0) {
            List<Column> fx = scope.stream().filter(c -> !isText(c)).collect(Collectors.toList());
            List<Column> fy = this.right.columns.stream().filter(c -> !isText(c)).collect(Collectors.toList());
            if (fx.isEmpty() || fy.isEmpty()) {
                throw new IgnoreMeException("NO_FAITHFUL_COLUMN");
            }
            String theta = tree(concat(fx, fy), 1 + pick(2), false);
            String dx = "(SELECT DISTINCT " + fx.stream().map(this::col).collect(Collectors.joining(", ")) + from(this.left) + ") l";
            String dy = "(SELECT DISTINCT " + fy.stream().map(this::col).collect(Collectors.joining(", ")) + from(this.right) + ") r";
            String type = Randomly.fromOptions("INNER", "LEFT", "SEMI", "ANTI");
            if (type.equals("INNER") || type.equals("LEFT")) {
                String select = "SELECT DISTINCT " + cols(concat(fx, fy));
                equal("A7", concat(fx, fy), select + join(type, theta), select + " FROM " + dx + " " + type + " JOIN " + dy + " ON " + theta);
            } else {
                String match = " WHERE " + (type.equals("ANTI") ? "NOT " : "") + exists(theta);
                equal("A7", fx, "SELECT DISTINCT " + cols(fx) + from(this.left) + match, "SELECT " + cols(fx) + " FROM " + dx + match);
            }
            return;
        }
        List<String> qr = choose(scope, 2, from(this.left), null);
        if (variant == 1) {
            String a = filter(null, qr.get(0), "WHERE");
            String b = filter(null, qr.get(1), "WHERE");
            equal("A8", keyless(scope), keyed("SELECT DISTINCT * FROM (" + setOp(a, "UNION ALL", b) + ") u", scope),
                    keyed("SELECT DISTINCT * FROM (" + setOp("SELECT DISTINCT * FROM (" + a + ") a", "UNION ALL", "SELECT DISTINCT * FROM (" + b + ") b") + ") u", scope));
        } else {
            Column k = Randomly.fromList(scope);
            Column v = Randomly.fromList(scope);
            String branch = "SELECT " + col(k) + " AS k, " + col(v) + " AS v" + from(this.left) + " WHERE ";
            String grouped = "SELECT t.k AS f0, " + aggregates("t.v", v, false) + " FROM (" + HOLE + ") t GROUP BY t.k";
            List<Column> out = aggregateOutput(k, v);
            equal("A9", keyless(out), keyed(grouped.replace(HOLE, setOp(branch + qr.get(0), "UNION ALL", branch + qr.get(1))), out),
                    keyed("SELECT g.f0, " + aggregates(null, v, true) + " FROM (" + setOp(grouped.replace(HOLE, branch + qr.get(0)), "UNION ALL", grouped.replace(HOLE, branch + qr.get(1)))
                            + ") g GROUP BY g.f0", out));
        }
    }

    /**
     * Rule 23, limit forms (O1-O3, O6); τ orders by all columns, A = X WHERE p, B = X WHERE q.
     * O1: SELECT * FROM A ORDER BY τ LIMIT 2147483647 = SELECT * FROM A ORDER BY τ
     * O2: SELECT MIN(a) FROM A = SELECT (SELECT a FROM A WHERE a IS NOT NULL ORDER BY a LIMIT 1); MAX with DESC
     * O3: SELECT * FROM (SELECT * FROM A ORDER BY τ LIMIT n) s ORDER BY τ LIMIT m = SELECT * FROM A ORDER BY τ LIMIT min(m, n)
     * O6: SELECT * FROM (A UNION ALL B) ORDER BY τ LIMIT n
     *     = SELECT * FROM ((SELECT * FROM A ORDER BY τ LIMIT n) UNION ALL (SELECT * FROM B ORDER BY τ LIMIT n)) ORDER BY τ LIMIT n
     */
    private void limitForms() throws SQLException {
        List<Column> scope = this.left.columns;
        int width = scope.size();
        List<String> pq = choose(scope, 2, from(this.left), null);
        String a = filter(null, pq.get(0), "WHERE");
        String b = filter(null, pq.get(1), "WHERE");
        int n = 1 + pick(10);
        int m = 1 + pick(10);
        switch (pick(4)) {
        case 0:
            this.ids = "O1";
            verify(Check.SEQUENCE, "SYNTHESIS", list(ordered(a, width, " LIMIT 2147483647")), list(ordered(a, width, "")));
            break;
        case 1:
            Column c = Randomly.fromList(scope);
            boolean max = Randomly.getBoolean();
            String p = Randomly.getBoolean() ? pq.get(0) : col(c) + " " + Randomly.fromOptions("<", "<=", "=", ">=", ">") + " " + literal(c, false);
            String where = from(this.left) + " WHERE (" + p + ")";
            List<Column> out = Collections.singletonList(c);
            equal("O2", keyless(out), keyed("SELECT " + (max ? "MAX(" : "MIN(") + col(c) + ") AS f0" + where, out),
                    keyed("SELECT (SELECT " + col(c) + where + " AND " + col(c) + " IS NOT NULL ORDER BY " + col(c) + (max ? " DESC" : "") + " LIMIT 1) AS f0", out));
            break;
        case 2:
            this.ids = "O3";
            verify(Check.SEQUENCE, "SYNTHESIS", list(ordered(ordered(a, width, " LIMIT " + n), width, " LIMIT " + m)), list(ordered(a, width, " LIMIT " + Math.min(n, m))));
            break;
        default:
            this.ids = "O6";
            verify(Check.SEQUENCE, "SYNTHESIS", list(ordered(setOp(a, "UNION ALL", b), width, " LIMIT " + n)),
                    list(ordered(setOp(ordered(a, width, " LIMIT " + n), "UNION ALL", ordered(b, width, " LIMIT " + n)), width, " LIMIT " + n)));
        }
    }

    /**
     * Rule 24, prefix relations (O4, O5); τ orders by all columns.
     * O4: SELECT DISTINCT * FROM A ORDER BY τ LIMIT m and SELECT DISTINCT * FROM A ORDER BY τ LIMIT 18446744073709551615 OFFSET m share no row
     * O5: SELECT * FROM A ORDER BY τ LIMIT m+n = (SELECT * FROM A ORDER BY τ LIMIT m) UNION ALL (SELECT * FROM A ORDER BY τ LIMIT n OFFSET m)
     */
    private void prefixRelations() throws SQLException {
        List<Column> scope = this.left.columns;
        int width = scope.size();
        String a = filter(null, choose(scope, 1, from(this.left), null).get(0), "WHERE");
        int m = 1 + pick(5);
        int n = 1 + pick(5);
        if (Randomly.getBoolean()) {
            String distinct = "SELECT DISTINCT * FROM (" + a + ") a";
            relate("O4", Form.DISJOINT, keyless(scope), list(keyed(ordered(distinct, width, " LIMIT " + m), scope)),
                    list(keyed(ordered(distinct, width, " LIMIT 18446744073709551615 OFFSET " + m), scope)));
        } else {
            relate("O5", Form.UNION, scope, list(ordered(a, width, " LIMIT " + (m + n))), list(ordered(a, width, " LIMIT " + m), ordered(a, width, " LIMIT " + n + " OFFSET " + m)));
        }
    }

    /**
     * Rule 25, projection cascade (M1) over any join J of X and Y, A a subset of the columns B:
     * SELECT A FROM J = SELECT A FROM (SELECT B FROM J) w = WITH w AS (SELECT B FROM J) SELECT A FROM w
     */
    private void projectionCascade() throws SQLException {
        String theta = theta();
        String type = Randomly.fromOptions("INNER", "LEFT", "RIGHT", "STRAIGHT", "CROSS", "NATURAL", "SEMI", "ANTI");
        boolean subquery = type.equals("SEMI") || type.equals("ANTI");
        List<Column> wide = subquery ? this.left.columns : both();
        String from = subquery ? from(this.left) + " WHERE " + (type.equals("ANTI") ? "NOT " : "") + exists(theta)
                : type.equals("NATURAL") ? join(type, null) : type.equals("CROSS") ? join(type, null) + " WHERE " + theta : join(type, theta);
        List<Integer> kept = Randomly.nonEmptySubset(IntStream.range(0, wide.size()).boxed().collect(Collectors.toList()));
        List<Column> narrow = kept.stream().map(wide::get).collect(Collectors.toList());
        String names = IntStream.range(0, kept.size()).mapToObj(i -> "w.f" + kept.get(i) + " AS f" + i).collect(Collectors.joining(", "));
        String inner = "SELECT " + cols(wide) + from;
        equal("M1", narrow, "SELECT " + cols(narrow) + from, "SELECT " + names + " FROM (" + inner + ") w", "WITH w AS (" + inner + ") SELECT " + names + " FROM w");
    }

    /** COUNT(*), MIN, MAX and (integers only) SUM of a value as f1..; outer combines the same aggregates of a finer grouping g. */
    private String aggregates(String value, Column v, boolean outer) {
        String sum = isInteger(v) ? (outer ? ", SUM(g.f4) AS f4" : ", SUM(" + value + ") AS f4") : "";
        return outer ? "SUM(g.f1) AS f1, MIN(g.f2) AS f2, MAX(g.f3) AS f3" + sum : "COUNT(*) AS f1, MIN(" + value + ") AS f2, MAX(" + value + ") AS f3" + sum;
    }

    private List<Column> aggregateOutput(Column k, Column v) {
        return isInteger(v) ? Arrays.asList(k, null, v, v, null) : Arrays.asList(k, null, v, v);
    }
}
