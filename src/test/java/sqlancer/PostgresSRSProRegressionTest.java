package sqlancer;

import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.SQLTimeoutException;
import java.sql.Statement;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import sqlancer.common.oracle.SRSProSupport;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.postgres.PostgresGlobalState;
import sqlancer.postgres.PostgresOptions;
import sqlancer.postgres.PostgresProvider;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.gen.PostgresAlterTableGenerator;
import sqlancer.postgres.oracle.PostgresSRSProOracle;

/** Standalone regressions, including real JDBC tests when SRS_TEST_JDBC_URL is supplied. */
public final class PostgresSRSProRegressionTest {
    private static int passed;

    private interface CheckedAction {
        void run() throws Exception;
    }

    private static void check(String name, CheckedAction action) throws Exception {
        action.run();
        passed++;
        System.out.println("PASS " + name);
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static Throwable expect(Class<? extends Throwable> type, CheckedAction action) throws Exception {
        try {
            action.run();
        } catch (Throwable error) {
            if (type.isInstance(error)) {
                return error;
            }
            throw new AssertionError("Expected " + type.getName() + ", got " + error, error);
        }
        throw new AssertionError("Expected " + type.getName());
    }

    private static Object invoke(Object target, String name, Class<?>[] types, Object... args) throws Exception {
        Method method = target.getClass().getDeclaredMethod(name, types);
        method.setAccessible(true);
        try {
            return method.invoke(target, args);
        } catch (InvocationTargetException wrapped) {
            Throwable error = wrapped.getCause();
            if (error instanceof Exception) {
                throw (Exception)error;
            }
            throw (Error)error;
        }
    }

    private static void setOption(Object options, String field, Object value) throws Exception {
        java.lang.reflect.Field member = options.getClass().getDeclaredField(field);
        member.setAccessible(true);
        member.set(options, value);
    }

    private static final class TestState extends PostgresGlobalState {
        TestState(SQLConnection connection, PostgresSchema schema) throws Exception {
            databaseConnection = connection;
            setSchema(schema);
            MainOptions options = new MainOptions();
            setOption(options, "logEachSelect", false);
            setOption(options, "logExecutionTime", false);
            setMainOptions(options);
            setDbmsSpecificOptions(new PostgresOptions());
            setRandomly(new Randomly(17));
            setState(new StateToReproduce("regression", new PostgresProvider()));
            getState().createLocalState();
            setManager(new Main.QueryManager<>(this));
        }

        void schema(PostgresSchema schema) {
            setSchema(schema);
        }

        @Override public List<String> getOperators() {
            return List.of("=");
        }

        @Override public List<String> getOpClasses() {
            return List.of("int4_ops");
        }

        @Override public String getRandomCollate() {
            return "C";
        }
    }

    private static PostgresSchema.PostgresTable table() {
        PostgresSchema.PostgresColumn column = new PostgresSchema.PostgresColumn("c0", PostgresSchema.PostgresDataType.INT);
        PostgresSchema.PostgresTable table = new PostgresSchema.PostgresTable("t0", List.of(column),
                List.of(PostgresSchema.PostgresIndex.create("i0")),
                PostgresSchema.PostgresTable.TableType.STANDARD, List.of(), false, true);
        column.setTable(table);
        return table;
    }

    private static void unitTests() throws Exception {
        check("numeric special values do not call getObject; finite precision is exact", () -> {
            ResultSetMetaData metadata = (ResultSetMetaData)Proxy.newProxyInstance(
                    PostgresSRSProRegressionTest.class.getClassLoader(), new Class<?>[]{ResultSetMetaData.class},
                    (proxy, method, args) -> {
                        if (method.getName().equals("getColumnTypeName")) return "numeric";
                        throw new UnsupportedOperationException(method.getName());
                    });
            for (String value : new String[]{"Infinity", "-Infinity", "NaN", "12345678901234567890.00000100"}) {
                ResultSet result = (ResultSet)Proxy.newProxyInstance(
                        PostgresSRSProRegressionTest.class.getClassLoader(), new Class<?>[]{ResultSet.class},
                        (proxy, method, args) -> {
                            if (method.getName().equals("getMetaData")) return metadata;
                            if (method.getName().equals("getString")) return value;
                            throw new AssertionError("Unexpected JDBC conversion: " + method.getName());
                        });
                String expected = value.endsWith("100") ? "12345678901234567890.000001" : value;
                require(ComparatorHelper.canonicalizeResultColumn(result, 1).equals("N:" + expected), value);
            }
        });
        check("shared comparator preserves floating signed zero and textual minus zero", () -> {
            require("N:-0".equals(ComparatorHelper.canonicalizeSqlValue(-0.0, "-0")), "lost raw negative zero");
            require("N:0".equals(ComparatorHelper.canonicalizeSqlValue(0.0, "0")), "positive zero");
            require("S:-0".equals(ComparatorHelper.canonicalizeSqlValue("-0", "-0")), "changed text");
        });
        check("strict comparator still detects values, multiplicity, NULL rows and sign-derived differences", () -> {
            List<List<String>> row = List.of(List.of("N:0"));
            expect(AssertionError.class, () -> ComparatorHelper.assumeTwoResultSetsAreExactlyEqual(
                    row, List.of(List.of("N:0.000000000001")), "left", "right", null));
            expect(AssertionError.class, () -> ComparatorHelper.assumeTwoResultSetsAreExactlyEqual(
                    row, List.of(row.get(0), row.get(0)), "left", "right", null));
            expect(AssertionError.class, () -> ComparatorHelper.assumeTwoResultSetsAreExactlyEqual(
                    List.of(Collections.singletonList(null)), List.of(), "left", "right", null));
            expect(AssertionError.class, () -> ComparatorHelper.assumeTwoResultSetsAreExactlyEqual(
                    List.of(List.of("N:0", "N:Infinity")), List.of(List.of("N:1", "N:-Infinity")),
                    "signbit left", "signbit right", null));
        });
        check("zero or one table skips before sampling", () -> {
            for (List<PostgresSchema.PostgresTable> tables : List.of(List.<PostgresSchema.PostgresTable>of(), List.of(table()))) {
                PostgresSRSProOracle oracle = new PostgresSRSProOracle(new TestState(null, new PostgresSchema(tables, "regression")));
                expect(IgnoreMeException.class, oracle::check);
            }
        });
        check("probe catches both timeout forms, but propagates corruption and unknown errors", () -> {
            for (SQLException error : new SQLException[]{new SQLTimeoutException("timeout"),
                    new SQLException("canceling statement due to user request", "57014"),
                    new SQLException("missing chunk number 0", "XX001"), new SQLException()}) {
                boolean[] closed = {false};
                Statement statement = (Statement)Proxy.newProxyInstance(
                        PostgresSRSProRegressionTest.class.getClassLoader(), new Class<?>[]{Statement.class},
                        (proxy, method, args) -> {
                            if (method.getName().equals("setQueryTimeout")) return null;
                            if (method.getName().equals("executeQuery")) throw error;
                            if (method.getName().equals("close")) { closed[0] = true; return null; }
                            throw new UnsupportedOperationException(method.getName());
                        });
                Connection connection = (Connection)Proxy.newProxyInstance(
                        PostgresSRSProRegressionTest.class.getClassLoader(), new Class<?>[]{Connection.class},
                        (proxy, method, args) -> statement);
                PostgresSRSProOracle oracle = new PostgresSRSProOracle(new TestState(new SQLConnection(connection), null));
                CheckedAction probe = () -> probe(oracle, " FROM t0");
                if (error instanceof SQLTimeoutException || "57014".equals(error.getSQLState())) {
                    require(probe(oracle, " FROM t0").isEmpty(), "timeout returned a sample");
                } else {
                    require(expect(SQLException.class, probe) == error, "exception changed");
                }
                require(closed[0], "probe leaked its statement");
            }
        });
        check("ALTER expected error is restricted to ONLY PRIMARY KEY generation", () -> {
            TestState state = new TestState(null, new PostgresSchema(List.of(table()), "regression"));
            int primary = 0;
            int other = 0;
            for (int i = 0; i < 500; i++) {
                PostgresAlterTableGenerator generator = new PostgresAlterTableGenerator(table(), state, false) {
                    @Override public List<Action> getActions(ExpectedErrors errors) {
                        return List.of(Action.ADD_TABLE_CONSTRAINT_USING_INDEX);
                    }
                };
                try {
                    SQLQueryAdapter query = generator.generate();
                    boolean applicable = query.getQueryString().contains(" ONLY ") && query.getQueryString().contains("PRIMARY KEY");
                    require(query.getExpectedErrors().errorIsExpected("ERROR: column \"c0\" of table \"t1\" is not marked NOT NULL")
                            == applicable, query.getQueryString());
                    require(!query.getExpectedErrors().errorIsExpected("ERROR: missing chunk number 0"), "hidden TOAST error");
                    if (applicable) primary++; else other++;
                } catch (IgnoreMeException inapplicable) {
                    // Random CHECK/foreign-key constraints can be inapplicable to the fixture.
                }
            }
            require(primary > 0 && other > 0, "constraint branches were not exercised");
        });
        check("log write failure retains its IOException", () -> {
            MainOptions options = new MainOptions();
            Main.StateLogger logger = new Main.StateLogger("regression", new PostgresProvider(), options);
            IOException cause = new IOException("regression write failure");
            try (FileWriter writer = new FileWriter(Files.createTempFile("srs-write-", ".log").toFile()) {
                @Override public void write(String text) throws IOException { throw cause; }
            }) {
                logger.currentFileWriter = writer;
                require(expect(AssertionError.class, () -> logger.writeCurrent("SELECT 1")).getCause() == cause,
                        "lost the IOException");
            }
        });
    }

    /** Truth values of one candidate per sampled row; empty after a timeout. */
    private static List<?> probe(PostgresSRSProOracle oracle, String from) throws Exception {
        return (List<?>)invoke(oracle, "probe", new Class<?>[]{List.class, String.class, String.class}, List.of("TRUE"), from, null);
    }

    @SuppressWarnings("unchecked")
    private static List<List<String>> execute(PostgresSRSProOracle oracle, String query) throws Exception {
        return (List<List<String>>)invoke(oracle, "execute", new Class<?>[]{String.class, String.class}, "REGRESSION", query);
    }

    @SuppressWarnings("unchecked")
    private static void postgresTests(String url) throws Exception {
        Class.forName("org.postgresql.Driver");
        try (Connection connection = DriverManager.getConnection(url,
                System.getenv().getOrDefault("SRS_TEST_PG_USER", "postgres"), System.getenv("SRS_TEST_PG_PASSWORD"))) {
            SQLConnection sql = new SQLConnection(connection);
            TestState state = new TestState(sql, null);
            PostgresSRSProOracle oracle = new PostgresSRSProOracle(state);
            check("real JDBC numeric infinities, NaN and exact precision", () -> {
                List<List<String>> rows = execute(oracle, "SELECT 'Infinity'::numeric, '-Infinity'::numeric, 'NaN'::numeric, 12345678901234567890.00000100::numeric");
                require(rows.equals(List.of(List.of("N:Infinity", "N:-Infinity", "N:NaN", "N:12345678901234567890.000001"))), rows.toString());
            });
            check("PostgreSQL SRSPro merges numeric zero signs, preserving text and row multiplicity", () -> {
                require(execute(oracle, "SELECT '-0'::real, '-0'::text").equals(List.of(List.of("N:-0", "S:-0"))), "changed a value");
                List<List<String>> zeros = execute(oracle, "SELECT x FROM (VALUES ('-0'::real), ('0'::real)) v(x)");
                SRSProSupport.verify(SRSProSupport.Check.BAG, List.of(zeros), List.of(execute(oracle, "SELECT '0'::real FROM generate_series(1, 2)")), "zeros", "positive zeros", state);
                expect(AssertionError.class, () -> SRSProSupport.verify(SRSProSupport.Check.BAG, List.of(zeros), List.of(execute(oracle, "SELECT '0'::real")), "zeros", "one zero", state));
                SRSProSupport.verify(SRSProSupport.Check.DISJOINT, List.of(zeros.subList(0, 1)), List.of(zeros.subList(1, 2)), "negative zero", "positive zero", state);
                require(!ComparatorHelper.resultBagsAreExactlyEqual(execute(oracle, "SELECT 0::numeric"),
                        execute(oracle, "SELECT 0.000000000001::numeric")), "added a numeric tolerance");
                List<List<String>> raw = ComparatorHelper.getResultSetAllColumnAsStringExact("SELECT '-0'::real",
                        new ExpectedErrors(), state, true);
                require(raw.equals(List.of(List.of("N:-0"))), "changed shared/raw comparator");
            });
            check("oversized results skip the check instead of exhausting client memory", () -> {
                String query = "SELECT a.x FROM generate_series(1, 3000) a(x), generate_series(1, 3000) b(x)";
                Throwable skipped = expect(IgnoreMeException.class, () -> ComparatorHelper.getResultSetAllColumnAsStringExact(
                        query, new ExpectedErrors(), state, true, 100));
                require("RESULT_TOO_LARGE".equals(skipped.getMessage()), String.valueOf(skipped.getMessage()));
                List<List<String>> exact = ComparatorHelper.getResultSetAllColumnAsStringExact(
                        "SELECT x FROM generate_series(1, 100) g(x)", new ExpectedErrors(), state, true, 100);
                require(exact.size() == 100, "row cap truncated a result within the limit");
                require(execute(oracle, "SELECT 1").equals(List.of(List.of("N:1"))), "connection unusable after cap");
            });
            check("real pgJDBC timeout falls back and connection remains usable", () -> {
                require(probe(oracle, " FROM pg_sleep(" + (state.getDbmsSpecificOptions().getSRSPredicateProbeTimeoutSeconds() + 1) + ")").isEmpty(), "did not time out");
                require(execute(oracle, "SELECT 1").equals(List.of(List.of("N:1"))), "connection unusable after cancellation");
            });
            try (Statement statement = connection.createStatement()) {
                statement.execute("CREATE TEMP TABLE srs_numeric(c0 numeric, c1 real, c2 double precision)");
                statement.execute("INSERT INTO srs_numeric VALUES ('Infinity', 'Infinity', 'Infinity'), ('-Infinity', '-Infinity', '-Infinity'), ('NaN', 'NaN', 'NaN')");
            }
            check("observation retains typed numeric special literals for later generation", () -> {
                PostgresSchema schema = PostgresSchema.fromConnection(sql, "regression");
                PostgresSchema.PostgresTable numeric = schema.getDatabaseTables().stream().filter(t -> t.getName().equals("srs_numeric")).findFirst().get();
                SRSProSupport.Table wrapped = new SRSProSupport.Table(numeric, "l", "srs_numeric", column -> String.valueOf(column.getType()));
                invoke(oracle, "prime", new Class<?>[]{SRSProSupport.Table.class}, wrapped);
                java.lang.reflect.Field field = sqlancer.SRSProCore.class.getDeclaredField("observed");
                field.setAccessible(true);
                Map<String, List<String>> observed = (Map<String, List<String>>)field.get(oracle);
                for (String[] column : new String[][]{{"c0", "NUMERIC"}, {"c1", "REAL"}, {"c2", "DOUBLE PRECISION"}}) {
                    require(observed.containsKey("srs_numeric." + column[0]), "no values for " + column[0] + " in " + observed.keySet());
                    List<String> values = observed.get("srs_numeric." + column[0]);
                    for (String special : new String[]{"Infinity", "-Infinity", "NaN"}) {
                        String literal = "CAST('" + special + "' AS " + column[1] + ")";
                        require(values.contains(literal), "lost " + literal);
                        execute(oracle, "SELECT " + literal);
                    }
                }
            });
            check("ONLY PRIMARY KEY error is a reproducible inheritance constraint rejection", () -> {
                try (Statement statement = connection.createStatement()) {
                    statement.execute("CREATE TEMP TABLE srs_parent(c0 int)");
                    statement.execute("CREATE TEMP TABLE srs_child() INHERITS (srs_parent)");
                    SQLException error = (SQLException)expect(SQLException.class,
                            () -> statement.execute("ALTER TABLE ONLY srs_parent ADD PRIMARY KEY(c0)"));
                    require(error.getMessage().contains("is not marked NOT NULL"), error.getMessage());
                }
            });
        }
    }

    public static void main(String[] args) throws Exception {
        Randomly.initialize(new MainOptions());
        unitTests();
        String url = System.getenv("SRS_TEST_JDBC_URL");
        if (url != null) {
            postgresTests(url);
        } else {
            System.out.println("PostgreSQL integration tests skipped: set SRS_TEST_JDBC_URL to enable them.");
        }
        System.out.println("Passed " + passed + " regression checks.");
    }
}
