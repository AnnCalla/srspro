/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.query;

import java.io.Closeable;
import java.sql.ResultSet;
import java.sql.SQLException;

public class SQLancerResultSet
implements Closeable {
    ResultSet rs;
    private Runnable runnableEpilogue;

    public SQLancerResultSet(ResultSet rs) {
        this.rs = rs;
    }

    @Override
    public void close() {
        try {
            if (this.runnableEpilogue != null) {
                this.runnableEpilogue.run();
            }
            this.rs.getStatement().close();
            this.rs.close();
        }
        catch (SQLException e) {
            throw new AssertionError((Object)e);
        }
    }

    public boolean next() throws SQLException {
        return this.rs.next();
    }

    public int getInt(int i) throws SQLException {
        return this.rs.getInt(i);
    }

    public String getString(int i) throws SQLException {
        return this.rs.getString(i);
    }

    public boolean isClosed() throws SQLException {
        return this.rs.isClosed();
    }

    public long getLong(int i) throws SQLException {
        return this.rs.getLong(i);
    }

    public String getType(int i) throws SQLException {
        return this.rs.getMetaData().getColumnTypeName(i);
    }

    public ResultSet get() {
        return this.rs;
    }

    public void registerEpilogue(Runnable runnableEpilogue) {
        this.runnableEpilogue = runnableEpilogue;
    }
}

