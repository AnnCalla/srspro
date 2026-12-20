/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb;

import com.beust.jcommander.Parameter;
import com.beust.jcommander.Parameters;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import sqlancer.DBMSSpecificOptions;
import sqlancer.OracleFactory;
import sqlancer.cockroachdb.CockroachDBProvider;
import sqlancer.cockroachdb.oracle.CockroachDBCERTOracle;
import sqlancer.cockroachdb.oracle.CockroachDBNoRECOracle;
import sqlancer.cockroachdb.oracle.CockroachDBSRSProOracle;
import sqlancer.cockroachdb.oracle.tlp.CockroachDBTLPAggregateOracle;
import sqlancer.cockroachdb.oracle.tlp.CockroachDBTLPDistinctOracle;
import sqlancer.cockroachdb.oracle.tlp.CockroachDBTLPExtendedWhereOracle;
import sqlancer.cockroachdb.oracle.tlp.CockroachDBTLPGroupByOracle;
import sqlancer.cockroachdb.oracle.tlp.CockroachDBTLPHavingOracle;
import sqlancer.cockroachdb.oracle.tlp.CockroachDBTLPWhereOracle;
import sqlancer.common.oracle.CompositeTestOracle;
import sqlancer.common.oracle.TestOracle;

@Parameters(separators="=", commandDescription="CockroachDB (default port: 26257 default host: localhost)")
public class CockroachDBOptions
implements DBMSSpecificOptions<CockroachDBOptions.CockroachDBOracleFactory> {
    public static final String DEFAULT_HOST = "localhost";
    public static final int DEFAULT_PORT = 26257;
    @Parameter(names={"--oracle"})
    public CockroachDBOracleFactory oracle = CockroachDBOracleFactory.NOREC;
    @Parameter(names={"--test-hash-indexes"}, description="Test the USING HASH WITH BUCKET_COUNT=n_buckets option in CREATE INDEX")
    public boolean testHashIndexes = true;
    @Parameter(names={"--test-temp-tables"}, description="Test TEMPORARY tables")
    public boolean testTempTables;
    @Parameter(names={"--max-num-tables"}, description="The maximum number of tables that can be created")
    public int maxNumTables = 10;
    @Parameter(names={"--max-num-indexes"}, description="The maximum number of indexes that can be created")
    public int maxNumIndexes = 20;

    @Override
    public List<CockroachDBOracleFactory> getTestOracleFactory() {
        return Arrays.asList(this.oracle);
    }

    public static enum CockroachDBOracleFactory implements OracleFactory<CockroachDBProvider.CockroachDBGlobalState>
    {
        NOREC{

            @Override
            public TestOracle<CockroachDBProvider.CockroachDBGlobalState> create(CockroachDBProvider.CockroachDBGlobalState globalState) throws SQLException {
                return new CockroachDBNoRECOracle(globalState);
            }
        }
        ,
        AGGREGATE{

            @Override
            public TestOracle<CockroachDBProvider.CockroachDBGlobalState> create(CockroachDBProvider.CockroachDBGlobalState globalState) throws SQLException {
                return new CockroachDBTLPAggregateOracle(globalState);
            }
        }
        ,
        GROUP_BY{

            @Override
            public TestOracle<CockroachDBProvider.CockroachDBGlobalState> create(CockroachDBProvider.CockroachDBGlobalState globalState) throws SQLException {
                return new CockroachDBTLPGroupByOracle(globalState);
            }
        }
        ,
        HAVING{

            @Override
            public TestOracle<CockroachDBProvider.CockroachDBGlobalState> create(CockroachDBProvider.CockroachDBGlobalState globalState) throws SQLException {
                return new CockroachDBTLPHavingOracle(globalState);
            }
        }
        ,
        WHERE{

            @Override
            public TestOracle<CockroachDBProvider.CockroachDBGlobalState> create(CockroachDBProvider.CockroachDBGlobalState globalState) throws SQLException {
                return new CockroachDBTLPWhereOracle(globalState);
            }
        }
        ,
        DISTINCT{

            @Override
            public TestOracle<CockroachDBProvider.CockroachDBGlobalState> create(CockroachDBProvider.CockroachDBGlobalState globalState) throws SQLException {
                return new CockroachDBTLPDistinctOracle(globalState);
            }
        }
        ,
        EXTENDED_WHERE{

            @Override
            public TestOracle<CockroachDBProvider.CockroachDBGlobalState> create(CockroachDBProvider.CockroachDBGlobalState globalState) throws SQLException {
                return new CockroachDBTLPExtendedWhereOracle(globalState);
            }
        }
        ,
        QUERY_PARTITIONING{

            @Override
            public TestOracle<CockroachDBProvider.CockroachDBGlobalState> create(CockroachDBProvider.CockroachDBGlobalState globalState) throws SQLException {
                ArrayList oracles = new ArrayList();
                oracles.add(new CockroachDBTLPAggregateOracle(globalState));
                oracles.add(new CockroachDBTLPHavingOracle(globalState));
                oracles.add(new CockroachDBTLPWhereOracle(globalState));
                oracles.add(new CockroachDBTLPGroupByOracle(globalState));
                oracles.add(new CockroachDBTLPExtendedWhereOracle(globalState));
                oracles.add(new CockroachDBTLPDistinctOracle(globalState));
                return new CompositeTestOracle<CockroachDBProvider.CockroachDBGlobalState>(oracles, globalState);
            }
        }
        ,
        CERT{

            @Override
            public TestOracle<CockroachDBProvider.CockroachDBGlobalState> create(CockroachDBProvider.CockroachDBGlobalState globalState) throws SQLException {
                return new CockroachDBCERTOracle(globalState);
            }

            @Override
            public boolean requiresAllTablesToContainRows() {
                return true;
            }
        }
        ,
        SRS{

            @Override
            public TestOracle<CockroachDBProvider.CockroachDBGlobalState> create(CockroachDBProvider.CockroachDBGlobalState globalState) throws SQLException {
                return new CockroachDBSRSProOracle(globalState);
            }

            @Override
            public boolean requiresAllTablesToContainRows() {
                return true;
            }
        };

    }
}

