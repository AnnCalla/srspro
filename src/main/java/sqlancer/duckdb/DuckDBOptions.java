/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.duckdb;

import com.beust.jcommander.Parameter;
import com.beust.jcommander.Parameters;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import sqlancer.DBMSSpecificOptions;
import sqlancer.OracleFactory;
import sqlancer.common.oracle.CompositeTestOracle;
import sqlancer.common.oracle.TestOracle;
import sqlancer.duckdb.DuckDBProvider;
import sqlancer.duckdb.oracle.DuckDBEmptyOracle;
import sqlancer.duckdb.oracle.DuckDBNoRECOracle;
import sqlancer.duckdb.oracle.DuckDBSRSProOracle;
import sqlancer.duckdb.oracle.tlp.DuckDBQueryPartitioningAggregateTester;
import sqlancer.duckdb.oracle.tlp.DuckDBQueryPartitioningDistinctTester;
import sqlancer.duckdb.oracle.tlp.DuckDBQueryPartitioningGroupByTester;
import sqlancer.duckdb.oracle.tlp.DuckDBQueryPartitioningHavingTester;
import sqlancer.duckdb.oracle.tlp.DuckDBQueryPartitioningWhereTester;

@Parameters(commandDescription="DuckDB")
public class DuckDBOptions
implements DBMSSpecificOptions<DuckDBOptions.DuckDBOracleFactory> {
    @Parameter(names={"--test-collate"}, arity=1)
    public boolean testCollate = true;
    @Parameter(names={"--test-check"}, description="Allow generating CHECK constraints in tables", arity=1)
    public boolean testCheckConstraints = true;
    @Parameter(names={"--test-default-values"}, description="Allow generating DEFAULT values in tables", arity=1)
    public boolean testDefaultValues = true;
    @Parameter(names={"--test-not-null"}, description="Allow generating NOT NULL constraints in tables", arity=1)
    public boolean testNotNullConstraints = true;
    @Parameter(names={"--test-functions"}, description="Allow generating functions in expressions", arity=1)
    public boolean testFunctions = true;
    @Parameter(names={"--test-casts"}, description="Allow generating casts in expressions", arity=1)
    public boolean testCasts = true;
    @Parameter(names={"--test-between"}, description="Allow generating the BETWEEN operator in expressions", arity=1)
    public boolean testBetween = true;
    @Parameter(names={"--test-in"}, description="Allow generating the IN operator in expressions", arity=1)
    public boolean testIn = true;
    @Parameter(names={"--test-case"}, description="Allow generating the CASE operator in expressions", arity=1)
    public boolean testCase = true;
    @Parameter(names={"--test-binary-logicals"}, description="Allow generating AND and OR in expressions", arity=1)
    public boolean testBinaryLogicals = true;
    @Parameter(names={"--test-int-constants"}, description="Allow generating INTEGER constants", arity=1)
    public boolean testIntConstants = true;
    @Parameter(names={"--test-varchar-constants"}, description="Allow generating VARCHAR constants", arity=1)
    public boolean testStringConstants = true;
    @Parameter(names={"--test-date-constants"}, description="Allow generating DATE constants", arity=1)
    public boolean testDateConstants = true;
    @Parameter(names={"--test-timestamp-constants"}, description="Allow generating TIMESTAMP constants", arity=1)
    public boolean testTimestampConstants = true;
    @Parameter(names={"--test-float-constants"}, description="Allow generating floating-point constants", arity=1)
    public boolean testFloatConstants = true;
    @Parameter(names={"--test-boolean-constants"}, description="Allow generating boolean constants", arity=1)
    public boolean testBooleanConstants = true;
    @Parameter(names={"--test-binary-comparisons"}, description="Allow generating binary comparison operators (e.g., >= or LIKE)", arity=1)
    public boolean testBinaryComparisons = true;
    @Parameter(names={"--test-indexes"}, description="Allow explicit (i.e. CREATE INDEX) and implicit (i.e., UNIQUE and PRIMARY KEY) indexes", arity=1)
    public boolean testIndexes = false;
    @Parameter(names={"--test-rowid"}, description="Test tables' rowid columns", arity=1)
    public boolean testRowid = false;
    @Parameter(names={"--max-num-views"}, description="The maximum number of views that can be generated for a database", arity=1)
    public int maxNumViews = 1;
    @Parameter(names={"--max-num-deletes"}, description="The maximum number of DELETE statements that are issued for a database", arity=1)
    public int maxNumDeletes = 0;
    @Parameter(names={"--max-num-updates"}, description="The maximum number of UPDATE statements that are issued for a database", arity=1)
    public int maxNumUpdates = 5;
    @Parameter(names={"--oracle"})
    public List<DuckDBOracleFactory> oracles = Arrays.asList(DuckDBOracleFactory.QUERY_PARTITIONING);
    @Parameter(names={"--srs-rule"}, description="Force a DuckDB SRSPro rule ID (1-25); -1 selects randomly")
    private int srsRule = -1;
    @Parameter(names={"--srs-recursive-predicate-probability"})
    private int srsRecursivePredicateProbability = 20;
    @Parameter(names={"--srs-predicate-raw-probability"})
    private int srsPredicateRawProbability = 20;
    @Parameter(names={"--srs-observed-literal-probability"})
    private int srsObservedLiteralProbability = 60;
    @Parameter(names={"--srs-predicate-probe-timeout-seconds"})
    private int srsPredicateProbeTimeoutSeconds = 1;
    @Parameter(names={"--srs-statistics"}, description="Print cumulative SRSPro coverage statistics", arity=1)
    private boolean srsStatistics;
    @Parameter(names={"--srs-signed-zero-order-check"}, description="Run the sign-sensitive ORDER BY check; it reports the known duckdb issue 25417 on DuckDB 1.5.x", arity=1)
    private boolean srsSignedZeroOrderCheck;

    public int getSRSRecursivePredicateProbability() {
        return DuckDBOptions.probability(this.srsRecursivePredicateProbability, "--srs-recursive-predicate-probability");
    }

    public int getSRSPredicateRawProbability() {
        return DuckDBOptions.probability(this.srsPredicateRawProbability, "--srs-predicate-raw-probability");
    }

    public int getSRSObservedLiteralProbability() {
        return DuckDBOptions.probability(this.srsObservedLiteralProbability, "--srs-observed-literal-probability");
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

    public boolean getSRSSignedZeroOrderCheck() {
        return this.srsSignedZeroOrderCheck;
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
    public List<DuckDBOracleFactory> getTestOracleFactory() {
        return this.oracles;
    }

    public static enum DuckDBOracleFactory implements OracleFactory<DuckDBProvider.DuckDBGlobalState>
    {
        Empty{

            @Override
            public TestOracle<DuckDBProvider.DuckDBGlobalState> create(DuckDBProvider.DuckDBGlobalState globalState) throws SQLException {
                return new DuckDBEmptyOracle(globalState);
            }
        }
        ,
        SRSPRO{

            @Override
            public TestOracle<DuckDBProvider.DuckDBGlobalState> create(DuckDBProvider.DuckDBGlobalState globalState) throws SQLException {
                return new DuckDBSRSProOracle(globalState);
            }
        }
        ,
        NOREC{

            @Override
            public TestOracle<DuckDBProvider.DuckDBGlobalState> create(DuckDBProvider.DuckDBGlobalState globalState) throws SQLException {
                return new DuckDBNoRECOracle(globalState);
            }
        }
        ,
        HAVING{

            @Override
            public TestOracle<DuckDBProvider.DuckDBGlobalState> create(DuckDBProvider.DuckDBGlobalState globalState) throws SQLException {
                return new DuckDBQueryPartitioningHavingTester(globalState);
            }
        }
        ,
        WHERE{

            @Override
            public TestOracle<DuckDBProvider.DuckDBGlobalState> create(DuckDBProvider.DuckDBGlobalState globalState) throws SQLException {
                return new DuckDBQueryPartitioningWhereTester(globalState);
            }
        }
        ,
        GROUP_BY{

            @Override
            public TestOracle<DuckDBProvider.DuckDBGlobalState> create(DuckDBProvider.DuckDBGlobalState globalState) throws SQLException {
                return new DuckDBQueryPartitioningGroupByTester(globalState);
            }
        }
        ,
        AGGREGATE{

            @Override
            public TestOracle<DuckDBProvider.DuckDBGlobalState> create(DuckDBProvider.DuckDBGlobalState globalState) throws SQLException {
                return new DuckDBQueryPartitioningAggregateTester(globalState);
            }
        }
        ,
        DISTINCT{

            @Override
            public TestOracle<DuckDBProvider.DuckDBGlobalState> create(DuckDBProvider.DuckDBGlobalState globalState) throws SQLException {
                return new DuckDBQueryPartitioningDistinctTester(globalState);
            }
        }
        ,
        QUERY_PARTITIONING{

            @Override
            public TestOracle<DuckDBProvider.DuckDBGlobalState> create(DuckDBProvider.DuckDBGlobalState globalState) throws SQLException {
                ArrayList oracles = new ArrayList();
                oracles.add(new DuckDBQueryPartitioningWhereTester(globalState));
                oracles.add(new DuckDBQueryPartitioningHavingTester(globalState));
                oracles.add(new DuckDBQueryPartitioningAggregateTester(globalState));
                oracles.add(new DuckDBQueryPartitioningDistinctTester(globalState));
                oracles.add(new DuckDBQueryPartitioningGroupByTester(globalState));
                return new CompositeTestOracle<DuckDBProvider.DuckDBGlobalState>(oracles, globalState);
            }
        };

    }
}

