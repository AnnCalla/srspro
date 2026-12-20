package sqlancer.duckdb.oracle;

import java.util.stream.IntStream;
import java.util.stream.Stream;
import sqlancer.common.oracle.SRSProSupport.Form;
import static sqlancer.common.oracle.SRSProSupport.concat;
import static sqlancer.common.oracle.SRSProSupport.chance;
import static sqlancer.common.oracle.SRSProSupport.list;
import static sqlancer.common.oracle.SRSProSupport.not;
import static sqlancer.common.oracle.SRSProSupport.or;
import static sqlancer.common.oracle.SRSProSupport.pick;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import sqlancer.ComparatorHelper;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.SRSProCore;
import sqlancer.common.oracle.SRSProSupport.Check;
import sqlancer.common.oracle.SRSProSupport.Column;
import sqlancer.common.oracle.SRSProSupport.Table;
import sqlancer.common.oracle.SRSProSupport;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.duckdb.DuckDBErrors;
import sqlancer.duckdb.DuckDBOptions;
import sqlancer.duckdb.DuckDBProvider.DuckDBGlobalState;
import sqlancer.duckdb.DuckDBSchema.DuckDBColumn;
import sqlancer.duckdb.DuckDBSchema.DuckDBCompositeDataType;
import sqlancer.duckdb.DuckDBSchema.DuckDBTable;
import sqlancer.duckdb.DuckDBToStringVisitor;
import sqlancer.duckdb.gen.DuckDBExpressionGenerator;

/**
 * SRSPro oracle for DuckDB on the shared core {@link SRSProCore}. By default it draws the rules that found bugs in DuckDB: 1 (P1-P26),
 * 10 (J7-J9, with SEMI and ANTI JOIN) and 15 (J16-J18) from the core, and 23 (O1-O3, O6, and the signed-zero order
 * check) below. VARCHAR columns with a COLLATE clause are left out, so text compares exactly; zero signs compare equal
 * (duckdb issue 25417). Skipped checks record the class of the expected error.
 * The other inventory rules it supports are registered as spares, which run only when forced with --srs-rule.
 */
public class DuckDBSRSProOracle extends SRSProCore<DuckDBGlobalState> {
    private final DuckDBOptions options;
    private final Map<String, String> sqlTypes = new HashMap<>();
    private final Map<String, Set<String>> collated = new HashMap<>();

    public DuckDBSRSProOracle(DuckDBGlobalState state) {
        super(state, state.getDbmsSpecificOptions().getSRSProStatistics(), "DuckDB", new RecordingErrors());
        this.options = state.getDbmsSpecificOptions();
        this.errors.addAll(DuckDBErrors.getExpressionErrors().stream().filter(error -> !error.contains("does not have a column named") && !error.contains("syntax error at or near"))
                .collect(Collectors.toList()));
        this.errors.addAll(Arrays.asList("Invalid Input Error: unexpected", "Argument index"));
        rule(1, this::filterForms);
        rule(10, this::semiJoinForms);
        rule(15, this::outerJoinDecomposition);
        rule(23, this::limitForms);
        spare(2, this::filterIntersection);
        spare(3, this::filterDisjointness);
        spare(4, this::filterPartition);
        spare(5, this::filterAcrossSetOperations);
        spare(6, this::filterAcrossJoins);
        spare(7, this::filterAcrossGrouping);
        spare(8, this::joinCommutation);
        spare(9, this::joinForms);
        spare(11, this::outerJoinSimplification);
        spare(12, this::outerJoinIntersection);
        spare(13, this::semiAntiDisjointness);
        spare(14, this::semiAntiPartition);
        spare(16, this::joinReassociation);
        spare(17, this::setOperationForms);
        spare(18, this::setOperationAsJoin);
        spare(19, this::setOperationPartition);
        spare(20, this::aggregateForms);
        spare(21, this::aggregateAcrossJoin);
        spare(22, this::distinctAcrossJoinAndUnion);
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
        List<DuckDBTable> tables = this.state.getSchema().getDatabaseTables();
        if (tables.size() < 2) {
            throw new IgnoreMeException("FEWER_THAN_TWO_TABLES");
        }
        List<DuckDBTable> picked = Randomly.nonEmptySubset(tables, 2);
        this.left = input(picked.get(0), "l");
        this.right = input(picked.get(1), "r");
        this.extra = input(Randomly.fromList(tables), "z");
    }

    @Override
    protected void newSchema() {
        this.sqlTypes.clear();
        this.collated.clear();
    }

    @Override
    protected boolean fullJoin() {
        return true;
    }

    @Override
    protected String semiJoin(boolean anti, String condition) {
        return join(anti ? "ANTI" : "SEMI", condition);
    }

    /** One atomic predicate over the scope, typed for DuckDB; safe atoms never separate equal values (0 and -0). */
    @Override
    protected String atom(List<Column> scope, boolean safe) {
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
                return c + (Randomly.getBoolean() ? " LIKE " : " NOT LIKE ") + Randomly.fromOptions(literal(a, false), "'%a%'", "'a%'", "'% '", "'_'");
            }
            break;
        case 3:
            return c + Randomly.fromOptions(" BETWEEN ", " NOT BETWEEN ") + literal(a, false) + " AND " + literal(a, false);
        case 4:
            if (isBoolean(a)) {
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
                return Randomly.getBoolean() ? "LENGTH(" + c + ") " + op + " " + pick(9) : "COALESCE(" + c + ", '') " + op + " " + v;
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

    /**
     * A predicate over the scope: an expression of DuckDB's own generator, or a tree of one to four atoms. The
     * generator is untyped, so up to four of its expressions are tried and the first that evaluates on the scope is kept.
     */
    @Override
    protected String predicate(List<Column> scope) {
        if (chance(this.options.getSRSRecursivePredicateProbability()) && scope.stream().noneMatch(c -> c.table == this.extra)) {
            List<DuckDBColumn> columns = scope.stream().map(c -> (DuckDBColumn) c.raw).collect(Collectors.toList());
            String from = from(this.left) + (scope.stream().anyMatch(c -> c.table == this.right) ? " CROSS JOIN " + this.right.from + " r" : "");
            for (int i = 0; i < 4; ++i) {
                try {
                    String sql = DuckDBToStringVisitor.asString(new DuckDBExpressionGenerator(this.state).setColumns(columns).generateExpression());
                    for (Column column : scope) {
                        sql = rebind(sql, column.raw.getFullQualifiedName(), col(column));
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
     * A literal that is valid input for the column's type: an observed value or a boundary value. Exact literals are
     * cast to the column's declared type, as P21, P22, P28 and P32 require (an IN list and a comparison may otherwise
     * resolve to different types).
     */
    @Override
    protected String literal(Column column, boolean exact) {
        if (exact && this.sqlTypes.containsKey(column.key())) {
            return "CAST(" + literal(column, false) + " AS " + this.sqlTypes.get(column.key()) + ")";
        }
        List<String> seen = this.observed.get(column.key());
        if (seen != null && !seen.isEmpty() && chance(this.options.getSRSObservedLiteralProbability())) {
            return Randomly.fromList(seen);
        }
        switch (column.type) {
        case "BOOLEAN":
            return Randomly.fromOptions("TRUE", "FALSE");
        case "VARCHAR":
            return Randomly.fromOptions("''", "' '", "'a'", "'A'", "'0'", "'%'", "'_'", "'a '", "'00'", "'-0'", "'" + "abcXYZ019 ".substring(pick(5), 5 + pick(6)) + "'");
        case "DATE":
            return "DATE " + Randomly.fromOptions("'1970-01-01'", "'1969-12-31'", "'1970-01-02'", "'1970-01-15'", "'2000-02-29'", "'0001-01-01'", "'9999-12-31'");
        case "TIMESTAMP":
            return "TIMESTAMP " + Randomly.fromOptions("'1970-01-01 00:00:00'", "'1969-12-31 23:59:59'", "'1970-01-01 00:00:01'", "'1970-01-15 12:00:00'", "'2000-02-29 00:00:00'", "'0001-01-01 00:00:00'",
                    "'9999-12-31 23:59:59'");
        default:
            String small = String.valueOf(pick(201) - 100);
            return exact && isInteger(column) ? Randomly.fromOptions("-1", "0", "1", "2", "2147483647", "-2147483648", small)
                    : Randomly.fromOptions("-1", "-0.5", "-0.0", "0", "0.0", "0.5", "1", "2", "2147483647", "-2147483648", "2147483647.5", small);
        }
    }

    /** Truth values (1 TRUE, 0 FALSE, 2 UNKNOWN) of the candidates on a sample; null on an expected error. */
    @Override
    protected List<byte[]> probe(List<String> candidates, String from, String where) throws SQLException {
        return SRSProSupport.probe(this.state, candidates, from + (where == null ? "" : " WHERE " + where) + " LIMIT " + SAMPLE_ROWS, 0, this.errors, error -> false);
    }

    /** Runs one query of a family and returns its canonical rows; a result is reused within a check. */
    @Override
    protected List<List<String>> execute(String role, String query) throws SQLException {
        List<List<String>> rows = this.results.get(query);
        if (rows != null) {
            return rows;
        }
        long started = System.nanoTime();
        try {
            rows = ComparatorHelper.getResultSetAllColumnAsStringExact(label(role, query), this.errors, this.state, true, MAX_ROWS);
        } catch (IgnoreMeException skipped) {
            throw skipped.getMessage() == null ? new IgnoreMeException("EXPECTED_QUERY_ERROR:" + errorCategory(((RecordingErrors) this.errors).lastExpected)) : skipped;
        }
        if (this.attempt != null) {
            this.attempt.query(role, rows.size(), System.nanoTime() - started);
        }
        this.results.put(query, rows);
        return rows;
    }

    @Override
    protected String quote(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }

    @Override
    protected boolean isInteger(Column column) {
        return column != null && column.type.equals("INT");
    }

    @Override
    protected boolean isNumeric(Column column) {
        return column.type.equals("INT") || column.type.equals("FLOAT");
    }

    @Override
    protected boolean isText(Column column) {
        return column.type.equals("VARCHAR");
    }

    /** Numbers compare with numbers; every other type only with itself. */
    @Override
    protected boolean compatible(Column first, Column second) {
        return isNumeric(first) ? isNumeric(second) : first.type.equals(second.type);
    }

    @Override
    protected String site() {
        return Randomly.fromOptions("WHERE", "ON", "OUTER");
    }

    /** The number of rows on which p is TRUE, in one of DuckDB's three spellings. */
    @Override
    protected String conditionalCount(String p) {
        return Randomly.fromOptions("COUNT(*) FILTER (WHERE " + p + ")", "COUNT(CASE WHEN " + p + " THEN 1 END)", "SUM(CASE WHEN " + p + " THEN 1 ELSE 0 END)");
    }

    @Override
    protected long rows(Table table) {
        return Math.max(1L, ((DuckDBTable) table.raw).getNrRows(this.state));
    }

    /**
     * Rule 23, limit forms (O1-O3, O6); τ orders by all columns, A = X WHERE p, B = X WHERE q.
     * O1: SELECT * FROM A ORDER BY τ LIMIT 2147483647 = SELECT * FROM A ORDER BY τ = SELECT * FROM A ORDER BY τ LIMIT ALL
     * O2: SELECT MIN(a) FROM A = SELECT (SELECT a FROM A WHERE a IS NOT NULL ORDER BY a LIMIT 1); MAX with DESC
     * O3: SELECT * FROM (SELECT * FROM A ORDER BY τ LIMIT n) s ORDER BY τ LIMIT m = SELECT * FROM A ORDER BY τ LIMIT min(m, n)
     * O6: SELECT * FROM (A UNION ALL B) ORDER BY τ LIMIT n
     *     = SELECT * FROM ((SELECT * FROM A ORDER BY τ LIMIT n) UNION ALL (SELECT * FROM B ORDER BY τ LIMIT n)) ORDER BY τ LIMIT n
     * With --srs-signed-zero-order-check, also: ORDER BY keeps the rows and their zero signs (signbit(v), 1.0 / v), duckdb issue 25417.
     */
    private void limitForms() throws SQLException {
        List<Column> scope = this.left.columns;
        int width = scope.size();
        List<String> pq = choose(scope, 2, from(this.left), null);
        String a = filter(null, pq.get(0), "WHERE");
        String b = filter(null, pq.get(1), "WHERE");
        int n = 1 + pick(10);
        int m = 1 + pick(10);
        if (this.options.getSRSSignedZeroOrderCheck() && scope.stream().anyMatch(column -> column.type.equals("FLOAT")) && pick(4) == 0) {
            String v = quote(scope.stream().filter(column -> column.type.equals("FLOAT")).findFirst().get().name);
            String signs = ") SELECT signbit(v) AS f0, 1.0 / v AS f1 FROM q";
            this.ids = "O";
            verify(Check.BAG, "SIGNED_ZERO_ORDER", list("WITH q AS MATERIALIZED (SELECT " + v + " AS v FROM " + quote(this.left.name) + signs),
                    list("WITH q AS MATERIALIZED (SELECT " + v + " AS v FROM " + quote(this.left.name) + " ORDER BY " + v + signs));
            return;
        }
        switch (pick(4)) {
        case 0:
            this.ids = "O1";
            verify(Check.SEQUENCE, "SYNTHESIS", list(ordered(a, width, " LIMIT 2147483647")), list(ordered(a, width, Randomly.fromOptions("", " LIMIT ALL"))));
            break;
        case 1:
            Column c = Randomly.fromList(scope);
            boolean max = Randomly.getBoolean();
            String p = Randomly.getBoolean() ? pq.get(0) : col(c) + " " + Randomly.fromOptions("<", "<=", "=", ">=", ">") + " " + literal(c, false);
            String where = from(this.left) + " WHERE (" + p + ")";
            equal("O2", Collections.singletonList(c), "SELECT " + (max ? "MAX(" : "MIN(") + col(c) + ") AS f0" + where,
                    "SELECT (SELECT " + col(c) + where + " AND " + col(c) + " IS NOT NULL ORDER BY " + col(c) + (max ? " DESC" : "") + " LIMIT 1) AS f0");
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

    private boolean isBoolean(Column column) {
        return column.type.equals("BOOLEAN");
    }

    /** An input under its alias (any input, Section III-B), without its collated columns: the table or view or, one time in five, a filtered derived table. */
    private Table input(DuckDBTable raw, String alias) throws SQLException {
        Table table = new Table(raw, alias, quote(raw.getName()), column -> ((DuckDBCompositeDataType) column.getType()).getPrimitiveDataType().name());
        prime(table);
        table.columns.removeIf(column -> this.collated.get(table.name).contains(column.name) || raw.isView() && column.name.equals("rowid"));
        if (table.columns.isEmpty()) {
            throw new IgnoreMeException("NO_COLUMNS");
        }
        if (chance(20)) {
            table.from = "(SELECT " + star(table) + " FROM " + table.from + " " + alias + " WHERE " + tree(table.columns, 1, false) + ")";
        }
        return table;
    }

    /** The columns of an input under their own names; unlike *, this keeps the rowid pseudo-column of a base table. */
    @Override
    protected String star(Table table) {
        return table.columns.stream().map(this::col).collect(Collectors.joining(", "));
    }

    /** Reads the declared column types and COLLATE clauses of a table and samples 16 of its rows for data-aware literals, once per schema. */
    void prime(Table table) throws SQLException {
        if (this.collated.containsKey(table.name)) {
            return;
        }
        Set<String> collations = new HashSet<>();
        this.collated.put(table.name, collations);
        try (Statement statement = this.state.getConnection().createStatement()) {
            try (ResultSet types = statement.executeQuery("SELECT c.column_name, c.data_type, t.sql FROM duckdb_columns() c LEFT JOIN duckdb_tables() t ON t.table_name = c.table_name WHERE c.table_name = '"
                    + table.name + "'")) {
                while (types.next()) {
                    this.sqlTypes.put(table.name + "." + types.getString(1), types.getString(2));
                    if (String.valueOf(types.getString(3)).matches("(?s).*\\b" + types.getString(1) + "\"? VARCHAR COLLATE.*")) {
                        collations.add(types.getString(1));
                    }
                }
            }
            try (ResultSet result = statement.executeQuery("SELECT " + table.columns.stream().map(c -> quote(c.name)).collect(Collectors.joining(", ")) + " FROM " + quote(table.name) + " LIMIT 16")) {
                while (result.next()) {
                    this.nonEmpty.add(table.name);
                    for (int i = 0; i < table.columns.size(); ++i) {
                        Column column = table.columns.get(i);
                        observe(column, column.type.equals("DATE") || column.type.equals("TIMESTAMP") ? result.getString(i + 1) : result.getObject(i + 1));
                    }
                }
            }
        } catch (SQLException error) {
            if (error.getMessage() == null || !this.errors.errorIsExpected(error.getMessage())) {
                throw error;
            }
        }
    }

    /** Turns an observed value into a literal of the column's type; temporal values are read as text so that the JVM time zone does not shift them. */
    private void observe(Column column, Object value) {
        if (value == null) {
            return;
        }
        String literal;
        if (isBoolean(column)) {
            literal = Boolean.parseBoolean(value.toString()) ? "TRUE" : "FALSE";
        } else if (isNumeric(column)) {
            try {
                literal = new BigDecimal(value.toString()).stripTrailingZeros().toPlainString();
            } catch (NumberFormatException notFinite) {
                return;
            }
        } else {
            literal = (isText(column) ? "" : column.type + " ") + "'" + value.toString().replace("'", "''") + "'";
        }
        SRSProSupport.remember(this.observed, column, literal);
    }

    /** The error class at the head of a DuckDB message (inside the driver's wrapper, if any), for the skip statistics. */
    static String errorCategory(String message) {
        if (message == null) {
            return "UNKNOWN";
        }
        int wrapped = message.indexOf("pending query result");
        int inner = wrapped < 0 ? -1 : message.indexOf("Error:", wrapped);
        if (inner >= 0) {
            message = message.substring(inner + "Error:".length()).trim();
        }
        int colon = message.indexOf(':');
        return (colon > 0 && colon <= 40 ? message.substring(0, colon) : "OTHER").trim().toUpperCase(java.util.Locale.ROOT).replaceAll("[^A-Z0-9]+", "_");
    }

    @Override
    protected boolean contextInOn(String context) {
        return !context.startsWith("EXISTS");
    }

    @Override
    protected boolean naturallyJoinable() {
        return !shared(this.left).isEmpty() && !shared(this.right).isEmpty();
    }

    @Override
    protected List<Column> naturalColumns(Table table) {
        return shared(table);
    }

    /** FROM a NATURAL JOIN b; an input is projected to its NATURAL JOIN columns unless it is a base table that has only those. */
    @Override
    protected String natural(Table a, Table b) {
        return " FROM " + Stream.of(a, b).map(t -> (t.from.startsWith("(") || shared(t).size() < stored(t).size()
                ? "(SELECT " + shared(t).stream().map(this::col).collect(Collectors.joining(", ")) + " FROM " + t.from + " " + t.alias + ")" : t.from) + " " + t.alias).collect(Collectors.joining(" NATURAL JOIN "));
    }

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
     * Rule 19, set-operation partition (U8-U10).
     * U8: (A EXCEPT B) INTERSECT B is empty
     * U9: A = (A EXCEPT ALL B) UNION ALL (A INTERSECT ALL B)
     * U10: (A UNION B) UNION ALL (A INTERSECT B) = (SELECT DISTINCT * FROM A) UNION ALL (SELECT DISTINCT * FROM B)
     */
    private void setOperationPartition() throws SQLException {
        String[] ab = new String[2];
        List<Column> out = setInputs(ab);
        String a = ab[0];
        String b = ab[1];
        switch (pick(3)) {
        case 0:
            relate("U8", Form.DISJOINT, out, list(setOp(a, "EXCEPT", b)), list(b));
            break;
        case 1:
            relate("U9", Form.UNION, out, list(a), list(setOp(a, "EXCEPT ALL", b), setOp(a, "INTERSECT ALL", b)));
            break;
        default:
            relate("U10", Form.UNION, out, list(setOp(a, "UNION", b), setOp(a, "INTERSECT", b)), list("SELECT DISTINCT * FROM (" + a + ") a", "SELECT DISTINCT * FROM (" + b + ") b"));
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
     * Rule 20, grouping and aggregate forms (A1-A4) over T(k, v), a key and a value of X.
     * A1: SELECT k, v FROM T GROUP BY k, v = SELECT DISTINCT k, v FROM T;
     *     SELECT k, MIN(v) FROM T GROUP BY k = SELECT DISTINCT ON (k) k, v FROM T ORDER BY k, v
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
            equal("A1", Arrays.asList(bucket ? null : k, v), group.replace(HOLE, "MIN(t.v)"), "SELECT DISTINCT ON (t.k) t.k AS f0, t.v AS f1" + t + " ORDER BY t.k, t.v");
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
     *     = SELECT L.k, L.v, a.n FROM L LEFT JOIN LATERAL (SELECT COUNT(*) n FROM R WHERE R.k ~ L.k) a ON TRUE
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
            equal("A5", Arrays.asList(key, v, null), "SELECT l.k AS f0, l.v AS f1, (SELECT COUNT(*) FROM " + r + " r WHERE r.k" + eq + "l.k) AS f2" + l, "SELECT l.k AS f0, l.v AS f1, COALESCE(a.n, 0) AS f2" + l + counts,
                    "SELECT l.k AS f0, l.v AS f1, a.n AS f2" + l + " LEFT JOIN LATERAL (SELECT COUNT(*) AS n FROM " + r + " r WHERE r.k" + eq + "l.k) a ON TRUE");
        } else {
            equal("A6", Arrays.asList(key, null), "SELECT l.k AS f0, COUNT(*) AS f1" + l + " LEFT JOIN " + r + " r ON l.k" + eq + "r.k GROUP BY l.k",
                    "SELECT l.k AS f0, SUM(COALESCE(a.n, 1)) AS f1" + l + counts + " GROUP BY l.k");
        }
    }

    /** Input T(k, v) of the aggregate rules: key (as it is, bucketed, or as text) and value of a table, optionally all-NULL, filtered and duplicated. */
    private String keyValue(Table table, Column k, Column v, boolean bucket, boolean text) {
        String key = bucket ? "CASE WHEN " + col(k) + " IS NULL THEN NULL ELSE " + col(k) + " % 3 END" : text ? "CAST(" + col(k) + " AS VARCHAR)" : col(k);
        int filter = pick(4);
        String base = "SELECT " + key + " AS k, " + (pick(5) == 0 ? nullOf(v) : col(v)) + " AS v" + from(table) + (filter == 0 ? " WHERE " + col(k) + " IS NOT NULL" : filter == 1 ? " WHERE " + predicate(table.columns) : "");
        return pick(4) == 0 ? base + " UNION ALL " + base : base;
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

    /**
     * Rule 24, prefix relations (O4, O5); τ orders by all columns.
     * O4: SELECT DISTINCT * FROM A ORDER BY τ LIMIT m and SELECT DISTINCT * FROM A ORDER BY τ OFFSET m share no row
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
            relate("O4", Form.DISJOINT, scope, list(ordered(distinct, width, " LIMIT " + m)), list(ordered(distinct, width, " OFFSET " + m)));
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

    /** COUNT(*), MIN, MAX and (integers only) SUM of a value as f1..; outer combines the same aggregates of a finer grouping g. */
    private String aggregates(String value, Column v, boolean outer) {
        String sum = isInteger(v) ? (outer ? ", SUM(g.f4) AS f4" : ", SUM(" + value + ") AS f4") : "";
        return outer ? "SUM(g.f1) AS f1, MIN(g.f2) AS f2, MAX(g.f3) AS f3" + sum : "COUNT(*) AS f1, MIN(" + value + ") AS f2, MAX(" + value + ") AS f3" + sum;
    }

    private List<Column> aggregateOutput(Column k, Column v) {
        return isInteger(v) ? Arrays.asList(k, null, v, v, null) : Arrays.asList(k, null, v, v);
    }

    private static String distinct(String query) {
        return "SELECT DISTINCT * FROM (" + query + ") s";
    }

    /** The columns X or Y gives to a NATURAL JOIN: no rowid, and no column whose namesake in the other input has an incomparable type. */
    private List<Column> shared(Table table) {
        Table other = table == this.left ? this.right : this.left;
        return table.columns.stream().filter(c -> !c.name.equals("rowid") && other.columns.stream().allMatch(o -> !o.name.equals(c.name) || compatible(c, o))).collect(Collectors.toList());
    }

    private List<Column> storedBoth() {
        return concat(shared(this.left), shared(this.right));
    }

    /** The columns that a copy of the table holds: all but the rowid pseudo-column. */
    private static List<Column> stored(Table table) {
        List<Column> columns = table.columns.stream().filter(column -> !column.name.equals("rowid")).collect(Collectors.toList());
        if (columns.isEmpty()) {
            throw new IgnoreMeException("NO_COLUMNS");
        }
        return columns;
    }

    private static final class RecordingErrors extends ExpectedErrors {
        private static final long serialVersionUID = 1L;
        String lastExpected;

        @Override
        public boolean errorIsExpected(String error) {
            boolean expected = super.errorIsExpected(error);
            if (expected) {
                this.lastExpected = error;
            }
            return expected;
        }
    }
}
