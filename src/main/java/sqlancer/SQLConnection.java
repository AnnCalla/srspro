/*
 * Decompiled with CFR 0.152.
 */
package sqlancer;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import sqlancer.SQLancerDBConnection;

public class SQLConnection
implements SQLancerDBConnection {
    private final Connection connection;

    public SQLConnection(Connection connection) {
        this.connection = connection;
    }

    @Override
    public String getDatabaseVersion() throws SQLException {
        DatabaseMetaData meta = this.connection.getMetaData();
        return meta.getDatabaseProductVersion();
    }

    @Override
    public void close() throws SQLException {
        this.connection.close();
    }

    public Statement prepareStatement(String arg) throws SQLException {
        return this.connection.prepareStatement(arg);
    }

    public Statement createStatement() throws SQLException {
        return this.connection.createStatement();
    }
}

