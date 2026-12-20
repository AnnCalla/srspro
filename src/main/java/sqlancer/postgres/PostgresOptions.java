/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres;

import com.beust.jcommander.Parameter;
import com.beust.jcommander.Parameters;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import sqlancer.DBMSSpecificOptions;
import sqlancer.OracleFactory;
import sqlancer.common.gen.SRSProDataValues;
import sqlancer.common.oracle.CompositeTestOracle;
import sqlancer.common.oracle.TestOracle;
import sqlancer.postgres.PostgresGlobalState;
import sqlancer.postgres.oracle.PostgresCERTOracle;
import sqlancer.postgres.oracle.PostgresFuzzer;
import sqlancer.postgres.oracle.PostgresNoRECOracle;
import sqlancer.postgres.oracle.PostgresPivotedQuerySynthesisOracle;
import sqlancer.postgres.oracle.PostgresSRSProOracle;
import sqlancer.postgres.oracle.tlp.PostgresTLPAggregateOracle;
import sqlancer.postgres.oracle.tlp.PostgresTLPHavingOracle;
import sqlancer.postgres.oracle.tlp.PostgresTLPWhereOracle;

@Parameters(separators="=", commandDescription="PostgreSQL (default port: 5432, default host: localhost)")
public class PostgresOptions
implements DBMSSpecificOptions<PostgresOptions.PostgresOracleFactory> {
    public static final String DEFAULT_HOST = "localhost";
    public static final int DEFAULT_PORT = 5432;
    @Parameter(names={"--bulk-insert"}, description="Specifies whether INSERT statements should be issued in bulk", arity=1)
    public boolean allowBulkInsert;
    @Parameter(names={"--oracle"}, description="Specifies which test oracle should be used for PostgreSQL")
    public List<PostgresOracleFactory> oracle = Arrays.asList(PostgresOracleFactory.QUERY_PARTITIONING);
    @Parameter(names={"--test-collations"}, description="Specifies whether to test different collations", arity=1)
    public boolean testCollations = true;
    @Parameter(names={"--connection-url"}, description="Specifies the URL for connecting to the PostgreSQL server", arity=1)
    public String connectionURL = String.format("postgresql://%s:%d/test", "localhost", 5432);
    @Parameter(names={"--extensions"}, description="Specifies a comma-separated list of extension names to be created in each test database", arity=1)
    public String extensions = "";
    @Parameter(names={"--srs-rule"}, description="Force a PostgreSQL SRSPro rule ID (1-25, or 28, which is outside the 89 synthesis rules); -1 selects randomly")
    private int srsRule = -1;
    @Parameter(names={"--srs-data-pool-probability"}, description="Percentage (0..100) of SRSPro inserted values drawn from a shared small domain; 0 keeps the original generator")
    private int srsDataPoolProbability = 30;
    @Parameter(names={"--srs-recursive-predicate-probability"})
    private int srsRecursivePredicateProbability = 20;
    @Parameter(names={"--srs-predicate-raw-probability"})
    private int srsPredicateRawProbability = 20;
    @Parameter(names={"--srs-observed-literal-probability"})
    private int srsObservedLiteralProbability = 60;
    @Parameter(names={"--srs-predicate-probe-timeout-seconds"})
    private int srsPredicateProbeTimeoutSeconds = 1;
    @Parameter(names={"--srs-max-result-rows"}, description="Skip an SRSPro check when one of its queries returns more rows than this; bounds client memory")
    private int srsMaxResultRows = 100000;
    @Parameter(names={"--srs-max-input-rows"}, description="Largest table or view (in rows) that SRSPro selects as a join input")
    private int srsMaxInputRows = 2000;
    @Parameter(names={"--socket-timeout-seconds"}, description="JDBC socket read timeout; a silent server then fails the statement instead of blocking the thread forever (0 disables)")
    private int socketTimeoutSeconds = 300;
    @Parameter(names={"--srs-statistics"}, description="Print cumulative SRSPro coverage statistics", arity=1)
    private boolean srsStatistics;

    public int getSRSDataPoolProbability() {
        return SRSProDataValues.validateProbability(this.srsDataPoolProbability);
    }

    public int getSRSRecursivePredicateProbability() {
        return PostgresOptions.probability(this.srsRecursivePredicateProbability, "--srs-recursive-predicate-probability");
    }

    public int getSRSPredicateRawProbability() {
        return PostgresOptions.probability(this.srsPredicateRawProbability, "--srs-predicate-raw-probability");
    }

    public int getSRSObservedLiteralProbability() {
        return PostgresOptions.probability(this.srsObservedLiteralProbability, "--srs-observed-literal-probability");
    }

    public int getSRSPredicateProbeTimeoutSeconds() {
        if (this.srsPredicateProbeTimeoutSeconds <= 0) {
            throw new IllegalArgumentException("--srs-predicate-probe-timeout-seconds must be positive");
        }
        return this.srsPredicateProbeTimeoutSeconds;
    }

    public int getSRSMaxResultRows() {
        if (this.srsMaxResultRows <= 0) {
            throw new IllegalArgumentException("--srs-max-result-rows must be positive");
        }
        return this.srsMaxResultRows;
    }

    public int getSRSMaxInputRows() {
        if (this.srsMaxInputRows <= 0) {
            throw new IllegalArgumentException("--srs-max-input-rows must be positive");
        }
        return this.srsMaxInputRows;
    }

    public int getSocketTimeoutSeconds() {
        if (this.socketTimeoutSeconds < 0) {
            throw new IllegalArgumentException("--socket-timeout-seconds must not be negative");
        }
        return this.socketTimeoutSeconds;
    }

    public boolean getSRSProStatistics() {
        return this.srsStatistics;
    }

    private static int probability(int value, String option) {
        if (value < 0 || value > 100) {
            throw new IllegalArgumentException(option + " must be in 0..100");
        }
        return value;
    }

    public int getSRSRule() {
        return this.srsRule;
    }

    @Override
    public List<PostgresOracleFactory> getTestOracleFactory() {
        return this.oracle;
    }

    public static enum PostgresOracleFactory implements OracleFactory<PostgresGlobalState>
    {
        NOREC{

            @Override
            public TestOracle<PostgresGlobalState> create(PostgresGlobalState globalState) throws SQLException {
                return new PostgresNoRECOracle(globalState);
            }
        }
        ,
        PQS{

            @Override
            public TestOracle<PostgresGlobalState> create(PostgresGlobalState globalState) throws SQLException {
                return new PostgresPivotedQuerySynthesisOracle(globalState);
            }

            @Override
            public boolean requiresAllTablesToContainRows() {
                return true;
            }
        }
        ,
        HAVING{

            @Override
            public TestOracle<PostgresGlobalState> create(PostgresGlobalState globalState) throws SQLException {
                return new PostgresTLPHavingOracle(globalState);
            }
        }
        ,
        QUERY_PARTITIONING{

            @Override
            public TestOracle<PostgresGlobalState> create(PostgresGlobalState globalState) throws SQLException {
                ArrayList oracles = new ArrayList();
                oracles.add(new PostgresTLPWhereOracle(globalState));
                oracles.add(new PostgresTLPHavingOracle(globalState));
                oracles.add(new PostgresTLPAggregateOracle(globalState));
                return new CompositeTestOracle<PostgresGlobalState>(oracles, globalState);
            }
        }
        ,
        CERT{

            @Override
            public TestOracle<PostgresGlobalState> create(PostgresGlobalState globalState) throws SQLException {
                return new PostgresCERTOracle(globalState);
            }

            @Override
            public boolean requiresAllTablesToContainRows() {
                return true;
            }
        }
        ,
        FUZZER{

            @Override
            public TestOracle<PostgresGlobalState> create(PostgresGlobalState globalState) throws Exception {
                return new PostgresFuzzer(globalState);
            }
        }
        ,
        SRSPRO{

            @Override
            public TestOracle<PostgresGlobalState> create(PostgresGlobalState globalState) throws SQLException {
                return new PostgresSRSProOracle(globalState);
            }

            @Override
            public boolean requiresAllTablesToContainRows() {
                return true;
            }
        };

    }
}

