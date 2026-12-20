package sqlancer;

import static sqlancer.common.oracle.SRSProSupport.and;
import static sqlancer.common.oracle.SRSProSupport.chance;
import static sqlancer.common.oracle.SRSProSupport.concat;
import static sqlancer.common.oracle.SRSProSupport.is;
import static sqlancer.common.oracle.SRSProSupport.list;
import static sqlancer.common.oracle.SRSProSupport.not;
import static sqlancer.common.oracle.SRSProSupport.or;
import static sqlancer.common.oracle.SRSProSupport.pick;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import sqlancer.common.oracle.SRSProStatistics;
import sqlancer.common.oracle.SRSProSupport;
import sqlancer.common.oracle.SRSProSupport.Check;
import sqlancer.common.oracle.SRSProSupport.Column;
import sqlancer.common.oracle.SRSProSupport.Form;
import sqlancer.common.oracle.SRSProSupport.Rule;
import sqlancer.common.oracle.SRSProSupport.Table;
import sqlancer.common.oracle.TestOracle;
import sqlancer.common.query.ExpectedErrors;

/**
 * Shared core of the SRSPro oracles: the join (J) and predicate (P) rules of the rule table, the predicate layer,
 * propagation through shared operations (Section III-C, Proposition 4) and results checking (Section III-D). Each
 * DBMS has one oracle file that extends this class, registers the rules it runs with {@link #rule(int, Rule)},
 * implements its own A, M, O and U rules and DBMS-specific rules, and supplies its dialect through the hooks below.
 *
 * A rule synthesizes queries over the inputs X (alias l), Y (alias r) and Z (alias z) that satisfy an exact relation
 * and hands them to relate(), which checks the relation and propagates it through shared operations.
 *
 * Rules 1-25 implement the 89 synthesis rules of the paper, whose categories are J, P, A, M, O and U; the rule
 * numbers predate that order and are kept so that --srs-rule and existing logs keep their meaning. With the IDs of the
 * paper's rule table: J is 8 J1-J4, 9 J5-J6, 10 J7-J9, 11 J10-J12, 12 J13, 13 J14, 14 J15, 15 J16-J18, 16 J19-J21;
 * P is 1 P1-P26, 2 P27-P28, 3 P29, 4 P30-P32, 5 P33-P34, 6 P35-P38 and P42, 7 P39-P41; A is 20-22, M is 25, O is
 * 23-24 and U is 17-19, which the DBMS files implement. Rules 26-30 cover DBMS-specific features (such as PostgreSQL's
 * partitioned tables, rule 28) and are outside the 89 rules. A DBMS registers the rules that found bugs in it with
 * rule() and the other rules with spare(), which run only when forced with --srs-rule.
 */
public abstract class SRSProCore<G extends SQLGlobalState<?, ?>> implements TestOracle<G> {
    protected static final int CANDIDATES = 8;
    protected static final int SAMPLE_ROWS = 32;
    protected static final int MAX_ROWS = 100000;
    protected static final String HOLE = "\u0001srs_hole\u0001";

    protected final G state;
    protected final ExpectedErrors errors;
    protected final SRSProStatistics statistics;
    protected SRSProStatistics.Attempt attempt;
    protected final Map<String, List<String>> observed = new HashMap<>();
    protected final Set<String> nonEmpty = new HashSet<>();
    protected final Map<String, List<List<String>>> results = new HashMap<>();
    protected final Map<String, String> executed = new HashMap<>();
    protected final Map<String, String> scratch = new HashMap<>();
    private final Map<Integer, Rule> rules = new TreeMap<>();
    private final Map<Integer, Rule> spares = new TreeMap<>();
    private Object schemaEpoch;
    protected Table left;
    protected Table right;
    protected Table extra;
    protected String inner;
    protected int rule;
    protected String ids;
    protected boolean closed;

    protected SRSProCore(G state, boolean statistics, String dbms) {
        this(state, statistics, dbms, new ExpectedErrors());
    }

    /** errors: the expected errors of the DBMS, possibly a subclass that records which one was matched. */
    protected SRSProCore(G state, boolean statistics, String dbms, ExpectedErrors errors) {
        this.state = state;
        this.statistics = statistics ? SRSProStatistics.process(dbms) : null;
        this.errors = errors;
    }

    /** Registers a rule that runs by default on this DBMS (one that found a bug in it). */
    protected final void rule(int id, Rule body) {
        this.rules.put(id, body);
    }

    /** Registers a rule of the inventory that runs only when forced with --srs-rule (it found no bug in this DBMS). */
    protected final void spare(int id, Rule body) {
        this.spares.put(id, body);
    }

    @Override
    public void check() throws SQLException {
        SRSProSupport.counted(this.statistics, attempt -> this.attempt = attempt, this::checkInternal);
    }

    /** Draws the inputs X, Y, Z and one of the registered rules, then runs the rule. */
    private void checkInternal() throws SQLException {
        if (this.schemaEpoch != this.state.getSchema()) {
            this.schemaEpoch = this.state.getSchema();
            this.observed.clear();
            this.nonEmpty.clear();
            this.scratch.clear();
            newSchema();
        }
        drawInputs();
        this.inner = Randomly.fromList(innerJoins());
        this.results.clear();
        this.executed.clear();
        this.closed = false;
        newCheck();
        int forced = forcedRule();
        Map<Integer, Rule> pool = this.spares.containsKey(forced) ? this.spares : this.rules;
        this.rule = SRSProSupport.rule(forced, pool.keySet().stream().mapToInt(Integer::intValue).toArray(), this.attempt);
        pool.get(this.rule).run();
    }

    // ------------------------------------------------------------------------------------------------- Dialect

    /** The rule forced by --srs-rule, or -1. */
    protected abstract int forcedRule();

    /** The percentage of predicates that are drawn without probing. */
    protected abstract int rawPredicateProbability();

    /** Sets left, right and extra to the inputs X, Y and Z of this check. */
    protected abstract void drawInputs() throws SQLException;

    /** One atomic predicate over the scope; safe atoms compare by collation only, so they never separate ≡-equal values. */
    protected abstract String atom(List<Column> scope, boolean safe);

    /** A predicate over the scope: an expression of the DBMS's own generator, or a tree of atoms. */
    protected abstract String predicate(List<Column> scope);

    /** A literal for comparisons with the column; exact keeps the column's type. */
    protected abstract String literal(Column column, boolean exact);

    /** Truth values (1 TRUE, 0 FALSE, 2 UNKNOWN) of the candidates on a sample; null on an expected error, empty on a timeout. */
    protected abstract List<byte[]> probe(List<String> candidates, String from, String where) throws SQLException;

    /** Runs one query of a family and returns its canonical rows; a result is reused within a check. */
    protected abstract List<List<String>> execute(String role, String query) throws SQLException;

    protected abstract String quote(String identifier);

    protected abstract boolean isInteger(Column column);

    protected abstract boolean isNumeric(Column column);

    protected abstract boolean isText(Column column);

    protected abstract boolean compatible(Column first, Column second);

    protected void newSchema() {
    }

    protected void newCheck() {
    }

    /** The keywords that this check's inner join is written with. */
    protected List<String> innerJoins() {
        return list("INNER JOIN", "JOIN");
    }

    /** Whether the DBMS has STRAIGHT_JOIN, FULL JOIN, and INTERSECT ALL / EXCEPT ALL. */
    protected boolean straightJoin() {
        return false;
    }

    protected boolean fullJoin() {
        return false;
    }

    protected boolean bagSetOperations() {
        return true;
    }

    protected String nullSafe() {
        return "IS NOT DISTINCT FROM";
    }

    /** The quote characters of string literals and identifiers, and whether a backslash escapes in a literal. */
    protected String quotes() {
        return "'";
    }

    protected boolean backslashEscapes() {
        return false;
    }

    /** A column as a result value. */
    protected String value(Column column) {
        return col(column);
    }

    /** The columns of a grouped query in rule 1, which are also its grouping keys. */
    protected String rawCols(List<Column> columns) {
        return cols(columns);
    }

    /** A value compared modulo ≡ (e.g. by collation key); by default the value itself. */
    protected String key(String expression, Column column) {
        return expression;
    }

    /** Reports the columns f0.. of a merged result modulo ≡; by default as they are. */
    protected String keyed(String query, List<Column> out) {
        return query;
    }

    /** The output description of a keyed result: columns whose key is not the value become computed. */
    protected List<Column> keyless(List<Column> out) {
        return out;
    }

    /** The output description of a grouping key k that is reported through key(). */
    protected Column keyOut(Column k) {
        return k;
    }

    /** Columns whose ≡-equal values are identical and signless, so that a bag intersection separates the parts. */
    protected boolean faithful(List<Column> out) {
        return SRSProSupport.signless(out);
    }

    /** The columns that a predicate may read above a projection. */
    protected List<Column> stable(List<Column> scope) {
        return scope;
    }

    protected String site() {
        return Randomly.fromOptions("WHERE", "ON", "OUTER");
    }

    /** A tiebreak appended to ORDER BY all columns, so that ties occur only between identical rows. */
    protected String tiebreak(int width) {
        return "";
    }

    /** The number of rows on which p is TRUE. */
    protected String conditionalCount(String p) {
        return Randomly.fromOptions("COUNT(CASE WHEN " + p + " THEN 1 END)", "SUM(CASE WHEN " + p + " THEN 1 ELSE 0 END)");
    }

    /** Whether a context condition may move into ON (some DBMSs reject EXISTS there). */
    protected boolean contextInOn(String context) {
        return true;
    }

    /** Whether HAVING may refer to a column alias of the SELECT list. */
    protected boolean aliasInHaving() {
        return false;
    }

    /** All columns of an input in a SELECT list, by default alias.*. */
    protected String star(Table table) {
        return table.alias + ".*";
    }

    /** Whether the input is a base table that is known to have rows (J12 needs a non-empty Y). */
    protected boolean nonEmptyBase(Table table) throws SQLException {
        return this.nonEmpty.contains(table.name) && table.from.equals(quote(table.name));
    }

    /** Pairs of tests that are never TRUE together besides the order comparisons (P29); o as in comparison(). */
    protected List<String[]> oppositeTests(String[] o) {
        return Collections.singletonList(new String[] { " " + nullSafe() + " " + o[1], " IS DISTINCT FROM " + o[1] });
    }

    /** Whether NATURAL JOIN of X and Y binds (common columns of comparable types). */
    protected boolean naturallyJoinable() {
        return true;
    }

    /** The columns that an input contributes to a NATURAL JOIN. */
    protected List<Column> naturalColumns(Table table) {
        return table.columns;
    }

    /** FROM a NATURAL JOIN b. */
    protected String natural(Table a, Table b) {
        return " FROM " + a.from + " " + a.alias + " NATURAL JOIN " + b.from + " " + b.alias;
    }

    /** Whether FULL JOIN needs a hash- or merge-joinable condition, so that J17 and J18 join on a = b [AND θ]. */
    protected boolean fullJoinNeedsEquality() {
        return false;
    }

    /** X SEMI JOIN Y ON θ (or ANTI JOIN), where the DBMS has such a syntax; null otherwise. */
    protected String semiJoin(boolean anti, String condition) {
        return null;
    }

    protected long rows(Table table) throws SQLException {
        long[] count = { 0 };
        SRSProSupport.query(this.state, "SELECT COUNT(*) FROM " + table.from + " t", row -> count[0] = row.getLong(1));
        return Math.max(1L, count[0]);
    }

    /** Whether a chain may follow this family, and whether it may contain a semi or anti join or COUNT(DISTINCT). */
    protected boolean chain(String family, List<Column> synthesized) {
        return true;
    }

    protected boolean semiJoinStep(String family) {
        return true;
    }

    protected boolean countDistinctStep() {
        return true;
    }

    protected boolean reconstructIntersection(List<Column> rows) {
        return bagSetOperations();
    }

    /** Called when two results differ; rethrows unless the DBMS explains the difference (e.g. collation). */
    protected void mismatch(Check check, List<String> left, List<String> right, List<List<List<String>>> l, List<List<List<String>>> r, AssertionError mismatch) throws SQLException {
        throw mismatch;
    }

    // ------------------------------------------------------------------------------------------ Predicate rules

    /**
     * Rule 1, filter forms (P1-P26): two filters over X, or over X JOIN Y ON θ, that keep the same rows.
     * P1-P23: WHERE φ = WHERE ψ, φ ≡ ψ by a three-valued identity (see equivalent())
     * P24: WHERE p = WHERE (p) IS TRUE
     * P25: SELECT * FROM (SELECT * FROM X WHERE q) s WHERE p = SELECT * FROM X WHERE (p) AND (q), swapped, and q = p
     * P26: WHERE (p) OR NOT (p) = WHERE (p) IS NOT NULL
     * Each filter sits in WHERE, in ON, in HAVING or in an outer block; the grouped variants are
     * ON θ AND φ1 WHERE φ2 GROUP BY all columns HAVING φ3, COUNT(CASE WHEN φ THEN 1 END) GROUP BY k and
     * SELECT DISTINCT k1, .. ... WHERE φ ORDER BY 1, .. LIMIT n.
     */
    protected void filterForms() throws SQLException {
        String theta = Randomly.getBoolean() ? theta() : null;
        List<Column> scope = scope(theta);
        String from = source(theta);
        int variant = pick(7);
        if (variant == 0) {
            List<String> pq = choose(stable(scope), 2, from, null);
            String p = pq.get(0);
            String q = pq.get(1);
            equal("P25", scope, refilter(filter(theta, q, site()), p, scope, site()), filter(theta, and(p, q), site()), refilter(filter(theta, p, site()), q, scope, site()));
            equal(this.ids, scope, refilter(filter(theta, p, site()), p, scope, site()), filter(theta, p, site()));
        } else if (variant == 1) {
            theta = theta == null ? theta() : theta;
            scope = both();
            String[] on = equivalent(scope, source(theta), false);
            String[] where = equivalent(scope, source(theta), false);
            String[] having = equivalent(scope, source(theta), true);
            this.ids = on[2] + "," + where[2] + "," + having[2];
            String[] grouped = new String[2];
            for (int i = 0; i < 2; ++i) {
                grouped[i] = keyed("SELECT " + rawCols(scope) + join("INNER", and(theta, on[i])) + " WHERE " + where[i] + " GROUP BY "
                        + scope.stream().map(this::col).collect(Collectors.joining(", ")) + " HAVING " + having[i], scope);
            }
            equal(this.ids, keyless(scope), grouped);
        } else {
            String p = choose(scope, 1, from, null).get(0);
            String[] e = variant == 2 ? new String[] { p, is(p, "TRUE"), "P24" }
                    : variant == 3 ? new String[] { or(p, not(p)), "(" + p + ") IS NOT NULL", "P26" } : equivalent(scope, from, false);
            this.ids = e[2];
            Column k = Randomly.fromList(scope);
            if (variant == 4) {
                String count = "SELECT " + key(col(k), k) + " AS f0, COUNT(CASE WHEN " + HOLE + " THEN 1 END) AS f1" + from + " GROUP BY " + col(k);
                equal(this.ids, Arrays.asList(keyOut(k), null), count.replace(HOLE, e[0]), count.replace(HOLE, e[1]));
            } else if (variant == 5 && isNumeric(k)) {
                List<Column> ks = Randomly.nonEmptySubset(scope.stream().filter(this::isNumeric).collect(Collectors.toList()));
                String ordered = "SELECT DISTINCT " + cols(ks) + from + " WHERE " + HOLE + " ORDER BY " + IntStream.rangeClosed(1, ks.size()).mapToObj(String::valueOf).collect(Collectors.joining(", "))
                        + " LIMIT " + (1 + pick(10));
                verify(Check.SEQUENCE, "SYNTHESIS", list(ordered.replace(HOLE, e[0])), list(ordered.replace(HOLE, e[1])));
            } else {
                equal(this.ids, scope, filter(theta, e[0], site()), filter(theta, e[1], site()));
            }
        }
    }

    /**
     * Rule 2, filter intersection (P27, P28), with a common context c in ON or WHERE.
     * P27: (SELECT * FROM X WHERE p) INTERSECT ALL (SELECT * FROM X WHERE q) = SELECT * FROM X WHERE (p) AND (q)
     * P28: (... WHERE a >= v) INTERSECT ALL (... WHERE a <= v) = ... WHERE a = v
     */
    protected void filterIntersection() throws SQLException {
        String theta = Randomly.getBoolean() ? theta() : null;
        List<Column> scope = scope(theta);
        String[] parts;
        if (Randomly.getBoolean()) {
            String[] o = comparison(scope);
            parts = new String[] { o[0] + " >= " + o[1], o[0] + " <= " + o[1], o[0] + " = " + o[1] };
            this.ids = "P28";
            this.closed = true;
        } else {
            List<String> pq = choose(scope, 2, source(theta), null);
            parts = new String[] { pq.get(0), pq.get(1), and(pq.get(0), pq.get(1)) };
            this.ids = "P27";
            this.closed = faithful(scope);
        }
        String context = context(scope);
        if (theta != null && contextInOn(context) && Randomly.getBoolean()) {
            theta = and(theta, context);
            context = "TRUE";
        }
        relate(this.ids, Form.INTERSECT, scope, list(filter(theta, and(context, parts[2]), "WHERE")),
                list(filter(theta, and(context, parts[0]), "WHERE"), filter(theta, and(context, parts[1]), "WHERE")));
    }

    /**
     * Rule 3, filter disjointness (P29): no row is returned by two of
     * SELECT * FROM X JOIN Y ON θ WHERE p, ... WHERE NOT (p), ... WHERE (p) IS UNKNOWN,
     * nor by two filters that are never TRUE together (see opposite()). Each side may be restricted further (Proposition 3(3)).
     */
    protected void filterDisjointness() throws SQLException {
        String theta = theta();
        String[] parts = opposite(both());
        if (Randomly.getBoolean()) {
            String p = predicate(both());
            List<String> truth = Randomly.nonEmptySubset(Arrays.asList(p, not(p), is(p, "UNKNOWN")), 2);
            parts = new String[] { truth.get(0), truth.get(1) };
        }
        relate("P29", Form.DISJOINT, both(), list(filter(theta, parts[0], site())), list(filter(theta, parts[1], site())));
    }

    /**
     * Rule 4, filter partition (P30-P32).
     * P30: SELECT * FROM X = (... WHERE p) UNION ALL (... WHERE NOT (p)) UNION ALL (... WHERE (p) IS UNKNOWN)
     * P31: (... WHERE (p) OR (q)) UNION ALL (... WHERE (p) AND (q)) = (... WHERE p) UNION ALL (... WHERE q),
     *      also per key with the conditional counts of the DBMS
     * P32: (... WHERE a > v) UNION ALL (... WHERE a = v) = ... WHERE a >= v; likewise <, = and <=; <, > and <>
     */
    protected void filterPartition() throws SQLException {
        String theta = Randomly.getBoolean() ? theta() : null;
        List<Column> scope = scope(theta);
        String from = source(theta);
        int variant = pick(4);
        if (variant == 0) {
            String p = choose(scope, 1, from, null).get(0);
            relate("P30", Form.UNION, scope, list("SELECT " + cols(scope) + from), list(filter(theta, p, site()), filter(theta, not(p), site()), filter(theta, is(p, "UNKNOWN"), site())));
        } else if (variant == 1) {
            String[] o = comparison(scope);
            String[][] splits = { { " > ", " = ", " >= " }, { " < ", " = ", " <= " }, { " < ", " > ", " <> " } };
            String[] split = Randomly.fromOptions(splits);
            relate("P32", Form.UNION, scope, list(filter(theta, o[0] + split[2] + o[1], site())),
                    list(filter(theta, o[0] + split[0] + o[1], site()), filter(theta, alt(o[0] + split[1] + o[1]), site())));
        } else {
            List<String> pq = choose(scope, 2, from, null);
            String p = pq.get(0);
            String q = pq.get(1);
            this.ids = "P31";
            if (variant == 2) {
                relate(this.ids, Form.UNION, scope, list(filter(theta, or(p, q), site()), filter(theta, and(p, q), site())), list(filter(theta, p, site()), filter(theta, q, site())));
            } else {
                Column k = Randomly.fromList(scope);
                String grouped = "SELECT " + key(col(k), k) + " AS f0, " + conditionalCount(HOLE) + " AS f1" + from + " GROUP BY " + col(k);
                verifyValues("SYNTHESIS", list(grouped.replace(HOLE, or(p, q)), grouped.replace(HOLE, and(p, q))), list(grouped.replace(HOLE, p), grouped.replace(HOLE, q)), 1, "+");
            }
        }
    }

    /**
     * Rule 5, filter across set operations (P33, P34); A = SELECT * FROM X WHERE q, B = SELECT * FROM X WHERE r.
     * P33: SELECT * FROM (A UNION ALL B) s WHERE p = (SELECT * FROM A WHERE p) UNION ALL (SELECT * FROM B WHERE p)
     *      = (SELECT * FROM X WHERE (p) AND (q)) UNION ALL (SELECT * FROM X WHERE (p) AND (r))
     * P34: the same for UNION, INTERSECT [ALL] and EXCEPT [ALL], where p compares by collation only, so it has one truth value on each ≡-class (Section III-B)
     */
    protected void filterAcrossSetOperations() throws SQLException {
        List<Column> scope = this.left.columns;
        List<Column> stable = scope.stream().filter(c -> !c.lossy).collect(Collectors.toList());
        List<String> qr = choose(scope, 2, from(this.left), null);
        String a = filter(null, qr.get(0), "WHERE");
        String b = filter(null, qr.get(1), "WHERE");
        if (Randomly.getBoolean()) {
            String p = stable.isEmpty() ? tree(scope, 1, true) : predicate(stable);
            String site = site();
            equal("P33", scope, refilter(unionAll(list(a, b)), p, scope, site), unionAll(list(refilter(a, p, scope, site), refilter(b, p, scope, site))),
                    unionAll(list(filter(null, and(alt(p), qr.get(0)), site()), filter(null, and(p, qr.get(1)), site()))));
        } else {
            String p = tree(scope, 1 + pick(2), true);
            List<String> ops = new ArrayList<>(list("UNION", "INTERSECT", "EXCEPT"));
            if (bagSetOperations()) {
                ops.addAll(list("INTERSECT ALL", "EXCEPT ALL"));
            }
            String op = Randomly.fromList(ops);
            equal("P34", keyless(scope), keyed(refilter(setOp(a, op, b), p, scope, "WHERE"), scope), keyed(setOp(refilter(a, p, scope, site()), op, refilter(b, p, scope, site())), scope));
        }
    }

    /**
     * Rule 6, filter across joins (P35-P38, P42); p reads only X, and X may be (X WHERE q) UNION ALL (X WHERE r).
     * P35: SELECT * FROM X [INNER|CROSS|STRAIGHT_]JOIN Y ON θ WHERE p = SELECT * FROM (SELECT * FROM X WHERE p) l JOIN Y ON θ
     * P36: SELECT * FROM X LEFT JOIN Y ON θ WHERE p = SELECT * FROM (SELECT * FROM X WHERE p) l LEFT JOIN Y ON θ
     * P37, P38: SELECT * FROM X WHERE [NOT] EXISTS (SELECT 1 FROM Y WHERE θ) AND p
     *      = SELECT * FROM (SELECT * FROM X WHERE p) l WHERE [NOT] EXISTS (SELECT 1 FROM Y WHERE θ)
     * P42: SELECT * FROM X LEFT JOIN Y ON θ AND p
     *      = (SELECT * FROM (SELECT * FROM X WHERE p) l LEFT JOIN Y ON θ) UNION ALL (SELECT X.*, NULL.. FROM X WHERE (p) IS NOT TRUE)
     */
    protected void filterAcrossJoins() throws SQLException {
        String theta = theta();
        List<String> types = new ArrayList<>(list("INNER", "CROSS", "LEFT", "SEMI", "ANTI", "ON"));
        if (straightJoin()) {
            types.add("STRAIGHT");
        }
        String type = Randomly.fromList(types);
        boolean subquery = type.equals("SEMI") || type.equals("ANTI");
        String match = (type.equals("ANTI") ? "NOT " : "") + exists(theta);
        List<Column> stable = this.left.columns.stream().filter(c -> !c.lossy).collect(Collectors.toList());
        String x = this.left.from;
        boolean compound = !stable.isEmpty() && Randomly.getBoolean();
        if (compound) {
            List<String> qr = choose(this.left.columns, 2, from(this.left), null);
            x = "(SELECT " + star(this.left) + " FROM " + x + " l WHERE " + qr.get(0) + " UNION ALL SELECT " + star(this.left) + " FROM " + x + " l WHERE " + qr.get(1) + ")";
        }
        String p = choose(compound ? stable : this.left.columns, 1, subquery ? from(this.left) : join(type.equals("LEFT") ? "LEFT" : "INNER", theta), subquery ? match : null).get(0);
        String pushed = "(SELECT " + star(this.left) + " FROM " + x + " l WHERE " + alt(p) + ")";
        if (type.equals("ON")) {
            relate("P42", Form.UNION, both(), list("SELECT " + cols(both()) + joinOn(x, "LEFT", and(theta, p))), list("SELECT " + cols(both()) + joinOn(pushed, "LEFT", theta),
                    "SELECT " + cols(this.left.columns) + ", " + nulls(this.right.columns, this.left.columns.size()) + " FROM " + x + " l WHERE (" + p + ") IS NOT TRUE"));
        } else if (subquery) {
            this.ids = type.equals("SEMI") ? "P37" : "P38";
            String select = "SELECT " + cols(this.left.columns) + " FROM ";
            equal(this.ids, this.left.columns, select + x + " l WHERE " + and(match, p), select + pushed + " l WHERE " + match);
        } else {
            this.ids = type.equals("LEFT") ? "P36" : "P35";
            String after = type.equals("CROSS") ? " FROM " + x + " l CROSS JOIN " + this.right.from + " r WHERE " + and(theta, p)
                    : type.equals("INNER") && Randomly.getBoolean() ? joinOn(x, type, and(theta, p)) : joinOn(x, type, theta) + " WHERE " + p;
            String before = type.equals("CROSS") ? " FROM " + pushed + " l CROSS JOIN " + this.right.from + " r WHERE " + theta : joinOn(pushed, type, theta);
            equal(this.ids, both(), "SELECT " + cols(both()) + after, "SELECT " + cols(both()) + before);
        }
    }

    /**
     * Rule 7, filter across DISTINCT and grouping (P39-P41); in P39 and P40 p compares the key by collation only.
     * P39: SELECT * FROM (SELECT DISTINCT * FROM X) l WHERE p = SELECT DISTINCT * FROM X WHERE p
     * P40: SELECT k, COUNT(*) FROM X WHERE p GROUP BY k = SELECT k, COUNT(*) FROM X GROUP BY k HAVING p,
     *      and SELECT * FROM (SELECT k, COUNT(*) FROM X [WHERE p] GROUP BY k [HAVING p]) g WHERE q = ... WHERE (p) AND (q) GROUP BY k
     * P41: SELECT k, COUNT(*) FROM X WHERE p GROUP BY k = SELECT k, COUNT(CASE WHEN p THEN 1 END) n FROM X GROUP BY k HAVING n > 0
     */
    protected void filterAcrossGrouping() throws SQLException {
        List<Column> scope = this.left.columns;
        Column k = Randomly.fromList(scope);
        String from = from(this.left);
        String select = "SELECT " + key(col(k), k) + " AS f0, COUNT(*) AS f1";
        String group = " GROUP BY " + col(k);
        List<Column> out = Arrays.asList(keyOut(k), null);
        int variant = pick(4);
        if (variant == 0) {
            String p = tree(scope, 1 + pick(2), true);
            equal("P39", keyless(scope), "SELECT " + keys(scope) + " FROM (SELECT DISTINCT " + star(this.left) + " FROM " + this.left.from + " l) l WHERE " + p,
                    "SELECT " + keys(scope) + " FROM (SELECT DISTINCT " + star(this.left) + " FROM " + this.left.from + " l WHERE " + p + ") l");
        } else if (variant == 1) {
            String p = choose(scope, 1, from, null).get(0);
            String count = conditionalCount(p);
            equal("P41", out, select + from + " WHERE " + p + group, "SELECT " + key(col(k), k) + " AS f0, " + count + " AS f1" + from + group + " HAVING " + (aliasInHaving() ? "f1" : count) + " > 0");
        } else {
            String p = tree(Collections.singletonList(k), 1, true);
            String q = tree(Collections.singletonList(k), 1, true);
            if (variant == 2) {
                equal("P40", out, select + from + " WHERE " + p + group, select + from + group + " HAVING " + alt(p));
            } else {
                String inner = select + ", " + col(k) + " AS k" + from + (Randomly.getBoolean() ? " WHERE " + p + group : group + " HAVING " + p);
                equal("P40", out, "SELECT g.f0, g.f1 FROM (" + inner + ") g WHERE " + rebind(q, col(k), "g.k"), select + from + " WHERE " + and(p, q) + group);
            }
        }
    }

    // ----------------------------------------------------------------------------------------------- Join rules

    /**
     * Rule 8, join commutation and duality (J1-J4), output columns in one fixed order.
     * J1: X INNER JOIN Y ON θ = Y INNER JOIN X ON θ, also with STRAIGHT_JOIN, which fixes the join order
     * J2: X CROSS JOIN Y WHERE θ = Y CROSS JOIN X WHERE θ
     * J3: X NATURAL JOIN Y = Y NATURAL JOIN X
     * J4: X LEFT JOIN Y ON θ = Y RIGHT JOIN X ON θ
     */
    protected void joinCommutation() throws SQLException {
        String theta = theta();
        String select = "SELECT " + cols(both());
        String swapped = select + " FROM " + this.right.from + " r " + HOLE + " " + this.left.from + " l";
        List<String> variants = list("J1", "J2", "J4");
        if (straightJoin()) {
            variants.add("STRAIGHT");
        }
        if (naturallyJoinable()) {
            variants.add("J3");
        }
        String variant = Randomly.fromList(variants);
        if (variant.equals("J1")) {
            equal("J1", both(), select + join("INNER", theta), swapped.replace(HOLE, "INNER JOIN") + " ON " + theta);
        } else if (variant.equals("STRAIGHT")) {
            equal("J1", both(), select + join("STRAIGHT", theta), swapped.replace(HOLE, "STRAIGHT_JOIN") + " ON " + theta);
        } else if (variant.equals("J2")) {
            equal("J2", both(), select + join("CROSS", null) + " WHERE " + theta, swapped.replace(HOLE, "CROSS JOIN") + " WHERE " + theta);
        } else if (variant.equals("J3")) {
            List<Column> columns = concat(naturalColumns(this.left), naturalColumns(this.right));
            equal("J3", columns, "SELECT " + cols(columns) + natural(this.left, this.right), "SELECT " + cols(columns) + natural(this.right, this.left));
        } else {
            equal("J4", both(), select + join("LEFT", theta), swapped.replace(HOLE, "RIGHT JOIN") + " ON " + theta);
        }
    }

    /**
     * Rule 9, join forms (J5, J6).
     * J5: X INNER JOIN Y ON θ = X CROSS JOIN Y WHERE θ = FROM X, Y WHERE θ = X STRAIGHT_JOIN Y ON θ (or X JOIN Y ON TRUE WHERE θ)
     * J6: X NATURAL JOIN Y = X INNER JOIN Y ON X.c = Y.c AND .. = X INNER JOIN Y USING (c, ..), c the common columns
     */
    protected void joinForms() throws SQLException {
        String select = "SELECT " + cols(both());
        if (pick(4) == 0 && naturallyJoinable()) {
            List<Column> columns = concat(naturalColumns(this.left), naturalColumns(this.right));
            List<String> common = naturalColumns(this.left).stream().map(c -> c.name).filter(name -> naturalColumns(this.right).stream().anyMatch(c -> c.name.equals(name)))
                    .collect(Collectors.toList());
            String on = common.stream().map(name -> "l." + quote(name) + " = r." + quote(name)).collect(Collectors.joining(" AND "));
            String using = common.stream().map(this::quote).collect(Collectors.joining(", "));
            String narrow = "SELECT " + cols(columns);
            if (common.isEmpty()) {
                equal("J6", columns, narrow + natural(this.left, this.right), narrow + join("CROSS", null));
            } else {
                equal("J6", columns, narrow + natural(this.left, this.right), narrow + join("INNER", on), narrow + " FROM " + this.left.from + " l JOIN " + this.right.from + " r USING (" + using + ")");
            }
        } else {
            String theta = theta();
            equal("J5", both(), select + join("INNER", theta), select + join("CROSS", null) + " WHERE " + theta, select + " FROM " + this.left.from + " l, " + this.right.from + " r WHERE " + theta,
                    straightJoin() ? select + join("STRAIGHT", theta) : select + join("INNER", "TRUE") + " WHERE " + theta);
        }
    }

    /**
     * Rule 10, semi- and anti-join forms (J7-J9); a and b are comparable columns, c reads only Y.
     * J7: SELECT DISTINCT X.* FROM X INNER JOIN Y ON θ = SELECT DISTINCT X.* FROM X WHERE EXISTS (SELECT 1 FROM Y WHERE θ)
     * J8: WHERE EXISTS (SELECT 1 FROM Y WHERE Y.b = X.a AND c) = WHERE X.a IN (SELECT Y.b FROM Y WHERE c) = WHERE X.a = ANY (...)
     *     [= X SEMI JOIN Y ON Y.b = X.a AND c]
     * J9: WHERE X.a IS NOT NULL AND NOT EXISTS (SELECT 1 FROM Y WHERE Y.b = X.a AND c)
     *     = WHERE X.a IS NOT NULL AND X.a NOT IN (SELECT Y.b FROM Y WHERE Y.b IS NOT NULL AND c) = ... X.a <> ALL (...)
     *     [= X ANTI JOIN Y ON Y.b = X.a AND c WHERE X.a IS NOT NULL]
     */
    protected void semiJoinForms() throws SQLException {
        List<Column> scope = this.left.columns;
        if (pick(3) == 0) {
            String theta = theta();
            String distinct = "SELECT DISTINCT " + cols(scope);
            equal("J7", keyless(scope), keyed(distinct + join("INNER", theta), scope), keyed(distinct + from(this.left) + " WHERE " + exists(theta), scope));
            return;
        }
        Column[] pair = keyPair(false);
        String a = col(pair[0]);
        String b = col(pair[1]);
        String c = predicate(this.right.columns);
        String select = "SELECT " + cols(scope) + from(this.left) + " WHERE ";
        String values = "(SELECT " + b + " FROM " + this.right.from + " r WHERE ";
        boolean anti = !Randomly.getBoolean();
        List<String> forms;
        if (!anti) {
            forms = list(select + exists(and(b + " = " + a, c)), select + a + " IN " + values + c + ")", select + a + " = ANY " + values + c + ")");
        } else {
            String present = a + " IS NOT NULL AND ";
            values += b + " IS NOT NULL AND (" + c + "))";
            forms = list(select + present + "NOT " + exists(and(b + " = " + a, c)), select + present + a + " NOT IN " + values, select + present + a + " <> ALL " + values);
        }
        String syntax = semiJoin(anti, and(b + " = " + a, c));
        if (syntax != null) {
            forms.add("SELECT " + cols(scope) + syntax + (anti ? " WHERE " + a + " IS NOT NULL" : ""));
        }
        equal(anti ? "J9" : "J8", scope, forms.toArray(new String[0]));
    }

    /**
     * Rule 11, outer-join simplification (J10-J12).
     * J10: SELECT * FROM X WHERE NOT EXISTS (SELECT 1 FROM Y WHERE θ)
     *      = SELECT X.* FROM X LEFT JOIN (SELECT Y.*, 1 AS m FROM Y) r ON θ WHERE r.m IS NULL
     * J11: SELECT * FROM X LEFT JOIN Y ON θ WHERE n = SELECT * FROM X INNER JOIN Y ON θ WHERE n, n never TRUE when Y is NULL
     * J12: SELECT * FROM X LEFT JOIN Y ON t = SELECT * FROM X INNER JOIN Y ON t, t always TRUE and Y not empty
     */
    protected void outerJoinSimplification() throws SQLException {
        String theta = theta();
        String select = "SELECT " + cols(both());
        int variant = pick(3);
        if (variant == 0) {
            String narrow = "SELECT " + cols(this.left.columns) + from(this.left);
            equal("J10", this.left.columns, narrow + " WHERE NOT " + exists(theta),
                    narrow + " LEFT JOIN (SELECT " + star(this.right) + ", 1 AS srs_m FROM " + this.right.from + " r) r ON " + theta + " WHERE r.srs_m IS NULL");
        } else if (variant == 1) {
            String n = nullRejecting(this.right, this.left.columns);
            n = Randomly.getBoolean() ? n : and(n, predicate(both()));
            equal("J11", both(), select + join("LEFT", theta) + " WHERE " + n, select + join("INNER", theta) + " WHERE " + n);
        } else {
            String c = col(Randomly.fromList(both()));
            String p = predicate(both());
            String always = Randomly.fromOptions("TRUE", "1 = 1", c + " IS NULL OR " + c + " IS NOT NULL", or(or(p, not(p)), "(" + p + ") IS NULL"));
            String y = nonEmptyBase(this.right) ? this.right.from
                    : "(SELECT " + star(this.right) + " FROM " + this.right.from + " r UNION ALL SELECT " + nulls(this.right.columns, 0) + ")";
            equal("J12", both(), select + from(this.left) + " LEFT JOIN " + y + " r ON " + always, select + from(this.left) + " INNER JOIN " + y + " r ON " + always);
        }
    }

    /**
     * Rule 12, outer-join intersection (J13); the marker columns keep padded rows apart.
     * (SELECT * FROM X' LEFT JOIN Y' ON θ) INTERSECT ALL (SELECT * FROM X' RIGHT JOIN Y' ON θ) = SELECT * FROM X' INNER JOIN Y' ON θ,
     * X' = (SELECT X.*, 1 AS m FROM X), Y' = (SELECT Y.*, 1 AS m FROM Y)
     */
    protected void outerJoinIntersection() throws SQLException {
        String theta = theta();
        int width = both().size();
        List<Column> out = new ArrayList<>(both());
        out.addAll(Arrays.asList(null, null));
        String select = "SELECT " + cols(both()) + ", l.srs_m AS f" + width + ", r.srs_m AS f" + (width + 1) + " FROM (SELECT l.*, 1 AS srs_m FROM " + this.left.from + " l) l ";
        String y = " JOIN (SELECT r.*, 1 AS srs_m FROM " + this.right.from + " r) r ON " + theta;
        this.closed = true;
        relate("J13", Form.INTERSECT, out, list(select + "INNER" + y), list(select + "LEFT" + y, select + "RIGHT" + y));
    }

    /**
     * Rule 13, semi/anti disjointness (J14): no row is returned by both
     * SELECT * FROM X WHERE EXISTS (SELECT 1 FROM Y WHERE θ) and SELECT * FROM X WHERE NOT EXISTS (SELECT 1 FROM Y WHERE θ).
     */
    protected void semiAntiDisjointness() throws SQLException {
        String select = "SELECT " + cols(this.left.columns) + from(this.left) + " WHERE ";
        String match = exists(theta());
        relate("J14", Form.DISJOINT, this.left.columns, list(select + match), list(select + "NOT " + match));
    }

    /**
     * Rule 14, semi/anti partition (J15):
     * SELECT * FROM X = (SELECT * FROM X WHERE EXISTS (SELECT 1 FROM Y WHERE θ)) UNION ALL (SELECT * FROM X WHERE NOT EXISTS (...)).
     */
    protected void semiAntiPartition() throws SQLException {
        String all = "SELECT " + cols(this.left.columns) + from(this.left);
        String match = exists(theta());
        relate("J15", Form.UNION, this.left.columns, list(all), list(all + " WHERE " + match, all + " WHERE NOT " + match));
    }

    /**
     * Rule 15, outer-join decomposition (J16-J18; J17 and J18 need FULL JOIN).
     * J16: SELECT * FROM X LEFT JOIN Y ON θ = (SELECT * FROM X INNER JOIN Y ON θ) UNION ALL (SELECT X.*, NULL.. FROM X WHERE NOT EXISTS (...))
     * J17: SELECT * FROM X FULL JOIN Y ON θ = (SELECT * FROM X LEFT JOIN Y ON θ) UNION ALL (SELECT NULL.., Y.* FROM Y WHERE NOT EXISTS (...))
     * J18: (X LEFT JOIN Y ON θ) UNION ALL (X RIGHT JOIN Y ON θ) = (X FULL JOIN Y ON θ) UNION ALL (X INNER JOIN Y ON θ)
     */
    protected void outerJoinDecomposition() throws SQLException {
        int variant = fullJoin() ? pick(3) : 0;
        String theta = theta();
        if (variant > 0 && fullJoinNeedsEquality()) {
            Column[] pair = keyPair(false);
            String equality = col(pair[0]) + " = " + col(pair[1]);
            theta = Randomly.getBoolean() ? equality : and(equality, theta);
        }
        String select = "SELECT " + cols(both());
        int width = this.left.columns.size();
        if (variant == 0) {
            relate("J16", Form.UNION, both(), list(select + join("LEFT", theta)),
                    list(select + join("INNER", theta), "SELECT " + cols(this.left.columns) + ", " + nulls(this.right.columns, width) + from(this.left) + " WHERE NOT " + exists(theta)));
        } else if (variant == 1) {
            String rightOnly = "SELECT " + nulls(this.left.columns, 0) + ", " + IntStream.range(0, this.right.columns.size()).mapToObj(i -> col(this.right.columns.get(i)) + " AS f" + (width + i))
                    .collect(Collectors.joining(", ")) + from(this.right) + " WHERE NOT EXISTS (SELECT 1 FROM " + this.left.from + " l WHERE " + theta + ")";
            relate("J17", Form.UNION, both(), list(select + join("FULL", theta)), list(select + join("LEFT", theta), rightOnly));
        } else {
            relate("J18", Form.UNION, both(), list(select + join("LEFT", theta), select + join("RIGHT", theta)), list(select + join("FULL", theta), select + join("INNER", theta)));
        }
    }

    /**
     * Rule 16, join reassociation (J19-J21); θ1 reads X and Y, θ2 reads Y and Z.
     * J19: (X INNER JOIN Y ON θ1) INNER JOIN Z ON θ2 = X INNER JOIN (Y INNER JOIN Z ON θ2) ON θ1
     *      [= Z STRAIGHT_JOIN Y ON θ2 STRAIGHT_JOIN X ON θ1] = FROM X, Y, Z WHERE θ1 AND θ2
     * J20: (X INNER JOIN Y ON θ1) LEFT JOIN Z ON θ2 = X INNER JOIN (Y LEFT JOIN Z ON θ2) ON θ1
     * J21: (X LEFT JOIN Y ON θ1) LEFT JOIN Z ON θ2 = X LEFT JOIN (Y LEFT JOIN Z ON θ2) ON θ1, θ2 never TRUE when Y is NULL
     */
    protected void joinReassociation() throws SQLException {
        if (rows(this.left) * rows(this.right) * rows(this.extra) > 2000000L) {
            throw new IgnoreMeException("INPUTS_TOO_LARGE");
        }
        List<Column> yz = concat(this.right.columns, this.extra.columns);
        List<Column> all = concat(both(), this.extra.columns);
        String select = "SELECT " + cols(all) + " FROM ";
        String x = this.left.from + " l";
        String y = this.right.from + " r";
        String z = this.extra.from + " z";
        String theta1 = theta();
        int variant = pick(3);
        String theta2 = variant == 2 ? and(nullRejecting(this.right, this.extra.columns), tree(yz, 1, false)) : tree(yz, 1 + pick(2), false);
        if (variant == 0) {
            List<String> forms = list(select + x + " INNER JOIN " + y + " ON " + theta1 + " INNER JOIN " + z + " ON " + theta2,
                    select + x + " INNER JOIN (" + y + " INNER JOIN " + z + " ON " + theta2 + ") ON " + theta1);
            String reversed = straightJoin() ? " STRAIGHT_JOIN " : " INNER JOIN ";
            forms.add(select + z + reversed + y + " ON " + theta2 + reversed + x + " ON " + theta1);
            forms.add(select + x + ", " + y + ", " + z + " WHERE " + and(theta1, theta2));
            equal("J19", all, forms.toArray(new String[0]));
        } else {
            String outer = variant == 1 ? " INNER JOIN " : " LEFT JOIN ";
            equal(variant == 1 ? "J20" : "J21", all, select + x + outer + y + " ON " + theta1 + " LEFT JOIN " + z + " ON " + theta2,
                    select + x + outer + "(" + y + " LEFT JOIN " + z + " ON " + theta2 + ") ON " + theta1);
        }
    }

    // ------------------------------------------------------------------------------------------ Predicate layer

    /** A random AND/OR tree over the given number of atoms; one node in ten is negated. */
    protected String tree(List<Column> scope, int atoms, boolean safe) {
        if (scope.isEmpty()) {
            throw new IgnoreMeException("NO_COLUMNS");
        }
        return SRSProSupport.tree(atoms, () -> atom(scope, safe));
    }

    /**
     * Picks {@code arity} predicates over the scope. Unless drawn raw, eight candidates are evaluated on 32 rows of
     * the given FROM clause and the combination that populates the most parts is kept (non-vacuity).
     */
    protected List<String> choose(List<Column> scope, int arity, String from, String where) throws SQLException {
        boolean raw = chance(rawPredicateProbability());
        List<String> candidates = Stream.generate(() -> predicate(scope)).limit(raw ? arity : CANDIDATES).collect(Collectors.toList());
        return raw ? candidates : SRSProSupport.choose(candidates, arity, sample -> probe(sample, from, where));
    }

    /**
     * A pair φ ≡ ψ with the same truth value on every row, built by one identity of P1-P23 from predicates p, q, r
     * and comparison operands a, b, v, w, and returned with the identity's ID. The identities hold anywhere in a
     * predicate (level K), so the pair may be nested under NOT, AND or OR.
     */
    protected String[] equivalent(List<Column> scope, String from, boolean safe) throws SQLException {
        List<String> chosen = safe ? Arrays.asList(tree(scope, 1, true), tree(scope, 1, true), tree(scope, 1, true)) : choose(scope, 3, from, null);
        String p = chosen.get(0);
        String q = chosen.get(1);
        String r = chosen.get(2);
        String[] o = comparison(scope);
        String a = o[0];
        String b = o[1];
        String v = o[2];
        String w = o[3];
        String t = is(p, "TRUE");
        String[][] inverse = { { "<", ">=" }, { "<=", ">" }, { ">", "<=" }, { ">=", "<" }, { "=", "<>" }, { "<>", "=" } };
        String[] pair = Randomly.fromOptions(inverse);
        String[] e;
        switch (pick(34)) {
        case 0: e = new String[] { and(p, q), and(q, p), "P1" }; break;
        case 1: e = new String[] { or(p, q), or(q, p), "P2" }; break;
        case 2: e = new String[] { and(and(p, q), r), and(p, and(q, r)), "P3" }; break;
        case 3: e = new String[] { or(or(p, q), r), or(p, or(q, r)), "P4" }; break;
        case 4: e = new String[] { and(p, p), p, "P5" }; break;
        case 5: e = new String[] { or(p, p), p, "P6" }; break;
        case 6: e = new String[] { and(p, or(p, q)), p, "P7" }; break;
        case 7: e = new String[] { or(p, and(p, q)), p, "P8" }; break;
        case 8: e = new String[] { and(p, or(q, r)), or(and(p, q), and(p, r)), "P9" }; break;
        case 9: e = new String[] { or(p, and(q, r)), and(or(p, q), or(p, r)), "P10" }; break;
        case 10: e = new String[] { not(and(p, q)), or(not(p), not(q)), "P11" }; break;
        case 11: e = new String[] { not(or(p, q)), and(not(p), not(q)), "P12" }; break;
        case 12: e = new String[] { not(not(p)), p, "P13" }; break;
        case 13: e = new String[] { and(and(p, not(p)), or(q, not(q))), and(p, not(p)), "P14" }; break;
        case 14: e = new String[] { Randomly.getBoolean() ? and(p, "TRUE") : or(p, "FALSE"), p, "P15" }; break;
        case 15: e = new String[] { is(and(p, q), "TRUE"), and(is(p, "TRUE"), is(q, "TRUE")), "P16" }; break;
        case 16: e = new String[] { is(or(p, q), "TRUE"), or(is(p, "TRUE"), is(q, "TRUE")), "P16" }; break;
        case 17: e = new String[] { is(not(p), "TRUE"), is(p, "FALSE"), "P16" }; break;
        case 18: e = new String[] { is(and(p, q), "FALSE"), or(is(p, "FALSE"), is(q, "FALSE")), "P17" }; break;
        case 19: e = new String[] { is(or(p, q), "FALSE"), and(is(p, "FALSE"), is(q, "FALSE")), "P17" }; break;
        case 20: e = new String[] { is(not(p), "FALSE"), is(p, "TRUE"), "P17" }; break;
        case 21: e = new String[] { or(t, not(t)), "TRUE", "P18" }; break;
        case 22: e = new String[] { and(t, not(t)), "FALSE", "P18" }; break;
        case 23: e = new String[] { is(t, "TRUE"), t, "P18" }; break;
        case 24: e = new String[] { is(t, "FALSE"), not(t), "P18" }; break;
        case 25: e = new String[] { and(is(p, "TRUE"), is(p, "FALSE")), "FALSE", "P19" }; break;
        case 26: e = new String[] { is(p, "UNKNOWN"), and(not(is(p, "TRUE")), not(is(p, "FALSE"))), "P19" }; break;
        case 27: e = new String[] { "(" + p + ") IS NULL", is(p, "UNKNOWN"), "P19" }; break;
        case 28: e = new String[] { not(a + " " + pair[0] + " " + b), a + " " + pair[1] + " " + b, "P20" }; break;
        case 29: e = new String[] { a + " BETWEEN " + v + " AND " + w, a + " >= " + v + " AND " + a + " <= " + w, "P21" }; break;
        case 30: e = new String[] { a + " NOT BETWEEN " + v + " AND " + w, a + " < " + v + " OR " + a + " > " + w, "P21" }; break;
        case 31: e = new String[] { a + " IN (" + v + ", " + w + ", " + b + ")", a + " = " + v + " OR " + a + " = " + w + " OR " + a + " = " + b, "P22" }; break;
        case 32: e = new String[] { a + " NOT IN (" + v + ", " + w + ")", a + " <> " + v + " AND " + a + " <> " + w, "P22" }; break;
        default: e = new String[] { a + " " + nullSafe() + " " + b, or(a + " = " + b + " AND " + a + " IS NOT NULL AND " + b + " IS NOT NULL", a + " IS NULL AND " + b + " IS NULL"), "P23" };
        }
        if (pick(3) == 0) {
            String context = tree(scope, 1, safe);
            int nesting = pick(3);
            for (int i = 0; i < 2; ++i) {
                e[i] = nesting == 0 ? not(e[i]) : nesting == 1 ? and(e[i], context) : or(context, e[i]);
            }
        }
        return e;
    }

    /** p itself or a level-K rewrite of it (P5, P6, P13, P15), used where a rule writes p a second time (Proposition 3(1)). */
    protected static String alt(String p) {
        switch (pick(10)) {
        case 0: return and(p, p);
        case 1: return or(p, p);
        case 2: return not(not(p));
        case 3: return and(p, "TRUE");
        case 4: return or(p, "FALSE");
        default: return p;
        }
    }

    /** Operands of the order rules: a column, a column of the same type or a literal, and two literals of the column's type. */
    protected String[] comparison(List<Column> scope) {
        Column a = Randomly.fromList(scope);
        List<Column> peers = scope.stream().filter(b -> b != a && b.type.equals(a.type)).collect(Collectors.toList());
        String v = literal(a, true);
        return new String[] { col(a), peers.isEmpty() || Randomly.getBoolean() ? v : col(Randomly.fromList(peers)), v, literal(a, true) };
    }

    /** Two predicates that are never TRUE on the same row: complements, or opposite tests of one operand under two contexts. */
    protected String[] opposite(List<Column> scope) {
        String[] o = comparison(scope);
        String p = predicate(scope);
        List<String[]> tests = list(new String[] { " IS NULL", " IS NOT NULL" }, new String[] { " > " + o[1], " <= " + o[1] }, new String[] { " < " + o[1], " >= " + o[1] },
                new String[] { " = " + o[1], " <> " + o[1] });
        tests.addAll(oppositeTests(o));
        tests.add(new String[] { " IN (" + o[2] + ", " + o[3] + ")", " NOT IN (" + o[2] + ", " + o[3] + ")" });
        int test = pick(tests.size() + 3);
        return test >= tests.size() ? new String[] { p, not(p) } : new String[] { and(p, o[0] + tests.get(test)[0]), and(predicate(scope), o[0] + tests.get(test)[1]) };
    }

    /** A condition on a column of the table that is never TRUE when the column is NULL, optionally against the other columns. */
    protected String nullRejecting(Table table, List<Column> others) {
        Column b = Randomly.fromList(table.columns);
        String c = col(b);
        List<Column> peers = others.stream().filter(a -> a.type.equals(b.type)).collect(Collectors.toList());
        String v = peers.isEmpty() || Randomly.getBoolean() ? literal(b, false) : col(Randomly.fromList(peers));
        return Randomly.fromOptions(c + " IS NOT NULL", c + " " + Randomly.fromOptions("=", "<>", "<", "<=", ">", ">=") + " " + v, c + " IN (" + v + ", " + literal(b, false) + ")",
                c + " BETWEEN " + literal(b, false) + " AND " + literal(b, false), c + " NOT IN (" + literal(b, false) + ")");
    }

    /** A context condition, written directly or as EXISTS (SELECT COUNT(*) HAVING c). */
    protected String context(List<Column> scope) {
        String c = predicate(scope);
        return pick(4) == 0 ? "EXISTS (SELECT COUNT(*) HAVING " + c + ")" : c;
    }

    // ---------------------------------------------------------------------------------------------- Propagation

    protected void equal(String ids, List<Column> out, String... queries) throws SQLException {
        for (int i = 1; i < queries.length; ++i) {
            relate(ids, Form.EQUAL, out, list(queries[i - 1]), list(queries[i]));
        }
    }

    /**
     * Entry point of every rule. EQUAL and UNION state that the UNION ALL of the left queries equals that of the right
     * ones, INTERSECT that left[0] = right[0] INTERSECT ALL right[1], DISJOINT that left[0] and right[0] share no row.
     * The relation is checked after synthesis and, for every second family, again after propagation. out describes
     * the result columns f0..: the source column, or null for a computed value.
     */
    protected void relate(String ids, Form form, List<Column> out, List<String> left, List<String> right) throws SQLException {
        this.ids = ids;
        verify(form == Form.INTERSECT ? Check.INTERSECTION : form == Form.DISJOINT ? Check.DISJOINT : Check.BAG, "SYNTHESIS", left, right);
        if (form != Form.DISJOINT && chance(25) && refine(form, out, left, right)) {
            return;
        }
        if (Randomly.getBoolean()) {
            propagate(form, out, left, right);
        }
    }

    /**
     * Refinement (Proposition 3(2)): applies a rule whose fragments filter each row on its own (P27, P28 or P30) to the
     * fragments of the rule just checked, so that each part of one rule splits by the parts of the other, checks the
     * relation over the pairs of parts and, for every second family, propagates it. With W the UNION ALL of either side:
     * EQUAL or UNION with P27/P28: σ_b1(W) INTERSECT ALL σ_b2(R) = σ_{b1∧b2}(R) for any query R of the family
     *   (e.g., P28 refines J15 into σ_{a>=v}(X) ∩ σ_{a<=v}(X ⋉ Y) = σ_{a=v}(X ⋉ Y))
     * INTERSECT (L = R0 ∩ R1) with P27/P28: σ_{b1∧b2}(L) = σ_b1(R0) INTERSECT ALL σ_b2(R1)
     * EQUAL or UNION with P30: some queries of the family split into their parts WHERE p, WHERE NOT (p), WHERE (p) IS UNKNOWN
     * The filters read the output columns, so they apply to every rule alike. The intersections need faithful columns,
     * as a bag intersection matches rows by their reported values. Returns false if no filter can read the output.
     */
    private boolean refine(Form form, List<Column> out, List<String> left, List<String> right) throws SQLException {
        List<Column> known = out.stream().filter(c -> c != null && !c.lossy).collect(Collectors.toList());
        if (known.isEmpty()) {
            return false;
        }
        String base = this.ids;
        boolean intersect = faithful(out) && (form == Form.INTERSECT || Randomly.getBoolean());
        if (form == Form.INTERSECT && !intersect) {
            return false;
        }
        Form refined;
        List<String> l;
        List<String> r;
        if (intersect) {
            String[] b;
            if (Randomly.getBoolean()) {
                String[] o = comparison(known);
                b = new String[] { o[0] + " >= " + o[1], o[0] + " <= " + o[1], o[0] + " = " + o[1] };
                this.ids = base + "*P28";
            } else {
                String p = predicate(known);
                String q = predicate(known);
                b = new String[] { p, q, and(p, q) };
                this.ids = base + "*P27";
            }
            if (Randomly.getBoolean()) {
                b = new String[] { b[1], b[0], b[2] };
            }
            if (form == Form.INTERSECT) {
                l = list(where(left.get(0), b[2], out));
                r = list(where(right.get(0), b[0], out), where(right.get(1), b[1], out));
            } else {
                // R is a sub-bag of the UNION ALL W of either side; W is taken from the side that R is not on, if it can be
                boolean fromLeft = Randomly.getBoolean();
                String part = Randomly.fromList(fromLeft ? left : right);
                List<String> whole = fromLeft ? right : left;
                String w = whole.size() == 1 ? whole.get(0) : unionAll(whole);
                l = list(where(part, b[2], out));
                r = Randomly.getBoolean() ? list(where(w, b[0], out), where(part, b[1], out)) : list(where(part, b[1], out), where(w, b[0], out));
            }
            refined = Form.INTERSECT;
            this.closed = true;
        } else {
            String p = predicate(known);
            String[] parts = { p, not(p), is(p, "UNKNOWN") };
            int forced = pick(left.size() + right.size());
            l = split(left, parts, out, forced);
            r = split(right, parts, out, forced - left.size());
            refined = Form.UNION;
            this.ids = base + "*P30";
        }
        verify(refined == Form.INTERSECT ? Check.INTERSECTION : Check.BAG, "REFINE", l, r);
        if (Randomly.getBoolean()) {
            propagate(refined, out, l, r);
        }
        return true;
    }

    /** The queries with each one either kept or replaced by its filtered parts; the query at index forced is always split. */
    private List<String> split(List<String> queries, String[] parts, List<Column> out, int forced) {
        List<String> result = new ArrayList<>();
        for (int i = 0; i < queries.size(); ++i) {
            if (i == forced || Randomly.getBoolean()) {
                for (String part : parts) {
                    result.add(where(queries.get(i), part, out));
                }
            } else {
                result.add(queries.get(i));
            }
        }
        return result;
    }

    /** The query filtered on its output by a predicate written over the source columns given by out. */
    private String where(String query, String p, List<Column> out) {
        return "SELECT t.* FROM (" + query + ") t WHERE " + onOutput(p, out, "t");
    }

    /**
     * Propagation (Section III-C): extends every query of the family by the same shared operations, in execution
     * order, and checks the relation that Proposition 4 and the propagation table of the paper yield.
     * join with Z, WHERE, SELECT list: kept by every form (the SELECT list only by equivalence and union); each side
     *   may write the WHERE predicate in its own equivalent form (Proposition 3(1))
     * DISTINCT: kept; a union becomes a set union
     * GROUP BY + COUNT/MIN/MAX/SUM: kept by equivalence; a union holds per key (counts and sums add, MIN and MAX combine)
     * global COUNT/MIN/MAX/SUM: as GROUP BY with no key
     * HAVING on any aggregate value, expressions over aggregate values: kept by equivalence; a union is first
     *   reconstructed, or its HAVING compares the values combined per key
     * ORDER BY + LIMIT: kept by equivalence as a sequence; union and intersection are first reconstructed
     * A disjoint pair keeps any restriction, and each side may receive its own (Proposition 3(3)); aggregation ends it.
     * An equivalence that the last operation leaves between single queries may start up to two further rounds, which
     * group, remove duplicates or order (the output of an operation has no column types for WHERE or joins).
     */
    protected void propagate(Form form, List<Column> synthesized, List<String> left, List<String> right) throws SQLException {
        propagate(form, synthesized, left, right, "CHAIN", 0);
    }

    private void propagate(Form form, List<Column> synthesized, List<String> left, List<String> right, String prefix, int round) throws SQLException {
        StringBuilder path = new StringBuilder(prefix);
        String[] block = { "SELECT s.* FROM (", ") s" };
        String[] where = new String[2];
        String family = String.join(" ", left) + " " + String.join(" ", right);
        if (!chain(family, synthesized)) {
            return;
        }
        List<Column> rows = round == 0 ? rowLevel(form, synthesized, block, where, path, semiJoinStep(family)) : synthesized;
        List<String> l = left.stream().map(query -> fill(block[0] + query + block[1], where[0])).collect(Collectors.toList());
        List<String> r = right.stream().map(query -> fill(block[0] + query + block[1], where[1])).collect(Collectors.toList());
        int width = rows.size();
        if (form == Form.DISJOINT) {
            String a = restrict(l.get(0), rows);
            String b = restrict(r.get(0), rows);
            verify(Check.DISJOINT, path + ">RESTRICT", list(a), list(b));
            if (faithful(rows)) {
                String common = setOp(a, "INTERSECT", b);
                ComparatorHelper.assumeResultSetIsEmpty(execute(path + ">INTERSECT", common), label(path + ">INTERSECT", common), this.state);
            }
            return;
        }
        int operation = round == 0 ? pick(6) : 1 + pick(5);
        // an expression over aggregate values needs single queries, so a union that receives one is reconstructed first
        boolean expression = (operation == 2 || operation == 3) && chance(25);
        boolean reconstruct = form == Form.UNION && (operation >= 4 || expression || Randomly.getBoolean())
                || form == Form.INTERSECT && this.closed && operation >= 2 && reconstructIntersection(rows);
        if (form == Form.INTERSECT && operation == 1 && this.closed && Randomly.getBoolean()) {
            verify(Check.BAG, path + ">DISTINCT>INTERSECT", list(distinct(l.get(0), rows)), list(keyed(setOp(r.get(0), "INTERSECT", r.get(1)), rows)));
            return;
        }
        List<Column> out = reconstruct && form == Form.INTERSECT ? keyless(rows) : rows;
        if (reconstruct) {
            l = list(form == Form.UNION ? unionAll(l) : keyed(l.get(0), rows));
            r = list(form == Form.UNION ? unionAll(r) : keyed(setOp(r.get(0), "INTERSECT ALL", r.get(1)), rows));
            form = Form.EQUAL;
            path.append(">RECONSTRUCT");
        }
        boolean single = form == Form.EQUAL;
        expression &= single;
        Check check = form == Form.INTERSECT ? Check.INTERSECTION : Check.BAG;
        if (form == Form.INTERSECT) {
            operation %= 2;
        }
        // the single queries that the last operation leaves, and their output, for a further round
        String nextLeft = null;
        String nextRight = null;
        List<Column> next = null;
        if (operation == 0) {
            verify(check, path.toString(), l, r);
        } else if (operation == 1) {
            List<String> dl = distinct(l, out);
            List<String> dr = distinct(r, out);
            verify(form == Form.UNION ? Check.SET : check, path + ">DISTINCT", dl, dr);
            if (single) {
                nextLeft = dl.get(0);
                nextRight = dr.get(0);
                next = keyless(out);
            }
        } else if (operation == 2) {
            List<Integer> keys = Randomly.nonEmptySubset(IntStream.range(0, width).boxed().collect(Collectors.toList()), 1 + pick(Math.min(width, 2)));
            List<Integer> values = IntStream.range(0, width).filter(i -> !keys.contains(i) && out.get(i) != null && !out.get(i).lossy && isNumeric(out.get(i))).boxed().collect(Collectors.toList());
            int value = values.isEmpty() || Randomly.getBoolean() ? -1 : Randomly.fromList(values);
            Column valued = value < 0 ? null : out.get(value);
            String kinds = value < 0 ? "+" : isInteger(valued) ? "+<>+" : "+<>";
            List<Column> onlyKeys = IntStream.range(0, width).mapToObj(i -> keys.contains(i) && out.get(i) != null && !out.get(i).lossy ? out.get(i) : null).collect(Collectors.toList());
            List<Column> keyColumns = onlyKeys.stream().filter(c -> c != null).collect(Collectors.toList());
            int having = pick(3);
            String onKeys = having == 1 && !keyColumns.isEmpty() ? " HAVING " + onOutput(tree(keyColumns, 1, true), onlyKeys, "s") : "";
            // HAVING on one aggregate value (COUNT(*), MIN, MAX or SUM): written directly on a single query and on the
            // values combined per key over several ones
            int target = having == 2 ? pick(kinds.length()) : -1;
            String test = target < 0 ? null : " " + Randomly.fromOptions(">", ">=", "=", "<=") + " " + (target == 0 ? String.valueOf(pick(3)) : bound(valued));
            String direct = test == null ? "" : " HAVING " + (target == 0 ? "COUNT(*)" : AGGREGATES[target] + "(s.f" + value + ")") + test;
            String extra = expression ? aggregateExpression(valued, value < 0 ? pick(width) : value) : null;
            List<String> gl = new ArrayList<>();
            List<String> gr = new ArrayList<>();
            for (String query : l) {
                gl.add(grouped(query, out, keys, value, onKeys + (l.size() == 1 ? direct : ""), extra));
            }
            for (String query : r) {
                gr.add(grouped(query, out, keys, value, onKeys + (r.size() == 1 ? direct : ""), extra));
            }
            path.append(">GROUP").append(having == 0 ? "" : ">HAVING").append(extra == null ? "" : ">EXPR");
            if (single || test != null) {
                String limit = Randomly.getBoolean() ? null : " LIMIT " + (1 + pick(10));
                String ql = regroup(gl, keys.size(), kinds, target, test);
                String qr = regroup(gr, keys.size(), kinds, target, test);
                int columns = keys.size() + kinds.length() + (extra == null ? 0 : 1);
                if (limit == null) {
                    verify(Check.BAG, path.toString(), list(ql), list(qr));
                } else {
                    ql = ordered(ql, columns, limit);
                    qr = ordered(qr, columns, limit);
                    verify(Check.SEQUENCE, path + ">ORDER>LIMIT", list(ql), list(qr));
                }
                if (single) {
                    nextLeft = ql;
                    nextRight = qr;
                    next = concat(keyless(keys.stream().map(out::get).collect(Collectors.toList())), Collections.nCopies(columns - keys.size(), (Column) null));
                }
            } else {
                verifyValues(path.toString(), gl, gr, keys.size(), kinds);
            }
        } else if (operation == 3) {
            int column = pick(width);
            Column aggregated = out.get(column);
            boolean numeric = aggregated != null && isNumeric(aggregated);
            boolean integer = isInteger(aggregated);
            String s = "s.f" + column;
            List<String> select = list("COUNT(*)", "COUNT(" + s + ")");
            if (numeric) {
                select.add("MIN(" + s + ")");
                select.add("MAX(" + s + ")");
            }
            if (integer) {
                select.add("SUM(" + s + ")");
            }
            String kinds = "++" + (numeric ? "<>" : "") + (integer ? "+" : "");
            if (single && countDistinctStep()) {
                select.add("COUNT(DISTINCT " + s + ")");
            }
            if (expression) {
                select.add(aggregateExpression(aggregated, column));
            }
            String aggregate = "SELECT " + IntStream.range(0, select.size()).mapToObj(i -> select.get(i) + " AS f" + i).collect(Collectors.joining(", "));
            String suffix = ") s" + (single && Randomly.getBoolean() ? " HAVING " + aggregateTest(aggregated, column) : "");
            List<String> al = l.stream().map(query -> aggregate + " FROM (" + query + suffix).collect(Collectors.toList());
            List<String> ar = r.stream().map(query -> aggregate + " FROM (" + query + suffix).collect(Collectors.toList());
            path.append(">AGGREGATE").append(expression ? ">EXPR" : "");
            if (single) {
                verify(Check.BAG, path.toString(), al, ar);
                nextLeft = al.get(0);
                nextRight = ar.get(0);
                next = Collections.nCopies(select.size(), (Column) null);
            } else {
                verifyValues(path.toString(), al, ar, 0, kinds);
            }
        } else {
            String limit = " LIMIT " + (1 + pick(10)) + (Randomly.getBoolean() ? "" : " OFFSET " + pick(3));
            String ql = ordered(operation == 4 ? l.get(0) : distinct(l.get(0), out), width, limit);
            String qr = ordered(operation == 4 ? r.get(0) : distinct(r.get(0), out), width, limit);
            verify(Check.SEQUENCE, path + (operation == 4 ? "" : ">DISTINCT") + ">ORDER>LIMIT", list(ql), list(qr));
            nextLeft = ql;
            nextRight = qr;
            next = operation == 4 ? out : keyless(out);
        }
        if (nextLeft != null && round < 2 && chance(25)) {
            propagate(Form.EQUAL, next, list(nextLeft), list(nextRight), path + ">CHAIN", round + 1);
        }
    }

    private static final String[] AGGREGATES = { "COUNT", "MIN", "MAX", "SUM" };

    /** A constant for a comparison with an aggregate value of the column: a literal of its type, or 0. */
    private String bound(Column column) {
        return Randomly.getBoolean() ? literal(column, true) : "0";
    }

    /**
     * An expression over the aggregate values of s.f&lt;index&gt;, for the SELECT list of the aggregate; MIN, MAX and
     * SUM only when the column is known to be numeric (SUM only over integers, which add exactly). There is no
     * division and no sign-sensitive function: MIN and MAX of a floating column may be 0.0 on one side and -0.0 on
     * the other.
     */
    private String aggregateExpression(Column column, int index) {
        String s = "s.f" + index;
        List<String> options = list("COUNT(*) = 0", "COUNT(" + s + ") < COUNT(*)", "MIN(" + s + ") IS NULL");
        if (column != null && isNumeric(column)) {
            options.add("MAX(" + s + ") >= " + bound(column));
        }
        if (isInteger(column)) {
            options.add("SUM(" + s + ") > " + bound(column));
            options.add("CASE WHEN SUM(" + s + ") > " + bound(column) + " THEN 1 ELSE 0 END");
            options.add("COALESCE(SUM(" + s + "), 0) + " + bound(column));
        }
        return Randomly.fromList(options);
    }

    /** A HAVING test of one aggregate value of s.f&lt;index&gt; (COUNT(*), COUNT, MIN, MAX or SUM) against a constant. */
    private String aggregateTest(Column column, int index) {
        String s = "s.f" + index;
        String operator = " " + Randomly.fromOptions(">", ">=", "=", "<=") + " ";
        List<String> options = list("COUNT(*)" + operator + pick(3), "COUNT(" + s + ")" + operator + pick(3));
        if (column != null && isNumeric(column)) {
            options.add(Randomly.fromOptions("MIN", "MAX") + "(" + s + ")" + operator + bound(column));
        }
        if (isInteger(column)) {
            options.add("SUM(" + s + ")" + operator + bound(column));
        }
        return Randomly.fromList(options);
    }

    private static String fill(String query, String predicate) {
        return predicate == null ? query : query.replace(HOLE, predicate);
    }

    /**
     * The row-level steps of a chain, which every form keeps: a join with the common input Z (inner, left, EXISTS or
     * NOT EXISTS, the queries on the preserved side), a WHERE filter, and a SELECT list that keeps some columns.
     * block receives the text before and after each query; the result describes the new output columns. semi allows
     * the EXISTS forms. The WHERE predicate stands in block as HOLE, and where receives its form for the left and for
     * the right queries: p and alt(p), or the two halves of an equivalent() pair.
     */
    private List<Column> rowLevel(Form form, List<Column> out, String[] block, String[] where, StringBuilder path, boolean semi) throws SQLException {
        List<Column> known = out.stream().filter(c -> c != null && !c.lossy).collect(Collectors.toList());
        int width = out.size();
        if (!known.isEmpty() && known.stream().noneMatch(c -> c.table == this.extra) && chance(25)) {
            String theta = onOutput(tree(concat(known, this.extra.columns), 1 + pick(2), false), out, "s");
            int kind = pick(semi ? 4 : 2);
            if (kind < 2) {
                block[0] = "SELECT s.*" + IntStream.range(0, this.extra.columns.size()).mapToObj(i -> ", " + value(this.extra.columns.get(i)) + " AS f" + (width + i)).collect(Collectors.joining()) + " FROM (";
                block[1] += (kind == 0 ? " INNER JOIN " : " LEFT JOIN ") + this.extra.from + " z ON " + theta;
                out = concat(out, this.extra.columns);
            } else {
                block[1] += " WHERE " + (kind == 2 ? "" : "NOT ") + "EXISTS (SELECT 1 FROM " + this.extra.from + " z WHERE " + theta + ")";
            }
            path.append(">JOIN");
        }
        if (!known.isEmpty() && Randomly.getBoolean()) {
            String[] forms = equivalentForms(known);
            block[1] += (block[1].contains(" WHERE ") ? " AND (" : " WHERE (") + HOLE + ")";
            where[0] = onOutput(forms[0], out, "s");
            where[1] = onOutput(forms[1], out, "s");
            path.append(">WHERE");
        }
        if ((form == Form.EQUAL || form == Form.UNION) && chance(25)) {
            List<Integer> kept = Randomly.nonEmptySubset(IntStream.range(0, out.size()).boxed().collect(Collectors.toList()));
            block[0] = "SELECT " + IntStream.range(0, kept.size()).mapToObj(i -> "p.f" + kept.get(i) + " AS f" + i).collect(Collectors.joining(", ")) + " FROM (" + block[0];
            block[1] += ") p";
            out = kept.stream().map(out::get).collect(Collectors.toList());
            path.append(">SELECT");
        }
        return out;
    }

    /** A predicate and an equivalent form of it, in either order: p and alt(p), or the two halves of an equivalent() pair. */
    private String[] equivalentForms(List<Column> scope) throws SQLException {
        String[] pair;
        if (Randomly.getBoolean()) {
            String p = predicate(scope);
            pair = new String[] { p, alt(p) };
        } else {
            pair = equivalent(scope, null, true);
        }
        return Randomly.getBoolean() ? new String[] { pair[0], pair[1] } : new String[] { pair[1], pair[0] };
    }

    /** A further restriction of one side of a disjoint pair (Proposition 3(3)): its own filter, DISTINCT or LIMIT. */
    private String restrict(String query, List<Column> out) {
        List<Column> known = out.stream().filter(c -> c != null && !c.lossy).collect(Collectors.toList());
        int kind = pick(4);
        if (kind == 0 && !known.isEmpty()) {
            return "SELECT t.* FROM (" + query + ") t WHERE " + onOutput(predicate(known), out, "t");
        }
        return kind == 1 ? "SELECT DISTINCT t.* FROM (" + query + ") t" : kind == 2 ? "SELECT t.* FROM (" + query + ") t LIMIT " + (1 + pick(10)) : query;
    }

    /** DISTINCT over all columns, reported modulo ≡ so that either representative of a class matches. */
    protected String distinct(String query, List<Column> out) {
        return keyed("SELECT DISTINCT * FROM (" + query + ") s", out);
    }

    private List<String> distinct(List<String> queries, List<Column> out) {
        return queries.stream().map(query -> distinct(query, out)).collect(Collectors.toList());
    }

    /**
     * GROUP BY the key columns with COUNT(*) and, for a numeric value column, MIN, MAX and (integers only) SUM, then
     * the expression over aggregate values, if any; keys are reported modulo ≡.
     */
    private String grouped(String query, List<Column> out, List<Integer> keys, int value, String having, String expression) {
        int n = keys.size();
        String select = IntStream.range(0, n).mapToObj(i -> "s.f" + keys.get(i) + " AS f" + i).collect(Collectors.joining(", "));
        String aggregates = ", COUNT(*) AS f" + n + (value < 0 ? "" : ", MIN(s.f" + value + ") AS f" + (n + 1) + ", MAX(s.f" + value + ") AS f" + (n + 2)
                + (isInteger(out.get(value)) ? ", SUM(s.f" + value + ") AS f" + (n + 3) : ""));
        List<Column> shape = keys.stream().map(out::get).collect(Collectors.toList());
        shape.addAll(Collections.nCopies(value < 0 ? 1 : isInteger(out.get(value)) ? 4 : 3, (Column) null));
        if (expression != null) {
            aggregates += ", " + expression + " AS f" + shape.size();
            shape.add(null);
        }
        return keyed("SELECT " + select + aggregates + " FROM (" + query + ") s GROUP BY " + keys.stream().map(i -> "s.f" + i).collect(Collectors.joining(", ")) + having, shape);
    }

    /**
     * Combines the grouped queries of one side (Section III-C): adds up counts and sums and takes MIN and MAX per key
     * over their UNION ALL, then filters on the combined value number target by test, if any.
     */
    private String regroup(List<String> grouped, int keys, String kinds, int target, String test) {
        if (grouped.size() == 1) {
            return grouped.get(0);
        }
        String names = names("u", keys);
        String values = IntStream.range(0, kinds.length()).mapToObj(i -> combiner(kinds.charAt(i)) + "(u.f" + (keys + i) + ") AS f" + (keys + i)).collect(Collectors.joining(", "));
        return "SELECT " + names + ", " + values + " FROM (" + unionAll(grouped) + ") u GROUP BY " + names
                + (test == null ? "" : " HAVING " + combiner(kinds.charAt(target)) + "(u.f" + (keys + target) + ")" + test);
    }

    /** The aggregate that combines values of one kind over several results: '+' SUM, '&lt;' MIN, '&gt;' MAX. */
    private static String combiner(char kind) {
        return kind == '+' ? "SUM" : kind == '<' ? "MIN" : "MAX";
    }

    /** ORDER BY all columns (and the DBMS's tiebreak), so that ties occur only between identical rows, then the limit. */
    protected String ordered(String query, int width, String limit) {
        return "SELECT * FROM (" + query + ") o ORDER BY " + names("o", width) + tiebreak(width) + limit;
    }

    // ------------------------------------------------------------------------------------------ Results checking

    /** Results checking (Section III-D) on the rows that the queries of the two sides return. */
    protected void verify(Check check, String stage, List<String> left, List<String> right) throws SQLException {
        List<List<List<String>>> l = run(stage + ":L", left);
        List<List<List<String>>> r = run(stage + ":R", right);
        try {
            SRSProSupport.verify(check, l, r, label(stage + ":L", shown(left)), label(stage + ":R", shown(right)), this.state);
        } catch (AssertionError difference) {
            mismatch(check, left, right, l, r, difference);
        }
    }

    protected void verifyValues(String stage, List<String> left, List<String> right, int keys, String kinds) throws SQLException {
        SRSProSupport.verifyValues(run(stage + ":L", left), run(stage + ":R", right), keys, kinds, label(stage + ":L", shown(left)), label(stage + ":R", shown(right)), this.state);
    }

    /** The queries as executed (with the hint or switch the DBMS added), for the report. */
    protected String shown(List<String> queries) {
        return queries.stream().map(query -> this.executed.getOrDefault(query, query)).collect(Collectors.joining(" ;; "));
    }

    private List<List<List<String>>> run(String role, List<String> queries) throws SQLException {
        return SRSProSupport.run(role, queries, this::execute);
    }

    protected String label(String role, String query) {
        return "/* SRSPro rule=" + this.rule + " ids=" + this.ids + " role=" + role + " */ " + query;
    }

    // ---------------------------------------------------------------------------------------------- SQL helpers

    protected String theta() {
        return predicate(both());
    }

    protected List<Column> both() {
        return concat(this.left.columns, this.right.columns);
    }

    protected List<Column> scope(String theta) {
        return theta == null ? this.left.columns : both();
    }

    protected String source(String theta) {
        return theta == null ? from(this.left) : join("INNER", theta);
    }

    protected static String from(Table table) {
        return " FROM " + table.from + " " + table.alias;
    }

    protected String join(String type, String theta) {
        return joinOn(this.left.from, type, theta);
    }

    /** FROM x l <join> Y r [ON θ]; INNER takes this check's inner-join keyword. */
    protected String joinOn(String x, String type, String theta) {
        String keyword = type.equals("INNER") ? this.inner : type.equals("STRAIGHT") ? "STRAIGHT_JOIN" : type + " JOIN";
        return " FROM " + x + " l " + keyword + " " + this.right.from + " r" + (theta == null ? "" : " ON " + theta);
    }

    protected String exists(String theta) {
        return "EXISTS (SELECT 1 FROM " + this.right.from + " r WHERE " + theta + ")";
    }

    /** SELECT of all columns of X, or of X JOIN Y ON θ, with the filter p placed in WHERE, ON, HAVING or an outer block. */
    protected String filter(String theta, String p, String site) {
        List<Column> scope = scope(theta);
        String select = "SELECT " + cols(scope);
        if (site.equals("WHERE") || !site.equals("ON") && scope.stream().anyMatch(c -> c.lossy && !rebind(p, col(c), "").equals(p))) {
            return select + source(theta) + " WHERE " + p;
        } else if (site.equals("ON")) {
            return select + (theta == null ? from(this.left) + " INNER JOIN (SELECT 1 AS srs_one) srs_unit ON " + p : join("INNER", and(theta, p)));
        }
        return refilter(select + source(theta), p, scope, site);
    }

    /** Filters a query with columns f0.. in an outer block; p is written over the source columns given by out. */
    protected String refilter(String query, String p, List<Column> out, String site) {
        String block = "SELECT " + names("s", out.size()) + " FROM (" + query + ") s";
        String bound = onOutput(p, out, "s");
        return site.equals("ON") ? block + " INNER JOIN (SELECT 1 AS srs_one) srs_unit ON " + bound : block + (site.equals("HAVING") ? " HAVING " : " WHERE ") + bound;
    }

    /** A column of X and a column of Y as join keys: of one type if there are such pairs, else comparable ones, else (if any) any two. */
    protected Column[] keyPair(boolean any) {
        return SRSProSupport.keyPair(this.left.columns, this.right.columns, this::compatible, any);
    }

    protected String col(Column column) {
        return column.table.alias + "." + quote(column.name);
    }

    protected String cols(List<Column> columns) {
        return IntStream.range(0, columns.size()).mapToObj(i -> value(columns.get(i)) + " AS f" + i).collect(Collectors.joining(", "));
    }

    /** The columns under their collation keys (comparison modulo ≡), as f0... */
    protected String keys(List<Column> columns) {
        return IntStream.range(0, columns.size()).mapToObj(i -> key(col(columns.get(i)), columns.get(i)) + " AS f" + i).collect(Collectors.joining(", "));
    }

    protected static String names(String alias, int width) {
        return IntStream.range(0, width).mapToObj(i -> alias + ".f" + i).collect(Collectors.joining(", "));
    }

    /** NULL padding with the exact types of the columns it stands for, so that a UNION ALL keeps their types (Proposition 2(a)). */
    protected String nulls(List<Column> columns, int offset) {
        return IntStream.range(0, columns.size()).mapToObj(i -> nullOf(columns.get(i)) + " AS f" + (offset + i)).collect(Collectors.joining(", "));
    }

    /** A NULL of the column's type: the value of an empty scalar subquery over the column. */
    protected String nullOf(Column column) {
        return "(SELECT " + col(column) + " FROM " + column.table.from + " " + column.table.alias + " WHERE FALSE)";
    }

    /** Rewrites a predicate over source columns to the columns alias.f0.. of a query with the given output. */
    protected String onOutput(String sql, List<Column> out, String alias) {
        return SRSProSupport.onOutput(sql, out, alias, this::col, quotes(), backslashEscapes());
    }

    protected String rebind(String sql, String target, String replacement) {
        return SRSProSupport.rebind(sql, target, replacement, quotes(), backslashEscapes());
    }

    protected static String setOp(String first, String operator, String second) {
        return "SELECT * FROM (" + first + ") a " + operator + " SELECT * FROM (" + second + ") b";
    }

    protected static String unionAll(List<String> queries) {
        return IntStream.range(0, queries.size()).mapToObj(i -> "SELECT * FROM (" + queries.get(i) + ") u" + i).collect(Collectors.joining(" UNION ALL "));
    }
}
