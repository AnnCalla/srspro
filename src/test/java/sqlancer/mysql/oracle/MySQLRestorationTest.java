package sqlancer.mysql.oracle;

import static org.junit.Assert.*;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLTimeoutException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.List;
import java.util.TreeSet;
import org.junit.Assume;
import org.junit.Test;
import sqlancer.MainOptions;
import sqlancer.Randomly;
import sqlancer.SQLConnection;
import sqlancer.StateToReproduce;
import sqlancer.common.oracle.SRSProSupport;
import sqlancer.mysql.MySQLGlobalState;
import sqlancer.mysql.MySQLOptions;
import sqlancer.mysql.MySQLProvider;
import sqlancer.mysql.MySQLSchema;

public class MySQLRestorationTest {
    private static MySQLGlobalState state(Connection connection) {
        MySQLGlobalState state = new MySQLGlobalState();
        state.setConnection(connection == null ? null : new SQLConnection(connection));
        state.setMainOptions(new MainOptions());
        state.setDbmsSpecificOptions(new MySQLOptions());
        state.setRandomly(new Randomly(19));
        state.setState(new StateToReproduce("restoration", new MySQLProvider()));
        state.getState().createLocalState();
        return state;
    }

    private static Object invoke(MySQLSRSProOracle oracle, String name, Class<?>[] types, Object... args)
            throws Exception {
        Method method = MySQLSRSProOracle.class.getDeclaredMethod(name, types);
        method.setAccessible(true);
        try {
            return method.invoke(oracle, args);
        } catch (InvocationTargetException wrapped) {
            Throwable error = wrapped.getCause();
            if (error instanceof Exception) throw (Exception)error;
            throw (Error)error;
        }
    }

    /** Truth values of two candidates per sampled row; empty after a timeout. */
    @SuppressWarnings("unchecked")
    private static List<byte[]> probe(MySQLSRSProOracle oracle, String table) throws Exception {
        return (List<byte[]>)invoke(oracle, "probe", new Class<?>[]{List.class, String.class, String.class},
                List.of("c0 = 1", "c0 IS NULL"), " FROM " + table, null);
    }

    @Test
    public void probeTimeoutFallsBackButUnexpectedErrorPropagates() throws Exception {
        for (SQLException error : new SQLException[]{new SQLTimeoutException("timed out"),
                new SQLException("missing chunk number 0", "XX001")}) {
            boolean[] closed = {false};
            Statement statement = (Statement)Proxy.newProxyInstance(getClass().getClassLoader(),
                    new Class<?>[]{Statement.class}, (proxy, method, args) -> {
                        switch (method.getName()) {
                            case "setQueryTimeout": return null;
                            case "executeQuery": throw error;
                            case "close": closed[0] = true; return null;
                            default: throw new UnsupportedOperationException(method.getName());
                        }
                    });
            Connection connection = (Connection)Proxy.newProxyInstance(getClass().getClassLoader(),
                    new Class<?>[]{Connection.class}, (proxy, method, args) -> statement);
            MySQLSRSProOracle oracle = new MySQLSRSProOracle(state(connection));
            if (error instanceof SQLTimeoutException) {
                assertTrue(probe(oracle, "srs_restore").isEmpty());
            } else {
                assertSame(error, assertThrows(SQLException.class, () -> probe(oracle, "srs_restore")));
            }
            assertTrue(closed[0]);
        }
    }

    @Test
    public void primingPropagatesUnknownErrorsWhenStatisticsAreDisabled() throws Exception {
        SQLException failure = new SQLException("unknown priming error", "XX001");
        Statement statement = (Statement)Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{Statement.class}, (proxy, method, args) -> {
                    if (method.getName().equals("executeQuery")) throw failure;
                    return null;
                });
        Connection connection = (Connection)Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{Connection.class}, (proxy, method, args) -> statement);
        MySQLSchema.MySQLColumn column = new MySQLSchema.MySQLColumn("c0", MySQLSchema.MySQLDataType.INT, false, 0);
        MySQLSchema.MySQLTable table = new MySQLSchema.MySQLTable("srs_restore", List.of(column), List.of(),
                MySQLSchema.MySQLTable.MySQLEngine.INNO_DB);
        column.setTable(table);
        MySQLSRSProOracle oracle = new MySQLSRSProOracle(state(connection));
        SRSProSupport.Table input = new SRSProSupport.Table(table, "l", "`srs_restore`", c -> "INT");
        assertSame(failure, assertThrows(SQLException.class, () -> invoke(oracle, "prime",
                new Class<?>[]{SRSProSupport.Table.class}, input)));
    }

    @Test
    public void realMySQLProbeAndFrozenCollationComparison() throws Exception {
        String url = System.getenv("SRS_TEST_MYSQL_JDBC_URL");
        Assume.assumeTrue("Set SRS_TEST_MYSQL_JDBC_URL for integration checks", url != null);
        try (Connection connection = DriverManager.getConnection(url,
                System.getenv().getOrDefault("SRS_TEST_MYSQL_USER", "root"), System.getenv("SRS_TEST_MYSQL_PASSWORD"))) {
            MySQLGlobalState state = state(connection);
            MySQLSRSProOracle oracle = new MySQLSRSProOracle(state);
            try (Statement statement = connection.createStatement()) {
                statement.execute("CREATE TEMPORARY TABLE srs_restore(c0 INT)");
                statement.execute("INSERT INTO srs_restore VALUES (0), (1), (NULL)");
            }
            TreeSet<String> rows = new TreeSet<>();
            for (byte[] row : probe(oracle, "srs_restore")) rows.add(Arrays.toString(row));
            assertEquals(new TreeSet<>(List.of("[0, 0]", "[1, 0]", "[2, 1]")), rows);
            MySQLSRSProResultComparator.ResultMetadata metadata;
            try (Statement statement = connection.createStatement();
                    ResultSet result = statement.executeQuery("SELECT _utf8mb4'A' COLLATE utf8mb4_0900_ai_ci")) {
                metadata = MySQLSRSProResultComparator.captureMetadata(result.getMetaData());
            }
            assertNotNull(metadata);
            List<List<String>> upper = List.of(List.of("A"));
            List<List<String>> lower = List.of(List.of("a"));
            assertTrue(MySQLSRSProResultComparator.frozenResultsEqualUnderMySQLCollation(upper, lower,
                    metadata, metadata, MySQLSRSProResultComparator.Kind.BAG, state));
            assertFalse(MySQLSRSProResultComparator.frozenResultsEqualUnderMySQLCollation(upper,
                    List.of(List.of("a"), List.of("a")), metadata, metadata, MySQLSRSProResultComparator.Kind.BAG, state));
            assertTrue(MySQLSRSProResultComparator.frozenResultsEqualUnderMySQLCollation(upper,
                    List.of(List.of("a"), List.of("a")), metadata, metadata, MySQLSRSProResultComparator.Kind.SET, state));
            assertFalse(MySQLSRSProResultComparator.frozenResultsEqualUnderMySQLCollation(upper, List.of(List.of("b")),
                    metadata, metadata, MySQLSRSProResultComparator.Kind.BAG, state));
            // Every frozen table must have been removed, even after a comparison that returned false.
            try (Statement statement = connection.createStatement()) {
                statement.execute("CREATE TEMPORARY TABLE srs_frozen_left_1(c0 INT)");
                statement.execute("CREATE TEMPORARY TABLE srs_frozen_right_1(c0 INT)");
            }
        }
    }
}
