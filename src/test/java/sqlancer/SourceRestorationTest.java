package sqlancer;

import static org.junit.Assert.*;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.ServiceLoader;
import java.util.Set;
import java.util.TreeSet;
import org.junit.Test;
import sqlancer.common.oracle.TestOracle;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.common.visitor.BinaryOperation;
import sqlancer.common.visitor.ToStringVisitor;
import sqlancer.common.visitor.UnaryOperation;
import sqlancer.postgres.PostgresGlobalState;
import sqlancer.postgres.PostgresProvider;
import sqlancer.postgres.PostgresVisitor;
import sqlancer.postgres.ast.PostgresBinaryLogicalOperation;
import sqlancer.postgres.ast.PostgresConstant;
import sqlancer.mysql.oracle.MySQLSRSProOracle;

/** Behavioral checks for reconstruction defects that can alter generation or error reporting. */
public class SourceRestorationTest {
    private static class FixtureState extends PostgresGlobalState {
        FixtureState(SQLConnection connection) { databaseConnection = connection; }
    }
    @Test
    public void postgresRepairsRemainEffective() throws Exception {
        PostgresSRSProRegressionTest.main(new String[0]);
    }

    @Test
    public void serviceLoaderFindsEveryProvider() {
        Set<String> names = new TreeSet<>();
        for (DatabaseProvider<?, ?, ?> provider : ServiceLoader.load(DatabaseProvider.class)) {
            names.add(provider.getDBMSName());
        }
        assertEquals(Set.of("cockroachdb", "duckdb", "mariadb", "mysql", "postgres", "sqlite3", "tidb"), names);
    }

    private static final class Binary implements BinaryOperation<Object> {
        private final Object left;
        private final Object right;
        Binary(Object left, Object right) { this.left = left; this.right = right; }
        public Object getLeft() { return left; }
        public Object getRight() { return right; }
        public String getOperatorRepresentation() { return "+"; }
    }

    private static final class Unary implements UnaryOperation<Object> {
        public Object getExpression() { return "x"; }
        public String getOperatorRepresentation() { return "NOT"; }
        public OperatorKind getOperatorKind() { return OperatorKind.PREFIX; }
    }

    @Test
    public void genericVisitorDispatchesOperationsWithoutRecursion() {
        ToStringVisitor<Object> visitor = new ToStringVisitor<Object>() {
            public void visitSpecific(Object expression) { sb.append(expression); }
        };
        visitor.visit((Object)new Binary(new Unary(), "y"));
        assertEquals("(((NOT (x)))+(y))", visitor.get());
        assertEquals("((TRUE)AND(FALSE))", PostgresVisitor.asString(new PostgresBinaryLogicalOperation(
                PostgresConstant.createTrue(), PostgresConstant.createFalse(),
                PostgresBinaryLogicalOperation.BinaryLogicalOperator.AND)));
    }

    @Test
    public void booleanOrderingMatchesFalseBeforeTrue() throws Exception {
        for (boolean left : new boolean[]{false, true}) {
            for (boolean right : new boolean[]{false, true}) {
                PostgresConstant constant = PostgresConstant.createBooleanConstant(left);
                Method less = constant.getClass().getDeclaredMethod("isLessThan", PostgresConstant.class);
                less.setAccessible(true);
                PostgresConstant result = (PostgresConstant)less.invoke(constant,
                        PostgresConstant.createBooleanConstant(right));
                assertEquals(!left && right, result.asBoolean());
            }
        }
    }

    @Test
    public void betweenBoundsPreserveAscendingAndReverseLanes() throws Exception {
        Method order = MySQLSRSProOracle.class.getDeclaredMethod("orderNumericBetweenBounds",
                String.class, String.class, boolean.class);
        order.setAccessible(true);
        assertArrayEquals(new String[]{"-2", "1.0000000000001"},
                (String[])order.invoke(null, "1.0000000000001", "-2", false));
        assertArrayEquals(new String[]{"1.0000000000001", "-2"},
                (String[])order.invoke(null, "-2", "1.0000000000001", true));
        assertArrayEquals(new String[]{"1.0", "1.00"},
                (String[])order.invoke(null, "1.0", "1.00", true));
    }

    @Test
    public void preparedParametersKeepTheirIntegerIndicesAndClose() throws Exception {
        List<String> bindings = new ArrayList<>();
        boolean[] closed = {false};
        PreparedStatement statement = (PreparedStatement)Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{PreparedStatement.class}, (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "setString": bindings.add(args[0] + ":" + args[1]); return null;
                        case "execute": return false;
                        case "close": closed[0] = true; return null;
                        default: throw new UnsupportedOperationException(method.getName());
                    }
                });
        Connection connection = (Connection)Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{Connection.class}, (proxy, method, args) -> {
                    assertEquals("prepareStatement", method.getName());
                    assertEquals("SELECT ?, ?", args[0]);
                    return statement;
                });
        PostgresGlobalState state = new FixtureState(new SQLConnection(connection));
        assertTrue(new SQLQueryAdapter("SELECT 1").execute(state, "SELECT ?, ?", "alpha", "beta"));
        assertEquals(List.of("1:alpha", "2:beta"), bindings);
        assertTrue(closed[0]);
    }

    @Test
    public void oracleFailureRetainsReproductionAndClosesOnce() throws Exception {
        int[] closes = {0};
        Connection connection = (Connection)Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{Connection.class}, (proxy, method, args) -> {
                    assertEquals("close", method.getName());
                    closes[0]++;
                    return null;
                });
        AssertionError primary = new AssertionError("genuine mismatch");
        PostgresProvider provider = new PostgresProvider() {
            @Override public void generateDatabase(PostgresGlobalState state) { }
            @Override protected void checkViewsAreValid(PostgresGlobalState state) { }
            @Override protected TestOracle<PostgresGlobalState> getTestOracle(PostgresGlobalState state) {
                return () -> {
                    state.getState().getLocalState().log("SELECT 'failure'");
                    throw primary;
                };
            }
        };
        PostgresGlobalState state = new FixtureState(new SQLConnection(connection));
        state.setMainOptions(new MainOptions());
        state.setState(new StateToReproduce("restoration", provider));
        state.setManager(new Main.QueryManager<>(state));
        assertSame(primary, assertThrows(AssertionError.class, () -> provider.generateAndTestDatabase(state)));
        assertEquals(1, closes[0]);
        assertEquals(1, state.getState().getStatements().size());
        assertTrue(state.getState().getStatements().get(0).getQueryString().contains("failure"));
    }

    @Test
    public void resourceCleanupSuppressesSecondaryFailure() throws Exception {
        Connection connection = (Connection)Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{Connection.class}, (proxy, method, args) -> null);
        AssertionError primary = new AssertionError("oracle failure");
        RuntimeException secondary = new RuntimeException("local cleanup failure");
        PostgresProvider provider = new PostgresProvider() {
            @Override public void generateDatabase(PostgresGlobalState state) { }
            @Override protected void checkViewsAreValid(PostgresGlobalState state) { }
            @Override protected TestOracle<PostgresGlobalState> getTestOracle(PostgresGlobalState state) {
                return () -> { throw primary; };
            }
        };
        PostgresGlobalState state = new FixtureState(new SQLConnection(connection));
        state.setMainOptions(new MainOptions());
        state.setState(new StateToReproduce("restoration", provider) {
            @Override public OracleRunReproductionState createLocalState() {
                return new OracleRunReproductionState() {
                    @Override public void close() { throw secondary; }
                };
            }
        });
        state.setManager(new Main.QueryManager<>(state));
        assertSame(primary, assertThrows(AssertionError.class, () -> provider.generateAndTestDatabase(state)));
        assertArrayEquals(new Throwable[]{secondary}, primary.getSuppressed());
    }
}
