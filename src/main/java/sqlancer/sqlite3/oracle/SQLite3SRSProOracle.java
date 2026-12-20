package sqlancer.sqlite3.oracle;

import static sqlancer.common.oracle.SRSProSupport.and;
import static sqlancer.common.oracle.SRSProSupport.chance;
import static sqlancer.common.oracle.SRSProSupport.concat;
import static sqlancer.common.oracle.SRSProSupport.is;
import static sqlancer.common.oracle.SRSProSupport.list;
import static sqlancer.common.oracle.SRSProSupport.not;
import static sqlancer.common.oracle.SRSProSupport.or;
import static sqlancer.common.oracle.SRSProSupport.pick;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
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
import sqlancer.common.oracle.SRSProStatistics;
import sqlancer.common.oracle.SRSProSupport;
import sqlancer.common.oracle.SRSProSupport.Check;
import sqlancer.common.oracle.SRSProSupport.Column;
import sqlancer.common.oracle.SRSProSupport.Form;
import sqlancer.common.oracle.SRSProSupport.Rule;
import sqlancer.common.oracle.SRSProSupport.Table;
import sqlancer.common.oracle.TestOracle;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.sqlite3.SQLite3Errors;
import sqlancer.sqlite3.SQLite3GlobalState;
import sqlancer.sqlite3.SQLite3Options;
import sqlancer.sqlite3.SQLite3ToStringVisitor;
import sqlancer.sqlite3.gen.SQLite3ExpressionGenerator;
import sqlancer.sqlite3.schema.SQLite3Schema.SQLite3Column;
import sqlancer.sqlite3.schema.SQLite3Schema.SQLite3Column.SQLite3CollateSequence;
import sqlancer.sqlite3.schema.SQLite3Schema.SQLite3Table;

/**
 * SRSPro oracle for SQLite. Rules 1-25 follow the rule inventory in the order P, J, U, A, O, M; rules 26-30 are not
 * run (removed, or not supported by SQLite). SQLite has no INTERSECT ALL and EXCEPT ALL, so a bag intersection is computed
 * on the results. A rule synthesizes queries over the inputs X (alias l), Y (alias r) and Z (alias z) that satisfy an
 * exact relation and hands them to relate(), which checks the relation and propagates it through shared operations.
 * Virtual tables (FTS, R*Tree) and views that may return other rows on a second evaluation are not used as inputs.
 * Columns declared COLLATE NOCASE or RTRIM are left out, so that DISTINCT, GROUP BY and set operations merge only
 * identical text; expressions may still apply a collation. One query in ten runs with a planner PRAGMA switched, a
 * physical form of the same query.
 *
 * Prototype rule -> rule: 1->15, 2->14, 3->10, 4,5->8, 6,7->9, 8->25, 9->17, 10->12, 11->13, 12->3, 13->2,4, 14->4,
 * 15,16,19->1, 17->5, 18->6, 20->7, 21,22->21, 23->20.
 */
public class SQLite3SRSProOracle implements TestOracle<SQLite3GlobalState> {
    private static final int[] RULES = IntStream.rangeClosed(1, 25).toArray();
    private static final int MAX_ROWS = 100000;
    private static final int CANDIDATES = 8;
    private static final int SAMPLE_ROWS = 32;
    private static final String HOLE = "\u0001srs_hole\u0001";
    private static final String[][] PRAGMAS = { { "automatic_index", "0", "1" }, { "reverse_unordered_selects", "1", "0" }, { "cache_size", "1", "-2000" } };

    private final SQLite3GlobalState state;
    private final SQLite3Options options;
    private final ExpectedErrors errors = new ExpectedErrors();
    private final SRSProStatistics statistics;
    private SRSProStatistics.Attempt attempt;
    private final Map<String, List<String>> observed = new HashMap<>();
    private final Set<String> nonEmpty = new HashSet<>();
    private final Map<String, List<List<String>>> results = new HashMap<>();
    private final Map<String, String> scratch = new HashMap<>();
    private final Set<String> primed = new HashSet<>();
    private final Map<String, Boolean> views = new HashMap<>();
    private Object schemaEpoch;
    private Table left;
    private Table right;
    private Table extra;
    private String inner;
    private int rule;
    private String ids;

    public SQLite3SRSProOracle(SQLite3GlobalState state) {
        this.state = state;
        this.options = state.getDbmsSpecificOptions();
        this.statistics = this.options.getSRSProStatistics() ? SRSProStatistics.process("SQLite3") : null;
        this.errors.addAll(SQLite3Errors.getExpectedExpressionErrors().stream().filter(error -> !error.equals("[SQLITE_ERROR] SQL error or missing database")).collect(Collectors.toList()));
        SQLite3Errors.addQueryErrors(this.errors);
        this.errors.addAll(Arrays.asList("interrupted", "too many terms in compound SELECT", "Expression tree is too large", "at most 64 tables in a join"));
    }

    @Override
    public void check() throws SQLException {
        SRSProSupport.counted(this.statistics, attempt -> this.attempt = attempt, this::checkInternal);
    }

    /** Draws the inputs X, Y, Z and one rule, then runs the rule. */
    private void checkInternal() throws SQLException {
        List<SQLite3Table> tables = this.state.getSchema().getTables(table -> !table.isSystemTable() && !table.isVirtual() && !table.getName().startsWith("srs_"));
        tables.removeIf(this::nondeterministic);
        if (tables.isEmpty()) {
            throw new IgnoreMeException("NO_DETERMINISTIC_TABLE");
        }
        if (this.schemaEpoch != this.state.getSchema()) {
            this.schemaEpoch = this.state.getSchema();
            this.observed.clear();
            this.nonEmpty.clear();
            this.primed.clear();
            this.views.clear();
            this.scratch.clear();
        }
        List<SQLite3Table> picked = tables.size() == 1 ? Arrays.asList(tables.get(0), tables.get(0)) : Randomly.nonEmptySubset(tables, 2);
        this.left = input(picked.get(0), "l");
        this.right = input(picked.get(1), "r");
        this.extra = input(Randomly.fromList(tables), "z");
        this.inner = Randomly.fromOptions("INNER JOIN", "JOIN", "CROSS JOIN");
        this.results.clear();
        this.rule = SRSProSupport.rule(this.options.getSRSRule(), RULES, this.attempt);
        Rule[] rules = { this::filterForms, this::filterIntersection, this::filterDisjointness, this::filterPartition, this::filterAcrossSetOperations,
                this::filterAcrossJoins, this::filterAcrossGrouping, this::joinCommutation, this::joinForms, this::semiJoinForms, this::outerJoinSimplification,
                this::outerJoinIntersection, this::semiAntiDisjointness, this::semiAntiPartition, this::outerJoinDecomposition, this::joinReassociation,
                this::setOperationForms, this::setOperationAsJoin, this::setOperationPartition, this::aggregateForms, this::aggregateAcrossJoin,
                this::distinctAcrossJoinAndUnion, this::limitForms, this::prefixRelations, this::projectionCascade };
        rules[this.rule - 1].run();
    }

    // ------------------------------------------------------------------------------------------ Predicate rules

    /**
     * Rule 1, filter forms (P1-P26): two filters over X, or over X JOIN Y ON θ, that keep the same rows.
     * P1-P23: WHERE φ = WHERE ψ, φ ≡ ψ by a three-valued identity (see equivalent())
     * P24: WHERE p = WHERE (p) IS TRUE
     * P25: SELECT * FROM (SELECT * FROM X WHERE q) s WHERE p = SELECT * FROM X WHERE (p) AND (q), swapped, and q = p
     * P26: WHERE (p) OR NOT (p) = WHERE (p) IS NOT NULL
     * Each filter sits in WHERE, in ON or in an outer block; the grouped variants are
     * ON θ AND φ1 WHERE φ2 GROUP BY all columns HAVING φ3, COUNT(CASE WHEN φ THEN 1 END) GROUP BY k and
     * SELECT DISTINCT k1, .. ... WHERE φ ORDER BY 1, .. LIMIT n.
     */
    private void filterForms() throws SQLException {
        String theta = Randomly.getBoolean() ? theta() : null;
        List<Column> scope = scope(theta);
        String from = source(theta);
        int variant = pick(7);
        if (variant == 0) {
            List<String> pq = choose(scope, 2, from, null);
            String p = pq.get(0);
            String q = pq.get(1);
            equal("P25", scope, refilter(filter(theta, q, site()), p, scope, site()), filter(theta, and(p, q), site()), refilter(filter(theta, p, site()), q, scope, site()));
            equal(this.ids, scope, refilter(filter(theta, p, site()), p, scope, site()), filter(theta, p, site()));
        } else if (variant == 1) {
            theta = theta == null ? theta() : theta;
            String[] on = equivalent(both(), source(theta), false);
            String[] where = equivalent(both(), source(theta), false);
            String[] having = equivalent(both(), source(theta), true);
            String group = " GROUP BY " + both().stream().map(this::col).collect(Collectors.joining(", ")) + " HAVING ";
            equal(on[2] + "," + where[2] + "," + having[2], both(), "SELECT " + cols(both()) + join("INNER", and(theta, on[0])) + " WHERE " + where[0] + group + having[0],
                    "SELECT " + cols(both()) + join("INNER", and(theta, on[1])) + " WHERE " + where[1] + group + having[1]);
        } else {
            String p = choose(scope, 1, from, null).get(0);
            String[] e = variant == 2 ? new String[] { p, is(p, "TRUE"), "P24" }
                    : variant == 3 ? new String[] { or(p, not(p)), "(" + p + ") IS NOT NULL", "P26" } : equivalent(scope, from, false);
            this.ids = e[2];
            Column k = Randomly.fromList(scope);
            if (variant == 4) {
                String count = "SELECT " + col(k) + " AS f0, COUNT(CASE WHEN " + HOLE + " THEN 1 END) AS f1" + from + " GROUP BY " + col(k);
                equal(this.ids, Arrays.asList(k, null), count.replace(HOLE, e[0]), count.replace(HOLE, e[1]));
            } else if (variant == 5 && isNumeric(k)) {
                List<Column> ks = Randomly.nonEmptySubset(scope.stream().filter(SQLite3SRSProOracle::isNumeric).collect(Collectors.toList()));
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
     * P27: (SELECT * FROM X WHERE p) ∩ (SELECT * FROM X WHERE q) = SELECT * FROM X WHERE (p) AND (q)
     * P28: (... WHERE a >= v) ∩ (... WHERE a <= v) = ... WHERE a = v
     * ∩ is the bag intersection, computed on the results (SQLite has no INTERSECT ALL).
     */
    private void filterIntersection() throws SQLException {
        String theta = Randomly.getBoolean() ? theta() : null;
        List<Column> scope = scope(theta);
        String[] parts;
        if (Randomly.getBoolean()) {
            String[] o = comparison(scope);
            parts = new String[] { o[0] + " >= " + o[1], o[0] + " <= " + o[1], o[0] + " = " + o[1] };
            this.ids = "P28";
        } else {
            List<String> pq = choose(scope, 2, source(theta), null);
            parts = new String[] { pq.get(0), pq.get(1), and(pq.get(0), pq.get(1)) };
            this.ids = "P27";
        }
        String context = context(scope);
        if (theta != null && !context.startsWith("EXISTS") && Randomly.getBoolean()) {
            theta = and(theta, context);
            context = "TRUE";
        }
        relate(this.ids, Form.INTERSECT, scope, list(filter(theta, and(context, parts[2]), "WHERE")),
                list(filter(theta, and(context, parts[0]), "WHERE"), filter(theta, and(context, parts[1]), "WHERE")));
    }

    /**
     * Rule 3, filter disjointness (P29): no row is returned by two of
     * SELECT * FROM X JOIN Y ON θ WHERE p, ... WHERE NOT (p), ... WHERE (p) IS UNKNOWN,
     * nor by two filters that are never TRUE together (see opposite()). Each side may be restricted further (C3).
     */
    private void filterDisjointness() throws SQLException {
        String theta = theta();
        String[] parts = opposite(both());
        if (Randomly.getBoolean()) {
            String p = predicate(both());
            List<String> truth = Randomly.nonEmptySubset(Arrays.asList(p, not(p), unknown(p)), 2);
            parts = new String[] { truth.get(0), truth.get(1) };
        }
        relate("P29", Form.DISJOINT, both(), list(filter(theta, parts[0], site())), list(filter(theta, parts[1], site())));
    }

    /**
     * Rule 4, filter partition (P30-P32).
     * P30: SELECT * FROM X = (... WHERE p) UNION ALL (... WHERE NOT (p)) UNION ALL (... WHERE (p) IS UNKNOWN)
     * P31: (... WHERE (p) OR (q)) UNION ALL (... WHERE (p) AND (q)) = (... WHERE p) UNION ALL (... WHERE q),
     *      also per key with COUNT(*) FILTER (WHERE ..), COUNT(CASE WHEN .. THEN 1 END), SUM(CASE WHEN .. THEN 1 ELSE 0 END)
     * P32: (... WHERE a > v) UNION ALL (... WHERE a = v) = ... WHERE a >= v; likewise <, = and <=; <, > and <>
     */
    private void filterPartition() throws SQLException {
        String theta = Randomly.getBoolean() ? theta() : null;
        List<Column> scope = scope(theta);
        String from = source(theta);
        int variant = pick(4);
        if (variant == 0) {
            String p = choose(scope, 1, from, null).get(0);
            relate("P30", Form.UNION, scope, list("SELECT " + cols(scope) + from), list(filter(theta, p, site()), filter(theta, not(p), site()), filter(theta, unknown(p), site())));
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
                String grouped = "SELECT " + col(k) + " AS f0, " + conditionalCount(HOLE) + " AS f1" + from + " GROUP BY " + col(k);
                verifyValues("SYNTHESIS", list(grouped.replace(HOLE, or(p, q)), grouped.replace(HOLE, and(p, q))), list(grouped.replace(HOLE, p), grouped.replace(HOLE, q)), 1, "+");
            }
        }
    }

    /**
     * Rule 5, filter across set operations (P33, P34); A = SELECT * FROM X WHERE q, B = SELECT * FROM X WHERE r.
     * P33: SELECT * FROM (A UNION ALL B) s WHERE p = (SELECT * FROM A WHERE p) UNION ALL (SELECT * FROM B WHERE p)
     *      = (SELECT * FROM X WHERE (p) AND (q)) UNION ALL (SELECT * FROM X WHERE (p) AND (r))
     * P34: the same for UNION, INTERSECT and EXCEPT, where p does not separate equal values (Lemma 2)
     */
    private void filterAcrossSetOperations() throws SQLException {
        List<Column> scope = this.left.columns;
        List<String> qr = choose(scope, 2, from(this.left), null);
        String a = filter(null, qr.get(0), "WHERE");
        String b = filter(null, qr.get(1), "WHERE");
        if (Randomly.getBoolean()) {
            String p = predicate(scope);
            String site = site();
            equal("P33", scope, refilter(unionAll(list(a, b)), p, scope, site), unionAll(list(refilter(a, p, scope, site), refilter(b, p, scope, site))),
                    unionAll(list(filter(null, and(alt(p), qr.get(0)), site()), filter(null, and(p, qr.get(1)), site()))));
        } else {
            String p = tree(scope, 1 + pick(2), true);
            String op = Randomly.fromOptions("UNION", "INTERSECT", "EXCEPT");
            equal("P34", scope, refilter(setOp(a, op, b), p, scope, "WHERE"), setOp(refilter(a, p, scope, site()), op, refilter(b, p, scope, site())));
        }
    }

    /**
     * Rule 6, filter across joins (P35-P38, P42); p reads only X, and X may be (X WHERE q) UNION ALL (X WHERE r).
     * P35: SELECT * FROM X [INNER|CROSS] JOIN Y ON θ WHERE p = SELECT * FROM (SELECT * FROM X WHERE p) l JOIN Y ON θ
     * P36: SELECT * FROM X LEFT JOIN Y ON θ WHERE p = SELECT * FROM (SELECT * FROM X WHERE p) l LEFT JOIN Y ON θ
     * P37, P38: SELECT * FROM X WHERE [NOT] EXISTS (SELECT 1 FROM Y WHERE θ) AND p
     *      = SELECT * FROM (SELECT * FROM X WHERE p) l WHERE [NOT] EXISTS (SELECT 1 FROM Y WHERE θ)
     * P42: SELECT * FROM X LEFT JOIN Y ON θ AND p
     *      = (SELECT * FROM (SELECT * FROM X WHERE p) l LEFT JOIN Y ON θ) UNION ALL (SELECT X.*, NULL.. FROM X WHERE (p) IS NOT TRUE)
     */
    private void filterAcrossJoins() throws SQLException {
        String theta = theta();
        String type = Randomly.fromOptions("INNER", "CROSS", "LEFT", "SEMI", "ANTI", "ON");
        boolean subquery = type.equals("SEMI") || type.equals("ANTI");
        String match = (type.equals("ANTI") ? "NOT " : "") + exists(theta);
        String x = this.left.from;
        if (Randomly.getBoolean()) {
            List<String> qr = choose(this.left.columns, 2, from(this.left), null);
            x = "(SELECT " + star(this.left) + " FROM " + x + " l WHERE " + qr.get(0) + " UNION ALL SELECT " + star(this.left) + " FROM " + x + " l WHERE " + qr.get(1) + ")";
        }
        String p = choose(this.left.columns, 1, subquery ? from(this.left) : join(type.equals("LEFT") ? "LEFT" : "INNER", theta), subquery ? match : null).get(0);
        String pushed = "(SELECT " + star(this.left) + " FROM " + x + " l WHERE " + alt(p) + ")";
        String select = "SELECT " + cols(both());
        if (type.equals("ON")) {
            relate("P42", Form.UNION, both(), list(select + joinOn(x, "LEFT", and(theta, p))), list(select + joinOn(pushed, "LEFT", theta),
                    "SELECT " + cols(this.left.columns) + ", " + nulls(this.right.columns, this.left.columns.size()) + " FROM " + x + " l WHERE (" + p + ") IS NOT TRUE"));
        } else if (subquery) {
            String narrow = "SELECT " + cols(this.left.columns) + " FROM ";
            equal(type.equals("SEMI") ? "P37" : "P38", this.left.columns, narrow + x + " l WHERE " + and(match, p), narrow + pushed + " l WHERE " + match);
        } else {
            this.ids = type.equals("LEFT") ? "P36" : "P35";
            String after = type.equals("CROSS") ? joinOn(x, type, null) + " WHERE " + and(theta, p)
                    : type.equals("INNER") && Randomly.getBoolean() ? joinOn(x, type, and(theta, p)) : joinOn(x, type, theta) + " WHERE " + p;
            equal(this.ids, both(), select + after, select + (type.equals("CROSS") ? joinOn(pushed, type, null) + " WHERE " + theta : joinOn(pushed, type, theta)));
        }
    }

    /**
     * Rule 7, filter across DISTINCT and grouping (P39-P41); in P39 and P40 p does not separate equal values.
     * P39: SELECT * FROM (SELECT DISTINCT * FROM X) l WHERE p = SELECT DISTINCT * FROM X WHERE p
     * P40: SELECT k, COUNT(*) FROM X WHERE p GROUP BY k = SELECT k, COUNT(*) FROM X GROUP BY k HAVING p,
     *      and SELECT * FROM (SELECT k, COUNT(*) FROM X [WHERE p] GROUP BY k [HAVING p]) g WHERE q = ... WHERE (p) AND (q) GROUP BY k
     * P41: SELECT k, COUNT(*) FROM X WHERE p GROUP BY k
     *      = SELECT k, COUNT(*) FILTER (WHERE p) FROM X GROUP BY k HAVING COUNT(*) FILTER (WHERE p) > 0
     */
    private void filterAcrossGrouping() throws SQLException {
        List<Column> scope = this.left.columns;
        Column k = Randomly.fromList(scope);
        String from = from(this.left);
        String select = "SELECT " + col(k) + " AS f0, COUNT(*) AS f1";
        String group = " GROUP BY " + col(k);
        List<Column> out = Arrays.asList(k, null);
        int variant = pick(4);
        if (variant == 0) {
            String p = tree(scope, 1 + pick(2), true);
            equal("P39", scope, "SELECT " + cols(scope) + " FROM (SELECT DISTINCT " + star(this.left) + " FROM " + this.left.from + " l) l WHERE " + p,
                    "SELECT " + cols(scope) + " FROM (SELECT DISTINCT " + star(this.left) + " FROM " + this.left.from + " l WHERE " + p + ") l");
        } else if (variant == 1) {
            String p = choose(scope, 1, from, null).get(0);
            String count = conditionalCount(p);
            equal("P41", out, select + from + " WHERE " + p + group, "SELECT " + col(k) + " AS f0, " + count + " AS f1" + from + group + " HAVING " + count + " > 0");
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
     * J1: X INNER JOIN Y ON θ = Y INNER JOIN X ON θ
     * J2: X CROSS JOIN Y WHERE θ = Y CROSS JOIN X WHERE θ
     * J3: X NATURAL JOIN Y = Y NATURAL JOIN X
     * J4: X LEFT JOIN Y ON θ = Y RIGHT JOIN X ON θ
     */
    private void joinCommutation() throws SQLException {
        String theta = theta();
        String select = "SELECT " + cols(both());
        String swapped = select + " FROM " + this.right.from + " r " + HOLE + " " + this.left.from + " l";
        switch (pick(shared(this.left).isEmpty() || shared(this.right).isEmpty() ? 3 : 4)) {
        case 0:
            equal("J1", both(), select + join("INNER", theta), swapped.replace(HOLE, "INNER JOIN") + " ON " + theta);
            break;
        case 1:
            equal("J2", both(), select + join("CROSS", null) + " WHERE " + theta, swapped.replace(HOLE, "CROSS JOIN") + " WHERE " + theta);
            break;
        case 2:
            equal("J4", both(), select + join("LEFT", theta), swapped.replace(HOLE, "RIGHT JOIN") + " ON " + theta);
            break;
        default:
            equal("J3", storedBoth(), "SELECT " + cols(storedBoth()) + natural(this.left, this.right), "SELECT " + cols(storedBoth()) + natural(this.right, this.left));
        }
    }

    /**
     * Rule 9, join forms (J5, J6).
     * J5: X INNER JOIN Y ON θ = X CROSS JOIN Y WHERE θ = FROM X, Y WHERE θ = X INNER JOIN Y ON TRUE WHERE θ
     * J6: X NATURAL JOIN Y = X INNER JOIN Y ON X.c = Y.c AND .. = X INNER JOIN Y USING (c, ..), c the common columns
     */
    private void joinForms() throws SQLException {
        String select = "SELECT " + cols(both());
        if (pick(4) == 0 && !shared(this.left).isEmpty() && !shared(this.right).isEmpty()) {
            List<String> common = shared(this.left).stream().map(c -> c.name).filter(name -> shared(this.right).stream().anyMatch(c -> c.name.equals(name))).collect(Collectors.toList());
            String on = common.stream().map(name -> "l." + quote(name) + " = r." + quote(name)).collect(Collectors.joining(" AND "));
            String using = common.stream().map(SQLite3SRSProOracle::quote).collect(Collectors.joining(", "));
            select = "SELECT " + cols(storedBoth());
            if (common.isEmpty()) {
                equal("J6", storedBoth(), select + natural(this.left, this.right), select + join("CROSS", null));
            } else {
                equal("J6", storedBoth(), select + natural(this.left, this.right), select + join("INNER", on), select + " FROM " + this.left.from + " l JOIN " + this.right.from + " r USING (" + using + ")");
            }
        } else {
            String theta = theta();
            equal("J5", both(), select + join("INNER", theta), select + join("CROSS", null) + " WHERE " + theta, select + " FROM " + this.left.from + " l, " + this.right.from + " r WHERE " + theta,
                    select + join("INNER", "TRUE") + " WHERE " + theta);
        }
    }

    /**
     * Rule 10, semi- and anti-join forms (J7-J9); a and b are comparable columns, c reads only Y.
     * J7: SELECT DISTINCT X.* FROM X INNER JOIN Y ON θ = SELECT DISTINCT X.* FROM X WHERE EXISTS (SELECT 1 FROM Y WHERE θ)
     * J8: WHERE EXISTS (SELECT 1 FROM Y WHERE Y.b = X.a AND c) = WHERE X.a IN (SELECT Y.b FROM Y WHERE c)
     * J9: WHERE X.a IS NOT NULL AND NOT EXISTS (SELECT 1 FROM Y WHERE Y.b = X.a AND c)
     *     = WHERE X.a IS NOT NULL AND X.a NOT IN (SELECT Y.b FROM Y WHERE Y.b IS NOT NULL AND c)
     */
    private void semiJoinForms() throws SQLException {
        List<Column> scope = this.left.columns;
        if (pick(3) == 0) {
            String theta = theta();
            String distinct = "SELECT DISTINCT " + cols(scope);
            equal("J7", scope, distinct + join("INNER", theta), distinct + from(this.left) + " WHERE " + exists(theta));
            return;
        }
        Column[] pair = keyPair(false);
        String a = col(pair[0]);
        String b = col(pair[1]);
        String c = predicate(this.right.columns);
        String select = "SELECT " + cols(scope) + from(this.left) + " WHERE ";
        String values = "(SELECT " + b + " FROM " + this.right.from + " r WHERE ";
        if (Randomly.getBoolean()) {
            equal("J8", scope, select + exists(and(b + " = " + a, c)), select + a + " IN " + values + c + ")");
        } else {
            String present = a + " IS NOT NULL AND ";
            values += b + " IS NOT NULL AND (" + c + "))";
            equal("J9", scope, select + present + "NOT " + exists(and(b + " = " + a, c)), select + present + a + " NOT IN " + values);
        }
    }

    /**
     * Rule 11, outer-join simplification (J10-J12).
     * J10: SELECT * FROM X WHERE NOT EXISTS (SELECT 1 FROM Y WHERE θ)
     *      = SELECT X.* FROM X LEFT JOIN (SELECT Y.*, 1 AS m FROM Y) r ON θ WHERE r.m IS NULL
     * J11: SELECT * FROM X LEFT JOIN Y ON θ WHERE n = SELECT * FROM X INNER JOIN Y ON θ WHERE n, n never TRUE when Y is NULL
     * J12: SELECT * FROM X LEFT JOIN Y ON t = SELECT * FROM X INNER JOIN Y ON t, t always TRUE and Y not empty
     */
    private void outerJoinSimplification() throws SQLException {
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
            boolean base = this.nonEmpty.contains(this.right.name) && this.right.from.equals(quote(this.right.name));
            String y = base ? this.right.from : "(SELECT " + star(this.right) + " FROM " + this.right.from + " r UNION ALL SELECT " + nulls(this.right.columns, 0) + ")";
            equal("J12", both(), select + from(this.left) + " LEFT JOIN " + y + " r ON " + always, select + from(this.left) + " INNER JOIN " + y + " r ON " + always);
        }
    }

    /**
     * Rule 12, outer-join intersection (J13); the marker columns keep padded rows apart.
     * (SELECT * FROM X' LEFT JOIN Y' ON θ) ∩ (SELECT * FROM X' RIGHT JOIN Y' ON θ) = SELECT * FROM X' INNER JOIN Y' ON θ, ∩ the bag intersection,
     * X' = (SELECT X.*, 1 AS m FROM X), Y' = (SELECT Y.*, 1 AS m FROM Y)
     */
    private void outerJoinIntersection() throws SQLException {
        String theta = theta();
        int width = both().size();
        List<Column> out = new ArrayList<>(both());
        out.addAll(Arrays.asList(null, null));
        String select = "SELECT " + cols(both()) + ", l.srs_m AS f" + width + ", r.srs_m AS f" + (width + 1) + " FROM (SELECT " + star(this.left) + ", 1 AS srs_m FROM " + this.left.from + " l) l ";
        String y = " JOIN (SELECT " + star(this.right) + ", 1 AS srs_m FROM " + this.right.from + " r) r ON " + theta;
        relate("J13", Form.INTERSECT, out, list(select + "INNER" + y), list(select + "LEFT" + y, select + "RIGHT" + y));
    }

    /**
     * Rule 13, semi/anti disjointness (J14): no row is returned by both
     * SELECT * FROM X WHERE EXISTS (SELECT 1 FROM Y WHERE θ) and SELECT * FROM X WHERE NOT EXISTS (SELECT 1 FROM Y WHERE θ).
     */
    private void semiAntiDisjointness() throws SQLException {
        String select = "SELECT " + cols(this.left.columns) + from(this.left) + " WHERE ";
        String match = exists(theta());
        relate("J14", Form.DISJOINT, this.left.columns, list(select + match), list(select + "NOT " + match));
    }

    /**
     * Rule 14, semi/anti partition (J15):
     * SELECT * FROM X = (SELECT * FROM X WHERE EXISTS (SELECT 1 FROM Y WHERE θ)) UNION ALL (SELECT * FROM X WHERE NOT EXISTS (...)).
     */
    private void semiAntiPartition() throws SQLException {
        String all = "SELECT " + cols(this.left.columns) + from(this.left);
        String match = exists(theta());
        relate("J15", Form.UNION, this.left.columns, list(all), list(all + " WHERE " + match, all + " WHERE NOT " + match));
    }

    /**
     * Rule 15, outer-join decomposition (J16-J18).
     * J16: SELECT * FROM X LEFT JOIN Y ON θ
     *      = (SELECT * FROM X INNER JOIN Y ON θ) UNION ALL (SELECT X.*, NULL.. FROM X WHERE NOT EXISTS (SELECT 1 FROM Y WHERE θ))
     * J17: SELECT * FROM X FULL JOIN Y ON θ
     *      = (SELECT * FROM X LEFT JOIN Y ON θ) UNION ALL (SELECT NULL.., Y.* FROM Y WHERE NOT EXISTS (SELECT 1 FROM X WHERE θ))
     * J18: (SELECT * FROM X LEFT JOIN Y ON θ) UNION ALL (SELECT * FROM X RIGHT JOIN Y ON θ)
     *      = (SELECT * FROM X FULL JOIN Y ON θ) UNION ALL (SELECT * FROM X INNER JOIN Y ON θ)
     */
    private void outerJoinDecomposition() throws SQLException {
        int variant = pick(3);
        String theta = theta();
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
     *      = (Z INNER JOIN Y ON θ2) INNER JOIN X ON θ1 = FROM X, Y, Z WHERE θ1 AND θ2
     * J20: (X INNER JOIN Y ON θ1) LEFT JOIN Z ON θ2 = X INNER JOIN (Y LEFT JOIN Z ON θ2) ON θ1
     * J21: (X LEFT JOIN Y ON θ1) LEFT JOIN Z ON θ2 = X LEFT JOIN (Y LEFT JOIN Z ON θ2) ON θ1, θ2 never TRUE when Y is NULL
     */
    private void joinReassociation() throws SQLException {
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
            equal("J19", all, select + x + " INNER JOIN " + y + " ON " + theta1 + " INNER JOIN " + z + " ON " + theta2, select + x + " INNER JOIN (" + y + " INNER JOIN " + z + " ON " + theta2 + ") ON " + theta1,
                    select + z + " INNER JOIN " + y + " ON " + theta2 + " INNER JOIN " + x + " ON " + theta1, select + x + ", " + y + ", " + z + " WHERE " + and(theta1, theta2));
        } else {
            String outer = variant == 1 ? " INNER JOIN " : " LEFT JOIN ";
            equal(variant == 1 ? "J20" : "J21", all, select + x + outer + y + " ON " + theta1 + " LEFT JOIN " + z + " ON " + theta2, select + x + outer + "(" + y + " LEFT JOIN " + z + " ON " + theta2 + ") ON " + theta1);
        }
    }

    // -------------------------------------------------------------------------------------- Set-operation rules

    /**
     * Rule 17, set-operation forms (U1-U3, U6, U7); A and B are union-compatible.
     * U1: A UNION ALL B = B UNION ALL A        U2: A UNION B = B UNION A; A INTERSECT B = B INTERSECT A
     * U3: A UNION B = SELECT DISTINCT * FROM (A UNION ALL B)
     * U6: A UNION A = SELECT DISTINCT * FROM A = A INTERSECT A
     * U7: (A UNION B) INTERSECT A = SELECT DISTINCT * FROM A
     */
    private void setOperationForms() throws SQLException {
        String[] ab = new String[2];
        List<Column> out = setInputs(ab);
        String a = ab[0];
        String b = ab[1];
        String distinct = "SELECT DISTINCT * FROM (" + a + ") a";
        switch (pick(5)) {
        case 0:
            equal("U1", out, setOp(a, "UNION ALL", b), setOp(b, "UNION ALL", a));
            break;
        case 1:
            String op = Randomly.fromOptions("UNION", "INTERSECT");
            equal("U2", out, setOp(a, op, b), setOp(b, op, a));
            break;
        case 2:
            equal("U3", out, setOp(a, "UNION", b), "SELECT DISTINCT * FROM (" + setOp(a, "UNION ALL", b) + ") u");
            break;
        case 3:
            equal("U6", out, setOp(a, "UNION", a), distinct, setOp(a, "INTERSECT", a));
            break;
        default:
            equal("U7", out, setOp(setOp(a, "UNION", b), "INTERSECT", a), distinct);
        }
    }

    /**
     * Rule 18, set operation as semi or anti join (U4, U5), matching all columns null-safely.
     * U4: A INTERSECT B = SELECT DISTINCT * FROM A WHERE EXISTS (SELECT 1 FROM B WHERE A.f0 IS NOT DISTINCT FROM B.f0 AND ..)
     * U5: A EXCEPT B = SELECT DISTINCT * FROM A WHERE NOT EXISTS (SELECT 1 FROM B WHERE A.f0 IS NOT DISTINCT FROM B.f0 AND ..)
     */
    private void setOperationAsJoin() throws SQLException {
        String[] ab = new String[2];
        List<Column> out = setInputs(ab);
        boolean anti = Randomly.getBoolean();
        String match = IntStream.range(0, out.size()).mapToObj(i -> "a.f" + i + " IS NOT DISTINCT FROM b.f" + i).collect(Collectors.joining(" AND "));
        equal(anti ? "U5" : "U4", out, setOp(ab[0], anti ? "EXCEPT" : "INTERSECT", ab[1]),
                "SELECT DISTINCT * FROM (" + ab[0] + ") a WHERE " + (anti ? "NOT " : "") + "EXISTS (SELECT 1 FROM (" + ab[1] + ") b WHERE " + match + ")");
    }

    /**
     * Rule 19, set-operation partition (U8, U10; U9 needs EXCEPT ALL and INTERSECT ALL, which SQLite lacks).
     * U8: (A EXCEPT B) INTERSECT B is empty
     * U10: (A UNION B) UNION ALL (A INTERSECT B) = (SELECT DISTINCT * FROM A) UNION ALL (SELECT DISTINCT * FROM B)
     */
    private void setOperationPartition() throws SQLException {
        String[] ab = new String[2];
        List<Column> out = setInputs(ab);
        String a = ab[0];
        String b = ab[1];
        if (Randomly.getBoolean()) {
            relate("U8", Form.DISJOINT, out, list(setOp(a, "EXCEPT", b)), list(b));
        } else {
            relate("U10", Form.UNION, out, list(setOp(a, "UNION", b), setOp(a, "INTERSECT", b)), list("SELECT DISTINCT * FROM (" + a + ") a", "SELECT DISTINCT * FROM (" + b + ") b"));
        }
    }

    // ---------------------------------------------------------------------- Aggregation and duplicate elimination

    /**
     * Rule 20, grouping and aggregate forms (A1-A4) over T(k, v), a key and a value of X.
     * A1: SELECT k, v FROM T GROUP BY k, v = SELECT DISTINCT k, v FROM T;
     *     SELECT k, MIN(v) FROM T GROUP BY k = SELECT k, v FROM (SELECT k, v, ROW_NUMBER() OVER (PARTITION BY k ORDER BY v NULLS LAST) rn FROM T) WHERE rn = 1
     *     = SELECT k, v FROM (SELECT k, v, MIN(v) FROM T GROUP BY k), v a bare column taken from the minimum row;
     *     v is written +v there, without the column's affinity, like the value of MIN(v)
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
        String group = "SELECT t.k AS f0, " + HOLE + " AS f1" + t + " GROUP BY t.k";
        List<Column> pair = Arrays.asList(bucket ? null : k, null);
        switch (pick(5)) {
        case 0:
            equal("A1", Arrays.asList(bucket ? null : k, v), "SELECT t.k AS f0, t.v AS f1" + t + " GROUP BY t.k, t.v", "SELECT DISTINCT t.k AS f0, t.v AS f1" + t);
            break;
        case 1:
            equal("A1", Arrays.asList(bucket ? null : k, v), group.replace(HOLE, "MIN(t.v)"),
                    "SELECT w.k AS f0, +w.v AS f1 FROM (SELECT t.k, t.v, ROW_NUMBER() OVER (PARTITION BY t.k ORDER BY t.v NULLS LAST) AS rn" + t + ") w WHERE w.rn = 1",
                    "SELECT b.k AS f0, +b.v AS f1 FROM (SELECT t.k, t.v, MIN(t.v) AS m" + t + " GROUP BY t.k) b");
            break;
        case 2:
            equal("A2", pair, group.replace(HOLE, "COUNT(DISTINCT t.v)"), "SELECT d.k AS f0, COUNT(d.v) AS f1 FROM (SELECT DISTINCT t.k, t.v" + t + ") d GROUP BY d.k");
            break;
        case 3:
            equal("A3", pair, group.replace(HOLE, "COUNT(t.v)"), group.replace(HOLE, "SUM(CASE WHEN t.v IS NOT NULL THEN 1 ELSE 0 END)"));
            break;
        default:
            equal("A4", aggregateOutput(bucket ? null : k, v), "SELECT t.k AS f0, " + aggregates("t.v", v, false) + t + " GROUP BY t.k",
                    "SELECT g.f0, " + aggregates(null, v, true) + " FROM (SELECT t.k AS f0, " + aggregates("t.v", v, false) + t + " GROUP BY t.k, t.v) g GROUP BY g.f0");
        }
    }

    /**
     * Rule 21, aggregate across join (A5, A6); L(k, v) from X, R(k) from Y, ~ is = or IS NOT DISTINCT FROM. Keys of one
     * type are compared as they are, other keys by their text, so that a row of L matches one group of R.
     * A5: SELECT L.k, L.v, (SELECT COUNT(*) FROM R WHERE R.k ~ L.k) FROM L
     *     = SELECT L.k, L.v, COALESCE(a.n, 0) FROM L LEFT JOIN (SELECT k, COUNT(*) n FROM R GROUP BY k) a ON L.k ~ a.k
     * A6: SELECT L.k, COUNT(*) FROM L LEFT JOIN R ON L.k ~ R.k GROUP BY L.k
     *     = SELECT L.k, SUM(COALESCE(a.n, 1)) FROM L LEFT JOIN (SELECT k, COUNT(*) n FROM R GROUP BY k) a ON L.k ~ a.k GROUP BY L.k
     */
    private void aggregateAcrossJoin() throws SQLException {
        Column[] pair = keyPair(true);
        Column v = Randomly.fromList(this.left.columns);
        boolean bucket = isInteger(pair[0]) && isInteger(pair[1]) && pick(4) == 0;
        boolean text = !bucket && !pair[0].type.equals(pair[1].type);
        Column key = bucket || text ? null : pair[0];
        String l = " FROM (" + keyValue(this.left, pair[0], v, bucket, text) + ") l";
        String right = keyValue(this.right, pair[1], pair[1], bucket, text);
        String r = "(" + (pick(4) == 0 ? "SELECT t.k FROM (" + right + ") t WHERE FALSE" : right) + ")";
        String eq = Randomly.fromOptions(" = ", " IS NOT DISTINCT FROM ");
        String counts = " LEFT JOIN (SELECT r0.k, COUNT(*) AS n FROM " + r + " r0 GROUP BY r0.k) a ON l.k" + eq + "a.k";
        if (Randomly.getBoolean()) {
            equal("A5", Arrays.asList(key, v, null), "SELECT l.k AS f0, l.v AS f1, (SELECT COUNT(*) FROM " + r + " r WHERE r.k" + eq + "l.k) AS f2" + l, "SELECT l.k AS f0, l.v AS f1, COALESCE(a.n, 0) AS f2" + l + counts);
        } else {
            equal("A6", Arrays.asList(key, null), "SELECT l.k AS f0, COUNT(*) AS f1" + l + " LEFT JOIN " + r + " r ON l.k" + eq + "r.k GROUP BY l.k",
                    "SELECT l.k AS f0, SUM(COALESCE(a.n, 1)) AS f1" + l + counts + " GROUP BY l.k");
        }
    }

    /**
     * Rule 22, DISTINCT and aggregates across joins and UNION ALL (A7-A9); A = X WHERE q, B = X WHERE r.
     * A7: SELECT DISTINCT * FROM X JOIN Y ON θ = SELECT DISTINCT * FROM (SELECT DISTINCT * FROM X) l JOIN (SELECT DISTINCT * FROM Y) r ON θ;
     *     likewise LEFT JOIN, and [NOT] EXISTS with DISTINCT on X only; θ does not separate equal values
     * A8: SELECT DISTINCT * FROM (A UNION ALL B) = SELECT DISTINCT * FROM ((SELECT DISTINCT * FROM A) UNION ALL (SELECT DISTINCT * FROM B))
     * A9: SELECT k, COUNT(*), MIN(v), MAX(v), SUM(v) FROM (A UNION ALL B) GROUP BY k
     *     = SELECT k, SUM(n), MIN(mn), MAX(mx), SUM(s) FROM ((SELECT k, COUNT(*) n, .. FROM A GROUP BY k) UNION ALL (.. FROM B GROUP BY k)) g GROUP BY k
     */
    private void distinctAcrossJoinAndUnion() throws SQLException {
        List<Column> scope = this.left.columns;
        int variant = pick(3);
        if (variant == 0) {
            String theta = tree(both(), 1 + pick(2), true);
            String dx = "(SELECT DISTINCT " + star(this.left) + " FROM " + this.left.from + " l) l";
            String dy = "(SELECT DISTINCT " + star(this.right) + " FROM " + this.right.from + " r) r";
            String type = Randomly.fromOptions("INNER", "LEFT", "SEMI", "ANTI");
            if (type.equals("INNER") || type.equals("LEFT")) {
                String select = "SELECT DISTINCT " + cols(both());
                equal("A7", both(), select + join(type, theta), select + " FROM " + dx + " " + type + " JOIN " + dy + " ON " + theta);
            } else {
                String match = " WHERE " + (type.equals("ANTI") ? "NOT " : "") + exists(theta);
                equal("A7", scope, "SELECT DISTINCT " + cols(scope) + from(this.left) + match, "SELECT " + cols(scope) + " FROM " + dx + match);
            }
            return;
        }
        List<String> qr = choose(scope, 2, from(this.left), null);
        if (variant == 1) {
            String a = filter(null, qr.get(0), "WHERE");
            String b = filter(null, qr.get(1), "WHERE");
            equal("A8", scope, "SELECT DISTINCT * FROM (" + setOp(a, "UNION ALL", b) + ") u",
                    "SELECT DISTINCT * FROM (" + setOp("SELECT DISTINCT * FROM (" + a + ") a", "UNION ALL", "SELECT DISTINCT * FROM (" + b + ") b") + ") u");
        } else {
            Column k = Randomly.fromList(scope);
            Column v = Randomly.fromList(scope);
            String branch = "SELECT " + col(k) + " AS k, " + col(v) + " AS v" + from(this.left) + " WHERE ";
            String grouped = "SELECT t.k AS f0, " + aggregates("t.v", v, false) + " FROM (" + HOLE + ") t GROUP BY t.k";
            equal("A9", aggregateOutput(k, v), grouped.replace(HOLE, setOp(branch + qr.get(0), "UNION ALL", branch + qr.get(1))), "SELECT g.f0, " + aggregates(null, v, true) + " FROM ("
                    + setOp(grouped.replace(HOLE, branch + qr.get(0)), "UNION ALL", grouped.replace(HOLE, branch + qr.get(1))) + ") g GROUP BY g.f0");
        }
    }

    // ------------------------------------------------------------------------------- Ordering and projection rules

    /**
     * Rule 23, limit forms (O1-O3, O6); τ orders by all columns, A = X WHERE p, B = X WHERE q.
     * O1: SELECT * FROM A ORDER BY τ LIMIT 2147483647 = SELECT * FROM A ORDER BY τ = SELECT * FROM A ORDER BY τ LIMIT -1
     * O2: SELECT MIN(a) FROM A = SELECT +(SELECT a FROM A WHERE a IS NOT NULL ORDER BY a LIMIT 1); MAX with DESC
     *     (the unary + drops the column's affinity, which MIN(a) does not have either)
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
            verify(Check.SEQUENCE, "SYNTHESIS", list(ordered(a, width, " LIMIT 2147483647")), list(ordered(a, width, Randomly.fromOptions("", " LIMIT -1"))));
            break;
        case 1:
            Column c = Randomly.fromList(scope);
            boolean max = Randomly.getBoolean();
            String p = Randomly.getBoolean() ? pq.get(0) : col(c) + " " + Randomly.fromOptions("<", "<=", "=", ">=", ">") + " " + literal(c, false);
            String where = from(this.left) + " WHERE (" + p + ")";
            equal("O2", Collections.singletonList(c), "SELECT " + (max ? "MAX(" : "MIN(") + col(c) + ") AS f0" + where,
                    "SELECT +(SELECT " + col(c) + where + " AND " + col(c) + " IS NOT NULL ORDER BY " + col(c) + (max ? " DESC" : "") + " LIMIT 1) AS f0");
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
     * O4: SELECT DISTINCT * FROM A ORDER BY τ LIMIT m and SELECT DISTINCT * FROM A ORDER BY τ LIMIT -1 OFFSET m share no row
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
            relate("O4", Form.DISJOINT, scope, list(ordered(distinct, width, " LIMIT " + m)), list(ordered(distinct, width, " LIMIT -1 OFFSET " + m)));
        } else {
            relate("O5", Form.UNION, scope, list(ordered(a, width, " LIMIT " + (m + n))), list(ordered(a, width, " LIMIT " + m), ordered(a, width, " LIMIT " + n + " OFFSET " + m)));
        }
    }

    /**
     * Rule 25, projection cascade (M1) over any join J of X and Y, A a subset of the columns B:
     * SELECT A FROM J = SELECT A FROM (SELECT B FROM J) w = WITH w AS [NOT] MATERIALIZED (SELECT B FROM J) SELECT A FROM w
     */
    private void projectionCascade() throws SQLException {
        String theta = theta();
        String type = Randomly.fromOptions("INNER", "LEFT", "RIGHT", "CROSS", shared(this.left).isEmpty() || shared(this.right).isEmpty() ? "INNER" : "NATURAL", "SEMI", "ANTI");
        boolean subquery = type.equals("SEMI") || type.equals("ANTI");
        List<Column> wide = subquery ? this.left.columns : type.equals("NATURAL") ? storedBoth() : both();
        String from = subquery ? from(this.left) + " WHERE " + (type.equals("ANTI") ? "NOT " : "") + exists(theta)
                : type.equals("NATURAL") ? natural(this.left, this.right) : type.equals("CROSS") ? join(type, null) + " WHERE " + theta : join(type, theta);
        List<Integer> kept = Randomly.nonEmptySubset(IntStream.range(0, wide.size()).boxed().collect(Collectors.toList()));
        List<Column> narrow = kept.stream().map(wide::get).collect(Collectors.toList());
        String names = IntStream.range(0, kept.size()).mapToObj(i -> "w.f" + kept.get(i) + " AS f" + i).collect(Collectors.joining(", "));
        String inner = "SELECT " + cols(wide) + from;
        equal("M1", narrow, "SELECT " + cols(narrow) + from, "SELECT " + names + " FROM (" + inner + ") w",
                "WITH w AS " + Randomly.fromOptions("", "MATERIALIZED ", "NOT MATERIALIZED ") + "(" + inner + ") SELECT " + names + " FROM w");
    }

    // ------------------------------------------------------------------------------------- DBMS-specific rules



    /** The indexed copy of X for rule 30, built once per schema; returns its name and the indexed column's name. */
    private String indexed() throws SQLException {
        String index = "srs_index_" + this.left.name;
        String keyName = this.scratch.get(index);
        if (keyName == null) {
            Column chosen = Randomly.fromList(this.left.columns);
            keyName = ddl(index, "DROP TABLE IF EXISTS " + index, "CREATE TABLE " + index + " AS SELECT row_number() OVER () AS srs_id, row_number() OVER () % 3 AS srs_g, t.* FROM "
                    + quote(this.left.name) + " t", "CREATE UNIQUE INDEX " + index + "_id ON " + index + " (srs_id)", "CREATE INDEX " + index + "_ga ON " + index + " (srs_g, "
                            + quote(chosen.name) + ")", "ANALYZE " + index) ? chosen.name : "";
            this.scratch.put(index, keyName);
        }
        if (keyName.isEmpty()) {
            throw new IgnoreMeException("SCRATCH_OBJECT");
        }
        return index + " " + keyName;
    }

    // ------------------------------------------------------------------------------------------ Predicate layer

    /** One atomic predicate over the scope; safe atoms never separate equal values (0 and -0, 1 and 1.0). */
    private String atom(List<Column> scope, boolean safe) {
        Column a = Randomly.fromList(scope);
        String c = col(a);
        List<Column> peers = scope.stream().filter(b -> b != a && compatible(a, b)).collect(Collectors.toList());
        List<Column> across = peers.stream().filter(b -> b.table != a.table).collect(Collectors.toList());
        String v = peers.isEmpty() || Randomly.getBoolean() ? literal(a, false) : col(Randomly.fromList(across.isEmpty() ? peers : across));
        String op = Randomly.fromOptions("=", "!=", "<>", "<", "<=", ">", ">=");
        switch (pick(14)) {
        case 0:
            return c + (Randomly.getBoolean() ? " IS NULL" : " IS NOT NULL");
        case 1:
            return c + (Randomly.getBoolean() ? " IN (" : " NOT IN (") + literal(a, false) + ", " + v + ")";
        case 2:
            if (isText(a)) {
                return c + Randomly.fromOptions(" LIKE ", " NOT LIKE ", " GLOB ", " NOT GLOB ") + Randomly.fromOptions(literal(a, false), "'%a%'", "'a%'", "'% '", "'_'", "'*a*'", "'[a-z]*'");
            }
            break;
        case 3:
            return c + Randomly.fromOptions(" BETWEEN ", " NOT BETWEEN ") + literal(a, false) + " AND " + literal(a, false);
        case 4:
            if (!safe) {
                return Randomly.fromOptions(c, not(c), c + " IS TRUE", c + " IS FALSE", c + " IS NOT TRUE");
            }
            break;
        case 5:
            return c + Randomly.fromOptions(" IS NOT DISTINCT FROM ", " IS DISTINCT FROM ") + (pick(3) == 0 ? "NULL" : v);
        case 6:
            return "COALESCE(" + c + ", " + c + ") " + op + " " + v;
        case 7:
            if (isNumeric(a)) {
                return Randomly.fromOptions("ABS(" + c + ")", "COALESCE(" + c + ", 0)") + " " + op + " " + v;
            } else if (isText(a)) {
                return Randomly.fromOptions("LENGTH(" + c + ") " + op + " " + pick(9), "COALESCE(" + c + ", '') " + op + " " + v, c + " COLLATE " + Randomly.fromOptions("NOCASE", "RTRIM") + " " + op + " " + v);
            }
            break;
        case 8:
            List<Column> others = scope.stream().filter(b -> b.table != a.table).collect(Collectors.toList());
            if (!safe && !others.isEmpty()) {
                return "CAST(" + c + " AS TEXT) " + op + " CAST(" + col(Randomly.fromList(others)) + " AS TEXT)";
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

    /** A random AND/OR tree over the given number of atoms; one node in ten is negated. */
    private String tree(List<Column> scope, int atoms, boolean safe) {
        if (scope.isEmpty()) {
            throw new IgnoreMeException("NO_COLUMNS");
        }
        return SRSProSupport.tree(atoms, () -> atom(scope, safe));
    }

    /**
     * A predicate over the scope: an expression of SQLite's own generator, or a tree of one to four atoms. Up to four
     * generated expressions are tried and the first that evaluates on the scope is kept.
     */
    private String predicate(List<Column> scope) {
        if (chance(this.options.getSRSRecursivePredicateProbability()) && scope.stream().noneMatch(c -> c.table == this.extra)) {
            List<SQLite3Column> columns = scope.stream().map(c -> (SQLite3Column) c.raw).collect(Collectors.toList());
            String from = from(this.left) + (scope.stream().anyMatch(c -> c.table == this.right) ? " CROSS JOIN " + this.right.from + " r" : "");
            for (int i = 0; i < 4; ++i) {
                try {
                    String sql = SQLite3ToStringVisitor.asString(new SQLite3ExpressionGenerator(this.state).setColumns(columns).generateExpression());
                    for (Column column : scope) {
                        sql = rebind(sql, column.raw.getFullQualifiedName(), col(column));
                        sql = rebind(sql, quote(column.table.name) + "." + quote(column.name), col(column));
                    }
                    if (!sql.isEmpty() && SRSProSupport.isRepeatable(sql) && probe(Collections.singletonList(sql), from, null) != null) {
                        return sql;
                    }
                } catch (IgnoreMeException | SQLException rejected) {
                    // this expression does not bind; try the next one
                }
            }
        }
        int percentile = pick(100);
        return tree(scope, percentile < 60 ? 1 : percentile < 85 ? 2 : percentile < 95 ? 3 : 4, false);
    }

    /**
     * Picks {@code arity} predicates over the scope. Unless drawn raw, eight candidates are evaluated on 32 rows of
     * the given FROM clause and the combination that populates the most parts is kept (non-vacuity).
     */
    private List<String> choose(List<Column> scope, int arity, String from, String where) throws SQLException {
        boolean raw = chance(this.options.getSRSPredicateRawProbability());
        List<String> candidates = Stream.generate(() -> predicate(scope)).limit(raw ? arity : CANDIDATES).collect(Collectors.toList());
        return raw ? candidates : SRSProSupport.choose(candidates, arity, sample -> probe(sample, from, where));
    }

    /** Truth values (1 TRUE, 0 FALSE, 2 UNKNOWN) of the candidates on a sample; null on an expected error. */
    List<byte[]> probe(List<String> candidates, String from, String where) throws SQLException {
        return SRSProSupport.probe(this.state, candidates, from + (where == null ? "" : " WHERE " + where) + " LIMIT " + SAMPLE_ROWS, this.options.getSRSPredicateProbeTimeoutSeconds(), this.errors,
                error -> String.valueOf(error.getMessage()).contains("SQLITE_INTERRUPT"));
    }

    /**
     * A pair φ ≡ ψ with the same truth value on every row, built by one identity of P1-P23 from predicates p, q, r
     * and comparison operands a, b, v, w, and returned with the identity's ID. The identities hold anywhere in a
     * predicate (level K), so the pair may be nested under NOT, AND or OR.
     */
    private String[] equivalent(List<Column> scope, String from, boolean safe) throws SQLException {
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
        case 26: e = new String[] { unknown(p), and(not(is(p, "TRUE")), not(is(p, "FALSE"))), "P19" }; break;
        case 27: e = new String[] { "(" + p + ") IS NULL", not("(" + p + ") IS NOT NULL"), "P19" }; break;
        case 28: e = new String[] { not(a + " " + pair[0] + " " + b), a + " " + pair[1] + " " + b, "P20" }; break;
        case 29: e = new String[] { a + " BETWEEN " + v + " AND " + w, a + " >= " + v + " AND " + a + " <= " + w, "P21" }; break;
        case 30: e = new String[] { a + " NOT BETWEEN " + v + " AND " + w, a + " < " + v + " OR " + a + " > " + w, "P21" }; break;
        case 31: e = new String[] { a + " IN (" + v + ", " + w + ", " + b + ")", a + " = " + v + " OR " + a + " = " + w + " OR " + a + " = " + b, "P22" }; break;
        case 32: e = new String[] { a + " NOT IN (" + v + ", " + w + ")", a + " <> " + v + " AND " + a + " <> " + w, "P22" }; break;
        default: e = new String[] { a + " IS NOT DISTINCT FROM " + b, or(a + " = " + b + " AND " + a + " IS NOT NULL AND " + b + " IS NOT NULL", a + " IS NULL AND " + b + " IS NULL"), "P23" };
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

    /** p IS UNKNOWN, which SQLite writes as p IS NULL. */
    private static String unknown(String p) {
        return "(" + p + ") IS NULL";
    }

    /** p itself or a level-K rewrite of it (P5, P6, P13, P15), used where a rule writes p a second time (C2). */
    private static String alt(String p) {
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
    private String[] comparison(List<Column> scope) {
        Column a = Randomly.fromList(scope);
        List<Column> peers = scope.stream().filter(b -> b != a && b.type.equals(a.type)).collect(Collectors.toList());
        String v = literal(a, true);
        return new String[] { col(a), peers.isEmpty() || Randomly.getBoolean() ? v : col(Randomly.fromList(peers)), v, literal(a, true) };
    }

    /** Two predicates that are never TRUE on the same row: complements, or opposite tests of one operand under two contexts. */
    private String[] opposite(List<Column> scope) {
        String[] o = comparison(scope);
        String p = predicate(scope);
        String[][] tests = { { " IS NULL", " IS NOT NULL" }, { " > " + o[1], " <= " + o[1] }, { " < " + o[1], " >= " + o[1] }, { " = " + o[1], " <> " + o[1] },
                { " IS NOT DISTINCT FROM " + o[1], " IS DISTINCT FROM " + o[1] }, { " IN (" + o[2] + ", " + o[3] + ")", " NOT IN (" + o[2] + ", " + o[3] + ")" } };
        int test = pick(tests.length + 3);
        return test >= tests.length ? new String[] { p, not(p) } : new String[] { and(p, o[0] + tests[test][0]), and(predicate(scope), o[0] + tests[test][1]) };
    }

    /** A condition on a column of the table that is never TRUE when the column is NULL, optionally against the other columns. */
    private String nullRejecting(Table table, List<Column> others) {
        Column b = Randomly.fromList(table.columns);
        String c = col(b);
        List<Column> peers = others.stream().filter(a -> a.type.equals(b.type)).collect(Collectors.toList());
        String v = peers.isEmpty() || Randomly.getBoolean() ? literal(b, false) : col(Randomly.fromList(peers));
        return Randomly.fromOptions(c + " IS NOT NULL", c + " " + Randomly.fromOptions("=", "<>", "<", "<=", ">", ">=") + " " + v, c + " IN (" + v + ", " + literal(b, false) + ")",
                c + " BETWEEN " + literal(b, false) + " AND " + literal(b, false), c + " NOT IN (" + literal(b, false) + ")");
    }

    /** A context condition, written directly or as EXISTS (SELECT COUNT(*) HAVING c). */
    private String context(List<Column> scope) {
        String c = predicate(scope);
        return pick(4) == 0 ? "EXISTS (SELECT COUNT(*) HAVING " + c + ")" : c;
    }

    /**
     * A literal for the column: an observed value (any storage class, as SQLite stores it) or a boundary value of the
     * column's affinity; a column without affinity also gets text and blob values. Exact literals of an INTEGER
     * column are integers, as P21, P22, P28 and P32 require.
     */
    private String literal(Column column, boolean exact) {
        List<String> seen = this.observed.get(column.key());
        if (seen != null && !seen.isEmpty() && chance(this.options.getSRSObservedLiteralProbability())) {
            return Randomly.fromList(seen);
        }
        String small = String.valueOf(pick(201) - 100);
        String text = Randomly.fromOptions("''", "' '", "'a'", "'A'", "'0'", "'%'", "'_'", "'a '", "'00'", "'-0'", "'1'", "'" + "abcXYZ019 ".substring(pick(5), 5 + pick(6)) + "'");
        String number = exact && isInteger(column) ? Randomly.fromOptions("-1", "0", "1", "2", "2147483647", "-2147483648", "9223372036854775807", small)
                : Randomly.fromOptions("-1", "-0.5", "-0.0", "0", "0.0", "0.5", "1", "2", "2147483647", "-2147483648", "2147483647.5", "1e308", small);
        return isText(column) ? text : isNumeric(column) || exact ? number : Randomly.fromOptions(number, text, "x'00'", "x''", "NULL");
    }

    // ---------------------------------------------------------------------------------------------- Propagation

    private void equal(String ids, List<Column> out, String... queries) throws SQLException {
        for (int i = 1; i < queries.length; ++i) {
            relate(ids, Form.EQUAL, out, list(queries[i - 1]), list(queries[i]));
        }
    }

    /**
     * Entry point of every rule. EQUAL and UNION state that the UNION ALL of the left queries equals that of the right
     * ones, INTERSECT that left[0] = right[0] ∩ right[1] (bag intersection), DISJOINT that left[0] and right[0] share no row.
     * The relation is checked after synthesis and, for every second family, again after propagation. out describes
     * the result columns f0..: the source column, or null for a computed value.
     */
    private void relate(String ids, Form form, List<Column> out, List<String> left, List<String> right) throws SQLException {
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
        boolean intersect = SRSProSupport.signless(out) && (form == Form.INTERSECT || Randomly.getBoolean());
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
        } else {
            String p = predicate(known);
            String[] parts = { p, not(p), unknown(p) };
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
     * Propagation (Section 4.2): extends every query of the family by the same shared operations, in execution order,
     * and checks the relation that the transfer table yields.
     * join with Z, WHERE, SELECT list: kept by every form (the SELECT list only by equivalence and union)
     * DISTINCT: kept; a union becomes a set union
     * GROUP BY + COUNT/MIN/MAX/SUM: kept by equivalence; a union holds per key (counts add, MIN and MAX combine)
     * HAVING: on keys kept; on aggregate values a union is first reconstructed (SUM over the grouped branches)
     * ORDER BY + LIMIT: kept by equivalence as a sequence; a union is first reconstructed (UNION ALL); an intersection, which
     * SQLite cannot reconstruct without INTERSECT ALL, keeps only the row-level steps and DISTINCT
     * A disjoint pair keeps any restriction, and each side may receive its own (C3); aggregation ends it.
     */
    private void propagate(Form form, List<Column> synthesized, List<String> left, List<String> right) throws SQLException {
        StringBuilder path = new StringBuilder("CHAIN");
        String[] block = { "SELECT s.* FROM (", ") s" };
        List<Column> out = rowLevel(form, synthesized, block, path);
        List<String> l = left.stream().map(query -> block[0] + query + block[1]).collect(Collectors.toList());
        List<String> r = right.stream().map(query -> block[0] + query + block[1]).collect(Collectors.toList());
        int width = out.size();
        if (form == Form.DISJOINT) {
            String a = restrict(l.get(0), out);
            String b = restrict(r.get(0), out);
            verify(Check.DISJOINT, path + ">RESTRICT", list(a), list(b));
            if (SRSProSupport.signless(out)) {
                ComparatorHelper.assumeResultSetIsEmpty(execute(path + ">INTERSECT", setOp(a, "INTERSECT", b)), label(path + ">INTERSECT", setOp(a, "INTERSECT", b)), this.state);
            }
            return;
        }
        int operation = pick(6);
        if (form == Form.INTERSECT && operation == 1 && Randomly.getBoolean()) {
            verify(Check.BAG, path + ">DISTINCT>INTERSECT", list(distinct(l.get(0))), list(setOp(r.get(0), "INTERSECT", r.get(1))));
            return;
        }
        if (form == Form.UNION && (operation >= 4 || Randomly.getBoolean())) {
            l = list(unionAll(l));
            r = list(unionAll(r));
            form = Form.EQUAL;
            path.append(">RECONSTRUCT");
        } else if (form == Form.INTERSECT) {
            operation %= 2;
        }
        boolean single = form == Form.EQUAL;
        Check check = form == Form.INTERSECT ? Check.INTERSECTION : Check.BAG;
        if (operation == 0) {
            verify(check, path.toString(), l, r);
        } else if (operation == 1) {
            verify(form == Form.UNION ? Check.SET : check, path + ">DISTINCT", l.stream().map(SQLite3SRSProOracle::distinct).collect(Collectors.toList()),
                    r.stream().map(SQLite3SRSProOracle::distinct).collect(Collectors.toList()));
        } else if (operation == 2) {
            List<Integer> keys = Randomly.nonEmptySubset(IntStream.range(0, width).boxed().collect(Collectors.toList()), 1 + pick(Math.min(width, 2)));
            List<Integer> values = IntStream.range(0, width).filter(i -> !keys.contains(i) && out.get(i) != null && isNumeric(out.get(i))).boxed().collect(Collectors.toList());
            int value = values.isEmpty() || Randomly.getBoolean() ? -1 : Randomly.fromList(values);
            String kinds = value < 0 ? "+" : isInteger(out.get(value)) ? "+<>+" : "+<>";
            List<Column> onlyKeys = IntStream.range(0, width).mapToObj(i -> keys.contains(i) ? out.get(i) : null).collect(Collectors.toList());
            List<Column> keyColumns = onlyKeys.stream().filter(c -> c != null).collect(Collectors.toList());
            int having = pick(3);
            String onKeys = having == 1 && !keyColumns.isEmpty() ? " HAVING " + onOutput(tree(keyColumns, 1, true), onlyKeys, "s") : "";
            String onCount = having == 2 ? " " + Randomly.fromOptions(">", ">=", "=", "<=") + " " + pick(3) : null;
            List<String> gl = new ArrayList<>();
            List<String> gr = new ArrayList<>();
            for (String query : l) {
                gl.add(grouped(query, out, keys, value) + onKeys + (onCount != null && l.size() == 1 ? " HAVING COUNT(*)" + onCount : ""));
            }
            for (String query : r) {
                gr.add(grouped(query, out, keys, value) + onKeys + (onCount != null && r.size() == 1 ? " HAVING COUNT(*)" + onCount : ""));
            }
            path.append(">GROUP").append(having == 0 ? "" : ">HAVING");
            if (single || onCount != null) {
                String limit = Randomly.getBoolean() ? null : " LIMIT " + (1 + pick(10));
                String ql = regroup(gl, keys.size(), kinds, onCount);
                String qr = regroup(gr, keys.size(), kinds, onCount);
                int columns = keys.size() + kinds.length();
                if (limit == null) {
                    verify(Check.BAG, path.toString(), list(ql), list(qr));
                } else {
                    verify(Check.SEQUENCE, path + ">ORDER>LIMIT", list(ordered(ql, columns, limit)), list(ordered(qr, columns, limit)));
                }
            } else {
                verifyValues(path.toString(), gl, gr, keys.size(), kinds);
            }
        } else if (operation == 3) {
            int column = pick(width);
            boolean numeric = out.get(column) != null && isNumeric(out.get(column));
            String aggregate = "SELECT COUNT(*) AS f0, COUNT(s.f" + column + ") AS f1" + (numeric ? ", MIN(s.f" + column + ") AS f2, MAX(s.f" + column + ") AS f3" : "")
                    + (single ? ", COUNT(DISTINCT s.f" + column + ") AS f4" : "") + " FROM (";
            String suffix = ") s" + (single && Randomly.getBoolean() ? " HAVING COUNT(*) " + Randomly.fromOptions(">", ">=", "=", "<=") + " " + pick(3) : "");
            List<String> al = l.stream().map(query -> aggregate + query + suffix).collect(Collectors.toList());
            List<String> ar = r.stream().map(query -> aggregate + query + suffix).collect(Collectors.toList());
            path.append(">AGGREGATE");
            if (single) {
                verify(Check.BAG, path.toString(), al, ar);
            } else {
                verifyValues(path.toString(), al, ar, 0, numeric ? "++<>" : "++");
            }
        } else {
            String limit = " LIMIT " + (1 + pick(10)) + (Randomly.getBoolean() ? "" : " OFFSET " + pick(3));
            String ql = operation == 4 ? l.get(0) : distinct(l.get(0));
            String qr = operation == 4 ? r.get(0) : distinct(r.get(0));
            verify(Check.SEQUENCE, path + (operation == 4 ? "" : ">DISTINCT") + ">ORDER>LIMIT", list(ordered(ql, width, limit)), list(ordered(qr, width, limit)));
        }
    }

    /**
     * The row-level steps of a chain, which every form keeps: a join with the common input Z (inner, left, EXISTS or
     * NOT EXISTS, the queries on the preserved side), a WHERE filter, and a SELECT list that keeps some columns.
     * block receives the text before and after each query; the result describes the new output columns.
     */
    private List<Column> rowLevel(Form form, List<Column> out, String[] block, StringBuilder path) {
        List<Column> known = out.stream().filter(c -> c != null).collect(Collectors.toList());
        int width = out.size();
        if (!known.isEmpty() && known.stream().noneMatch(c -> c.table == this.extra) && chance(25)) {
            String theta = onOutput(tree(concat(known, this.extra.columns), 1 + pick(2), false), out, "s");
            int kind = pick(4);
            if (kind < 2) {
                block[0] = "SELECT s.*" + IntStream.range(0, this.extra.columns.size()).mapToObj(i -> ", " + col(this.extra.columns.get(i)) + " AS f" + (width + i)).collect(Collectors.joining()) + " FROM (";
                block[1] += (kind == 0 ? " INNER JOIN " : " LEFT JOIN ") + this.extra.from + " z ON " + theta;
                out = concat(out, this.extra.columns);
            } else {
                block[1] += " WHERE " + (kind == 2 ? "" : "NOT ") + "EXISTS (SELECT 1 FROM " + this.extra.from + " z WHERE " + theta + ")";
            }
            path.append(">JOIN");
        }
        if (!known.isEmpty() && Randomly.getBoolean()) {
            block[1] += (block[1].contains(" WHERE ") ? " AND (" : " WHERE (") + onOutput(predicate(known), out, "s") + ")";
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

    /** A further restriction of one side of a disjoint pair (C3): its own filter, DISTINCT or LIMIT. */
    private String restrict(String query, List<Column> out) {
        List<Column> known = out.stream().filter(c -> c != null).collect(Collectors.toList());
        int kind = pick(4);
        if (kind == 0 && !known.isEmpty()) {
            return "SELECT t.* FROM (" + query + ") t WHERE " + onOutput(predicate(known), out, "t");
        }
        return kind == 1 ? "SELECT DISTINCT t.* FROM (" + query + ") t" : kind == 2 ? "SELECT t.* FROM (" + query + ") t LIMIT " + (1 + pick(10)) : query;
    }

    private static String distinct(String query) {
        return "SELECT DISTINCT * FROM (" + query + ") s";
    }

    /** GROUP BY the key columns with COUNT(*) and, for a numeric value column, MIN, MAX and (integers only) SUM. */
    private String grouped(String query, List<Column> out, List<Integer> keys, int value) {
        int n = keys.size();
        String select = IntStream.range(0, n).mapToObj(i -> "s.f" + keys.get(i) + " AS f" + i).collect(Collectors.joining(", "));
        String aggregates = ", COUNT(*) AS f" + n + (value < 0 ? "" : ", MIN(s.f" + value + ") AS f" + (n + 1) + ", MAX(s.f" + value + ") AS f" + (n + 2)
                + (isInteger(out.get(value)) ? ", SUM(CAST(s.f" + value + " AS INTEGER)) AS f" + (n + 3) : ""));
        return "SELECT " + select + aggregates + " FROM (" + query + ") s GROUP BY " + keys.stream().map(i -> "s.f" + i).collect(Collectors.joining(", "));
    }

    /** Aggregate-level reconstruction (Section 4.3): adds up the grouped branches per key, then filters on the combined count. */
    private String regroup(List<String> grouped, int keys, String kinds, String having) {
        if (grouped.size() == 1) {
            return grouped.get(0);
        }
        String names = names("u", keys);
        String values = IntStream.range(0, kinds.length()).mapToObj(i -> (kinds.charAt(i) == '+' ? "SUM" : kinds.charAt(i) == '<' ? "MIN" : "MAX") + "(u.f" + (keys + i) + ") AS f" + (keys + i))
                .collect(Collectors.joining(", "));
        return "SELECT " + names + ", " + values + " FROM (" + unionAll(grouped) + ") u GROUP BY " + names + (having == null ? "" : " HAVING SUM(u.f" + keys + ")" + having);
    }

    /** ORDER BY all columns, so that ties occur only between rows that compare equal, then the limit. */
    private static String ordered(String query, int width, String limit) {
        return "SELECT * FROM (" + query + ") o ORDER BY " + names("o", width) + limit;
    }

    /** Results checking (Section 5) on the rows that the queries of the two sides return. */
    private void verify(Check check, String stage, List<String> left, List<String> right) throws SQLException {
        SRSProSupport.verify(check, run(stage + ":L", left), run(stage + ":R", right), label(stage + ":L", String.join(" ;; ", left)), label(stage + ":R", String.join(" ;; ", right)), this.state);
    }

    private void verifyValues(String stage, List<String> left, List<String> right, int keys, String kinds) throws SQLException {
        SRSProSupport.verifyValues(run(stage + ":L", left), run(stage + ":R", right), keys, kinds, label(stage + ":L", String.join(" ;; ", left)), label(stage + ":R", String.join(" ;; ", right)), this.state);
    }

    private List<List<List<String>>> run(String role, List<String> queries) throws SQLException {
        return SRSProSupport.run(role, queries, this::execute);
    }

    // ---------------------------------------------------------------------------------------------- SQL helpers

    /**
     * True for a view whose rows may change between two evaluations (an aggregate, whose bare columns come from an
     * arbitrary row, a LIMIT, a window function or a random function) or whose columns may carry a NOCASE or RTRIM
     * collation, which the schema does not report for views.
     */
    private boolean nondeterministic(SQLite3Table table) {
        if (!table.isView()) {
            return false;
        }
        return this.views.computeIfAbsent(table.getName(), name -> {
            StringBuilder sql = new StringBuilder();
            try {
                SRSProSupport.query(this.state, "SELECT sql FROM sqlite_master WHERE name = '" + name.replace("'", "''") + "' UNION ALL SELECT sql FROM sqlite_temp_master WHERE name = '"
                        + name.replace("'", "''") + "'", row -> sql.append(row.getString(1)));
            } catch (SQLException unreadable) {
                return true;
            }
            return sql.toString().toUpperCase(java.util.Locale.ROOT).matches("(?s).*(\\b(COUNT|SUM|AVG|TOTAL|MIN|MAX|GROUP_CONCAT|STRING_AGG|JSON_GROUP_ARRAY|JSON_GROUP_OBJECT|RANDOM|RANDOMBLOB|CHANGES|TOTAL_CHANGES|LAST_INSERT_ROWID)\\s*\\(|\\bLIMIT\\b|\\bOVER\\b|COLLATE\\s+(NOCASE|RTRIM)).*");
        });
    }

    /** An input under its alias (C1), without its NOCASE and RTRIM columns: the table or view or, one time in five, a filtered derived table. */
    private Table input(SQLite3Table raw, String alias) throws SQLException {
        Table table = new Table(raw, alias, quote(raw.getName()), column -> String.valueOf(column.getType()));
        prime(table);
        table.columns.removeIf(column -> ((SQLite3Column) column.raw).getCollateSequence() != null && ((SQLite3Column) column.raw).getCollateSequence() != SQLite3CollateSequence.BINARY);
        if (table.columns.isEmpty()) {
            throw new IgnoreMeException("NO_COLUMNS");
        }
        if (chance(20)) {
            table.from = "(SELECT " + star(table) + " FROM " + table.from + " " + alias + " WHERE " + tree(table.columns, 1, false) + ")";
        }
        return table;
    }

    private String theta() {
        return predicate(both());
    }

    private List<Column> both() {
        return concat(this.left.columns, this.right.columns);
    }

    private List<Column> storedBoth() {
        return concat(shared(this.left), shared(this.right));
    }

    private List<Column> scope(String theta) {
        return theta == null ? this.left.columns : both();
    }

    private String source(String theta) {
        return theta == null ? from(this.left) : join("INNER", theta);
    }

    private static String from(Table table) {
        return " FROM " + table.from + " " + table.alias;
    }

    private String join(String type, String theta) {
        return joinOn(this.left.from, type, theta);
    }

    /** FROM x l <join> Y r [ON θ]; INNER takes this check's spelling of the inner join (INNER JOIN or JOIN). */
    private String joinOn(String x, String type, String theta) {
        return " FROM " + x + " l " + (type.equals("INNER") ? this.inner : type + " JOIN") + " " + this.right.from + " r" + (theta == null ? "" : " ON " + theta);
    }

    /** FROM a NATURAL JOIN b; an input is projected to the columns kept in it, so that a column left out is no join column. */
    private String natural(Table a, Table b) {
        return " FROM " + Stream.of(a, b).map(t -> (t.from.startsWith("(") || t.columns.size() < t.raw.getColumns().size()
                ? "(SELECT " + shared(t).stream().map(this::col).collect(Collectors.joining(", ")) + " FROM " + t.from + " " + t.alias + ")" : t.from) + " " + t.alias).collect(Collectors.joining(" NATURAL JOIN "));
    }

    /** The columns X or Y gives to a NATURAL JOIN. */
    private static List<Column> shared(Table table) {
        return table.columns;
    }

    private String exists(String theta) {
        return "EXISTS (SELECT 1 FROM " + this.right.from + " r WHERE " + theta + ")";
    }

    /** SELECT of all columns of X, or of X JOIN Y ON θ, with the filter p placed in WHERE, ON or an outer block. */
    private String filter(String theta, String p, String site) {
        List<Column> scope = scope(theta);
        String select = "SELECT " + cols(scope);
        if (site.equals("WHERE")) {
            return select + source(theta) + " WHERE " + p;
        } else if (site.equals("ON")) {
            return select + (theta == null ? from(this.left) + " INNER JOIN (SELECT 1 AS srs_one) srs_unit ON " + p : join("INNER", and(theta, p)));
        }
        return refilter(select + source(theta), p, scope, site);
    }

    /** Filters a query with columns f0.. in an outer block; p is written over the source columns given by out. */
    private String refilter(String query, String p, List<Column> out, String site) {
        String block = "SELECT " + names("s", out.size()) + " FROM (" + query + ") s";
        return block + (site.equals("ON") ? " INNER JOIN (SELECT 1 AS srs_one) srs_unit ON " : " WHERE ") + onOutput(p, out, "s");
    }

    private static String site() {
        return Randomly.fromOptions("WHERE", "ON", "OUTER");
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

    /** Input T(k, v) of the aggregate rules: key (as it is, bucketed, or as text) and value of a table, optionally all-NULL, filtered and duplicated. */
    private String keyValue(Table table, Column k, Column v, boolean bucket, boolean text) {
        String key = bucket ? "CASE WHEN " + col(k) + " IS NULL THEN NULL ELSE " + col(k) + " % 3 END" : text ? "CAST(" + col(k) + " AS TEXT)" : col(k);
        int filter = pick(4);
        String base = "SELECT " + key + " AS k, " + (pick(5) == 0 ? nullOf(v) : col(v)) + " AS v" + from(table) + (filter == 0 ? " WHERE " + col(k) + " IS NOT NULL" : filter == 1 ? " WHERE " + predicate(table.columns) : "");
        return pick(4) == 0 ? base + " UNION ALL " + base : base;
    }

    /** The number of rows on which p is TRUE, in one of SQLite's three spellings. */
    private static String conditionalCount(String p) {
        return Randomly.fromOptions("COUNT(*) FILTER (WHERE " + p + ")", "COUNT(CASE WHEN " + p + " THEN 1 END)", "SUM(CASE WHEN " + p + " THEN 1 ELSE 0 END)");
    }

    /**
     * COUNT(*), MIN, MAX and (INTEGER columns only) SUM of a value as f1..; outer combines the same aggregates of a finer
     * grouping g. An INTEGER column may still hold REAL values, so the sum is taken over CAST(v AS INTEGER), which is exact.
     */
    private static String aggregates(String value, Column v, boolean outer) {
        String sum = isInteger(v) ? (outer ? ", SUM(g.f4) AS f4" : ", SUM(CAST(" + value + " AS INTEGER)) AS f4") : "";
        return outer ? "SUM(g.f1) AS f1, MIN(g.f2) AS f2, MAX(g.f3) AS f3" + sum : "COUNT(*) AS f1, MIN(" + value + ") AS f2, MAX(" + value + ") AS f3" + sum;
    }

    private static List<Column> aggregateOutput(Column k, Column v) {
        return isInteger(v) ? Arrays.asList(k, null, v, v, null) : Arrays.asList(k, null, v, v);
    }

    /** A column of X and a column of Y as join keys: of one type if there are such pairs, else comparable ones, else (if any) any two. */
    private Column[] keyPair(boolean any) {
        return SRSProSupport.keyPair(this.left.columns, this.right.columns, SQLite3SRSProOracle::compatible, any);
    }

    private long rows(Table table) {
        return Math.max(1L, ((SQLite3Table) table.raw).getNrRows(this.state));
    }

    /** The columns of an input under their own names, without the columns left out of it. */
    private String star(Table table) {
        return table.columns.stream().map(this::col).collect(Collectors.joining(", "));
    }

    private String col(Column column) {
        return column.table.alias + "." + quote(column.name);
    }

    private String cols(List<Column> columns) {
        return IntStream.range(0, columns.size()).mapToObj(i -> col(columns.get(i)) + " AS f" + i).collect(Collectors.joining(", "));
    }

    private static String names(String alias, int width) {
        return IntStream.range(0, width).mapToObj(i -> alias + ".f" + i).collect(Collectors.joining(", "));
    }

    /** NULL padding with the exact types of the columns it stands for, so that a UNION ALL keeps their types (Lemma 1(a)). */
    private String nulls(List<Column> columns, int offset) {
        return IntStream.range(0, columns.size()).mapToObj(i -> nullOf(columns.get(i)) + " AS f" + (offset + i)).collect(Collectors.joining(", "));
    }

    /** A NULL of the column's type: the value of an empty scalar subquery over the column. */
    private String nullOf(Column column) {
        return "(SELECT " + col(column) + " FROM " + column.table.from + " " + column.table.alias + " WHERE FALSE)";
    }

    /** Rewrites a predicate over source columns to the columns alias.f0.. of a query with the given output. */
    private String onOutput(String sql, List<Column> out, String alias) {
        return SRSProSupport.onOutput(sql, out, alias, this::col, "'", false);
    }

    private static String rebind(String sql, String target, String replacement) {
        return SRSProSupport.rebind(sql, target, replacement, "'", false);
    }

    private static String setOp(String first, String operator, String second) {
        return "SELECT * FROM (" + first + ") a " + operator + " SELECT * FROM (" + second + ") b";
    }

    private static String unionAll(List<String> queries) {
        return IntStream.range(0, queries.size()).mapToObj(i -> "SELECT * FROM (" + queries.get(i) + ") u" + i).collect(Collectors.joining(" UNION ALL "));
    }

    private static String quote(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }

    private static boolean isInteger(Column column) {
        return column != null && column.type.equals("INT");
    }

    private static boolean isNumeric(Column column) {
        return column.type.equals("INT") || column.type.equals("REAL");
    }

    private static boolean isText(Column column) {
        return column.type.equals("TEXT");
    }

    /** SQLite compares values of any two columns (by storage class, after the affinity conversions). */
    private static boolean compatible(Column first, Column second) {
        return true;
    }


    // ------------------------------------------------------------------------------------------------ Execution

    /**
     * Runs one query of a family and returns its canonical rows; a result is reused within a check. One query in ten
     * runs with a planner PRAGMA switched (automatic indexes off, reversed unordered scans, a tiny page cache).
     */
    List<List<String>> execute(String role, String query) throws SQLException {
        List<List<String>> rows = this.results.get(query);
        if (rows != null) {
            return rows;
        }
        String[] pragma = chance(10) ? Randomly.fromOptions(PRAGMAS) : null;
        if (pragma != null) {
            pragma(pragma[0], pragma[1]);
        }
        try {
            rows = SRSProSupport.fetch(label(role + (pragma == null ? "" : " pragma=" + pragma[0] + ":" + pragma[1]), query), this.errors, this.state, MAX_ROWS, this.attempt, role);
        } finally {
            if (pragma != null) {
                pragma(pragma[0], pragma[2]);
            }
        }
        this.results.put(query, rows);
        return rows;
    }

    private void pragma(String name, String value) throws SQLException {
        try (Statement statement = this.state.getConnection().createStatement()) {
            statement.execute("PRAGMA " + name + " = " + value);
        }
    }

    private String label(String role, String query) {
        return "/* SRSPro rule=" + this.rule + " ids=" + this.ids + " role=" + role + " */ " + query;
    }

    /** Runs statements that build a scratch object and records them for the reproduction log; returns false, now and for later checks, when SQLite rejects one. */
    private boolean ddl(String name, String... statements) throws SQLException {
        this.scratch.put(name, "");
        try (Statement statement = this.state.getConnection().createStatement()) {
            for (String sql : statements) {
                this.state.getState().logStatement(sql);
                statement.execute(sql);
            }
        } catch (SQLException rejected) {
            return false;
        }
        return true;
    }

    /** Samples 16 rows of a table for data-aware literals, once per schema, and notes whether it has rows. */
    void prime(Table table) throws SQLException {
        if (!this.primed.add(table.name)) {
            return;
        }
        try {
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
    }

    /** Turns an observed value into a literal of its own storage class, whatever the column's affinity. */
    private void observe(Column column, Object value) {
        String literal;
        if (value instanceof byte[]) {
            StringBuilder hex = new StringBuilder("x'");
            for (byte b : (byte[]) value) {
                hex.append(String.format("%02x", b));
            }
            literal = hex.append("'").toString();
        } else if (value instanceof Number) {
            try {
                literal = new BigDecimal(value.toString()).stripTrailingZeros().toPlainString();
            } catch (NumberFormatException notFinite) {
                return;
            }
        } else if (value != null && value.toString().indexOf('\u0000') < 0) {
            literal = "'" + value.toString().replace("'", "''") + "'";
        } else {
            return;
        }
        SRSProSupport.remember(this.observed, column, literal);
    }
}
