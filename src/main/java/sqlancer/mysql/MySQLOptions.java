/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql;

import com.beust.jcommander.Parameter;
import com.beust.jcommander.Parameters;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import sqlancer.DBMSSpecificOptions;
import sqlancer.OracleFactory;
import sqlancer.common.gen.SRSProDataValues;
import sqlancer.common.oracle.TestOracle;
import sqlancer.mysql.MySQLGlobalState;
import sqlancer.mysql.oracle.MySQLCERTOracle;
import sqlancer.mysql.oracle.MySQLEmptyOracle;
import sqlancer.mysql.oracle.MySQLFuzzer;
import sqlancer.mysql.oracle.MySQLPivotedQuerySynthesisOracle;
import sqlancer.mysql.oracle.MySQLSRSProOracle;
import sqlancer.mysql.oracle.MySQLTLPWhereOracle;

@Parameters(separators="=", commandDescription="MySQL (default port: 3306, default host: localhost)")
public class MySQLOptions
implements DBMSSpecificOptions<MySQLOptions.MySQLOracleFactory> {
    public static final String DEFAULT_HOST = "localhost";
    public static final int DEFAULT_PORT = 3306;
    @Parameter(names={"--oracle"})
    public List<MySQLOracleFactory> oracles = Arrays.asList(MySQLOracleFactory.TLP_WHERE);
    @Parameter(names={"--srs-rule"}, description="Force a MySQL SRSPro rule ID (1-25); -1 selects randomly")
    private int srsRule = -1;
    @Parameter(names={"--srs-data-pool-probability"}, description="Percentage (0..100) of SRSPro inserted values drawn from a shared small domain; 0 keeps the original generator")
    private int srsDataPoolProbability = 30;
    @Parameter(names={"--srs-recursive-predicate-probability"}, description="Percentage (0..100) of SRSPro rich selection and unconstrained JOIN predicates generated recursively; 0 provides a template baseline")
    private int srsRecursivePredicateProbability = 20;
    @Parameter(names={"--srs-predicate-raw-probability"}, description="Percentage (0..100) of SRSPro free predicates selected without a sample probe")
    private int srsPredicateRawProbability = 20;
    @Parameter(names={"--srs-observed-literal-probability"}, description="Percentage (0..100) of SRSPro ordinary predicate literals drawn from values observed by earlier probes")
    private int srsObservedLiteralProbability = 60;
    @Parameter(names={"--srs-predicate-probe-timeout-seconds"}, description="Positive JDBC timeout in seconds for an SRSPro predicate sample probe")
    private int srsPredicateProbeTimeoutSeconds = 1;
    @Parameter(names={"--srs-statistics"}, description="Print cumulative MySQL SRSPro rule/branch statistics every 60 seconds and at shutdown", arity=1)
    private boolean srsStatistics;

    public int getSRSDataPoolProbability() {
        return SRSProDataValues.validateProbability(this.srsDataPoolProbability);
    }

    public int getSRSRecursivePredicateProbability() {
        if (this.srsRecursivePredicateProbability < 0 || this.srsRecursivePredicateProbability > 100) {
            throw new IllegalArgumentException("--srs-recursive-predicate-probability must be in 0..100");
        }
        return this.srsRecursivePredicateProbability;
    }

    public int getSRSPredicateRawProbability() {
        if (this.srsPredicateRawProbability < 0 || this.srsPredicateRawProbability > 100) {
            throw new IllegalArgumentException("--srs-predicate-raw-probability must be in 0..100");
        }
        return this.srsPredicateRawProbability;
    }

    public int getSRSObservedLiteralProbability() {
        if (this.srsObservedLiteralProbability < 0 || this.srsObservedLiteralProbability > 100) {
            throw new IllegalArgumentException("--srs-observed-literal-probability must be in 0..100");
        }
        return this.srsObservedLiteralProbability;
    }

    public int getSRSPredicateProbeTimeoutSeconds() {
        if (this.srsPredicateProbeTimeoutSeconds <= 0) {
            throw new IllegalArgumentException("--srs-predicate-probe-timeout-seconds must be positive");
        }
        return this.srsPredicateProbeTimeoutSeconds;
    }

    public boolean getSRSProStatistics() {
        return this.srsStatistics;
    }

    public int getSRSRule() {
        return this.srsRule;
    }

    @Override
    public List<MySQLOracleFactory> getTestOracleFactory() {
        return this.oracles;
    }

    public static enum MySQLOracleFactory implements OracleFactory<MySQLGlobalState>
    {
        TLP_WHERE{

            @Override
            public TestOracle<MySQLGlobalState> create(MySQLGlobalState globalState) throws SQLException {
                return new MySQLTLPWhereOracle(globalState);
            }
        }
        ,
        PQS{

            @Override
            public TestOracle<MySQLGlobalState> create(MySQLGlobalState globalState) throws SQLException {
                return new MySQLPivotedQuerySynthesisOracle(globalState);
            }

            @Override
            public boolean requiresAllTablesToContainRows() {
                return true;
            }
        }
        ,
        CERT{

            @Override
            public TestOracle<MySQLGlobalState> create(MySQLGlobalState globalState) throws SQLException {
                return new MySQLCERTOracle(globalState);
            }

            @Override
            public boolean requiresAllTablesToContainRows() {
                return true;
            }
        }
        ,
        FUZZER{

            @Override
            public TestOracle<MySQLGlobalState> create(MySQLGlobalState globalState) throws Exception {
                return new MySQLFuzzer(globalState);
            }
        }
        ,
        SRSPRO{

            @Override
            public TestOracle<MySQLGlobalState> create(MySQLGlobalState globalState) throws SQLException {
                return new MySQLSRSProOracle(globalState);
            }

            @Override
            public boolean requiresAllTablesToContainRows() {
                return true;
            }
        }
        ,
        Empty{

            @Override
            public TestOracle<MySQLGlobalState> create(MySQLGlobalState globalState) throws SQLException {
                return new MySQLEmptyOracle(globalState);
            }

            @Override
            public boolean requiresAllTablesToContainRows() {
                return true;
            }
        };

    }
}

