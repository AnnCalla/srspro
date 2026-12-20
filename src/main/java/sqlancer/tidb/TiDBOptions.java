/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb;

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
import sqlancer.tidb.TiDBProvider;
import sqlancer.tidb.oracle.TiDBCERTOracle;
import sqlancer.tidb.oracle.TiDBDQPOracle;
import sqlancer.tidb.oracle.TiDBEmptyOracle;
import sqlancer.tidb.oracle.TiDBSRSProOracle;
import sqlancer.tidb.oracle.TiDBTLPHavingOracle;
import sqlancer.tidb.oracle.TiDBTLPWhereOracle;

@Parameters(separators="=", commandDescription="TiDB (default port: 4000, default host: localhost)")
public class TiDBOptions
implements DBMSSpecificOptions<TiDBOptions.TiDBOracleFactory> {
    public static final String DEFAULT_HOST = "localhost";
    public static final int DEFAULT_PORT = 4000;
    @Parameter(names={"--max-num-tables"}, description="The maximum number of tables/views that can be created")
    public int maxNumTables = 10;
    @Parameter(names={"--max-num-indexes"}, description="The maximum number of indexes that can be created")
    public int maxNumIndexes = 20;
    @Parameter(names={"--oracle"})
    public List<TiDBOracleFactory> oracle = Arrays.asList(TiDBOracleFactory.QUERY_PARTITIONING);
    @Parameter(names={"--enable-non-prepared-plan-cache"})
    public boolean nonPreparePlanCache;
    @Parameter(names={"--tiflash"}, description="Enable TiFlash")
    public boolean tiflash;
    @Parameter(names={"--drop-database-after-success"}, description="Drop each TiDB test database after a successful run", arity=1)
    public boolean dropDatabaseAfterSuccess = true;
    @Parameter(names={"--drop-databases-with-prefix-before-start"}, description="Drop TiDB databases matching the configured SQLancer database prefix before the first test database is created", arity=1)
    public boolean dropDatabasesWithPrefixBeforeStart;
    @Parameter(names={"--srs-rule"}, description="Force a TiDB SRSPro rule ID (1-25); -1 selects randomly")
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

    public int getSRSRecursivePredicateProbability() {
        return TiDBOptions.probability(this.srsRecursivePredicateProbability, "--srs-recursive-predicate-probability");
    }

    public int getSRSPredicateRawProbability() {
        return TiDBOptions.probability(this.srsPredicateRawProbability, "--srs-predicate-raw-probability");
    }

    public int getSRSObservedLiteralProbability() {
        return TiDBOptions.probability(this.srsObservedLiteralProbability, "--srs-observed-literal-probability");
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
    public List<TiDBOracleFactory> getTestOracleFactory() {
        return this.oracle;
    }

    public static enum TiDBOracleFactory implements OracleFactory<TiDBProvider.TiDBGlobalState>
    {
        HAVING{

            @Override
            public TestOracle<TiDBProvider.TiDBGlobalState> create(TiDBProvider.TiDBGlobalState globalState) throws SQLException {
                return new TiDBTLPHavingOracle(globalState);
            }
        }
        ,
        WHERE{

            @Override
            public TestOracle<TiDBProvider.TiDBGlobalState> create(TiDBProvider.TiDBGlobalState globalState) throws SQLException {
                return new TiDBTLPWhereOracle(globalState);
            }
        }
        ,
        QUERY_PARTITIONING{

            @Override
            public TestOracle<TiDBProvider.TiDBGlobalState> create(TiDBProvider.TiDBGlobalState globalState) throws SQLException {
                ArrayList oracles = new ArrayList();
                oracles.add(new TiDBTLPWhereOracle(globalState));
                oracles.add(new TiDBTLPHavingOracle(globalState));
                return new CompositeTestOracle<TiDBProvider.TiDBGlobalState>(oracles, globalState);
            }
        }
        ,
        CERT{

            @Override
            public TestOracle<TiDBProvider.TiDBGlobalState> create(TiDBProvider.TiDBGlobalState globalState) throws SQLException {
                return new TiDBCERTOracle(globalState);
            }

            @Override
            public boolean requiresAllTablesToContainRows() {
                return true;
            }
        }
        ,
        DQP{

            @Override
            public TestOracle<TiDBProvider.TiDBGlobalState> create(TiDBProvider.TiDBGlobalState globalState) throws SQLException {
                return new TiDBDQPOracle(globalState);
            }
        }
        ,
        SRSPRO{

            @Override
            public TestOracle<TiDBProvider.TiDBGlobalState> create(TiDBProvider.TiDBGlobalState globalState) throws SQLException {
                return new TiDBSRSProOracle(globalState);
            }
        }
        ,
        Empty{

            @Override
            public TestOracle<TiDBProvider.TiDBGlobalState> create(TiDBProvider.TiDBGlobalState globalState) throws SQLException {
                return new TiDBEmptyOracle(globalState);
            }
        };

    }
}

