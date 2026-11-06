/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql;

import java.sql.SQLException;
import sqlancer.SQLConnection;
import sqlancer.SQLGlobalState;
import sqlancer.mysql.MySQLOptions;
import sqlancer.mysql.MySQLSchema;

public class MySQLGlobalState
extends SQLGlobalState<MySQLOptions, MySQLSchema> {
    @Override
    protected MySQLSchema readSchema() throws SQLException {
        return MySQLSchema.fromConnection((SQLConnection)this.getConnection(), this.getDatabaseName());
    }

    public boolean usesPQS() {
        return ((MySQLOptions)this.getDbmsSpecificOptions()).oracles.stream().anyMatch(o -> o == MySQLOptions.MySQLOracleFactory.PQS);
    }
}

