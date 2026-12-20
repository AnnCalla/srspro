package sqlancer.duckdb.oracle;

import static org.junit.Assert.*;

import com.beust.jcommander.JCommander;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;
import org.junit.Test;
import sqlancer.IgnoreMeException;
import sqlancer.MainOptions;
import sqlancer.Randomly;
import sqlancer.SQLConnection;
import sqlancer.StateToReproduce;
import sqlancer.common.oracle.SRSProSupport;
import sqlancer.duckdb.DuckDBOptions;
import sqlancer.duckdb.DuckDBProvider;

/** DuckDB SRS regressions against an in-memory database; no external server is needed. */
public class DuckDBSRSProRegressionTest {
    private static DuckDBProvider.DuckDBGlobalState state(Connection connection, String... duckdbArguments) {
        MainOptions options = new MainOptions();
        JCommander.newBuilder().addObject(options).build().parse("--log-each-select", "false");
        DuckDBOptions duckdbOptions = new DuckDBOptions();
        JCommander.newBuilder().addObject(duckdbOptions).build().parse(duckdbArguments);
        Randomly.initialize(options);
        DuckDBProvider.DuckDBGlobalState state = new DuckDBProvider.DuckDBGlobalState();
        state.setConnection(new SQLConnection(connection));
        state.setMainOptions(options);
        state.setDbmsSpecificOptions(duckdbOptions);
        state.setRandomly(new Randomly(17));
        state.setDatabaseName("regression");
        StateToReproduce reproduction = new StateToReproduce("regression", new DuckDBProvider());
        reproduction.createLocalState();
        state.setState(reproduction);
        return state;
    }

    @Test
    public void skipReasonNamesTheErrorInsideTheDriverWrapper() {
        assertEquals("BINDER_ERROR", DuckDBSRSProOracle.errorCategory("Invalid Input Error: Attempting to execute an unsuccessful or closed pending query result\nError: Binder Error: No function matches the given name and argument types '+(BOOLEAN)'."));
        assertEquals("CONVERSION_ERROR", DuckDBSRSProOracle.errorCategory("Conversion Error: Unimplemented type for cast (DATE -> BOOLEAN)"));
        assertEquals("UNKNOWN", DuckDBSRSProOracle.errorCategory(null));
    }

    @Test
    public void zeroSignsCompareAsEqual() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:duckdb:"); Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE z(v DOUBLE)");
            statement.execute("INSERT INTO z VALUES ('-0.0'::DOUBLE), (0.0), (1.5)");
            DuckDBProvider.DuckDBGlobalState state = DuckDBSRSProRegressionTest.state(connection);
            DuckDBSRSProOracle oracle = new DuckDBSRSProOracle(state);
            List<List<String>> negative = oracle.execute("REGRESSION", "SELECT v FROM z WHERE signbit(v)");
            List<List<String>> positive = oracle.execute("REGRESSION", "SELECT v FROM z WHERE v = 0 AND NOT signbit(v)");
            assertEquals(1, negative.size());
            SRSProSupport.verify(SRSProSupport.Check.BAG, List.of(negative), List.of(positive), "negative", "positive", state);
            // A predicate tells the two zeros apart, so a disjointness check must as well.
            SRSProSupport.verify(SRSProSupport.Check.DISJOINT, List.of(negative), List.of(positive), "negative", "positive", state);
            assertThrows(AssertionError.class, () -> SRSProSupport.verify(SRSProSupport.Check.BAG, List.of(negative),
                    List.of(oracle.execute("REGRESSION", "SELECT v FROM z WHERE v > 0")), "negative", "one and a half", state));
        }
    }

    @Test
    public void signedZeroOrderCheckIsOptIn() {
        assertFalse(new DuckDBOptions().getSRSSignedZeroOrderCheck());
    }

    /**
     * Temporal and boolean columns used to make most generated predicates fail to bind. Every rule must complete
     * nearly all of its checks.
     */
    @Test
    public void everyRuleCompletesOnTemporalAndBooleanColumns() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:duckdb:"); Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE t0(c0 DATE, c1 TIMESTAMP, c2 BOOLEAN, PRIMARY KEY(c0))");
            statement.execute("CREATE TABLE t1(c0 TIMESTAMP, c1 BOOLEAN, c2 VARCHAR, c3 DOUBLE)");
            statement.execute("INSERT INTO t0 SELECT DATE '1970-01-01' + i::INTEGER, TIMESTAMP '1970-01-01 00:00:00' + INTERVAL (i % 7) DAY, CASE i % 3 WHEN 0 THEN TRUE WHEN 1 THEN FALSE END FROM range(40) r(i)");
            statement.execute("INSERT INTO t1 SELECT CASE WHEN i % 5 > 0 THEN TIMESTAMP '1970-01-01 00:00:00' + INTERVAL (i % 9) DAY END, i % 2 = 0, CASE i % 4 WHEN 0 THEN 'a' WHEN 1 THEN 'A' WHEN 2 THEN '' END, i / 4.0 FROM range(30) r(i)");
            for (int rule = 1; rule <= 25; ++rule) {
                DuckDBSRSProOracle oracle = new DuckDBSRSProOracle(DuckDBSRSProRegressionTest.state(connection, "--srs-rule", Integer.toString(rule)));
                int skipped = 0;
                for (int i = 0; i < 40; ++i) {
                    try {
                        oracle.check();
                    }
                    catch (IgnoreMeException ignored) {
                        ++skipped;
                    }
                    catch (AssertionError mismatch) {
                        // A mismatch is a completed check; DuckDB 1.5.x still has known EXISTS decorrelation bugs.
                    }
                }
                assertTrue("rule " + rule + " skipped " + skipped + " of 40 checks", skipped <= 8);
            }
        }
    }
}
