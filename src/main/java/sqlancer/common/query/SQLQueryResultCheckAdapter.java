/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.query;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.function.Consumer;
import sqlancer.GlobalState;
import sqlancer.SQLConnection;
import sqlancer.common.query.SQLQueryAdapter;

public class SQLQueryResultCheckAdapter
extends SQLQueryAdapter {
    private final Consumer<ResultSet> rsChecker;

    public SQLQueryResultCheckAdapter(String query, Consumer<ResultSet> rsChecker) {
        super(query);
        this.rsChecker = rsChecker;
    }

    @Override
    public <G extends GlobalState<?, ?, SQLConnection>> boolean execute(G globalState, String ... fills) throws SQLException {
        boolean bl;
        block8: {
            Statement s = globalState.getConnection().createStatement();
            try {
                ResultSet rs = s.executeQuery(this.getQueryString());
                this.rsChecker.accept(rs);
                bl = true;
                if (s == null) break block8;
            }
            catch (Throwable throwable) {
                try {
                    if (s != null) {
                        try {
                            s.close();
                        }
                        catch (Throwable throwable2) {
                            throwable.addSuppressed(throwable2);
                        }
                    }
                    throw throwable;
                }
                catch (Exception e) {
                    this.checkException(e);
                    return false;
                }
            }
            s.close();
        }
        return bl;
    }
}

