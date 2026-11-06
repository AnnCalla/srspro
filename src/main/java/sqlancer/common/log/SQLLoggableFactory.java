/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.log;

import java.io.PrintWriter;
import java.io.StringWriter;
import sqlancer.common.log.Loggable;
import sqlancer.common.log.LoggableFactory;
import sqlancer.common.log.LoggedString;
import sqlancer.common.query.Query;
import sqlancer.common.query.SQLQueryAdapter;

public class SQLLoggableFactory
extends LoggableFactory {
    @Override
    protected Loggable createLoggable(String input, String suffix) {
        Object completeString = input;
        if (!input.endsWith(";")) {
            completeString = (String)completeString + ";";
        }
        completeString = ((String)completeString).replace("\n", "\\n");
        completeString = ((String)completeString).replace("\r", "\\r");
        if (suffix != null && suffix.length() != 0) {
            completeString = (String)completeString + suffix;
        }
        return new LoggedString((String)completeString);
    }

    public SQLQueryAdapter getQueryForStateToReproduce(String queryString) {
        return new SQLQueryAdapter(queryString);
    }

    public SQLQueryAdapter commentOutQuery(Query<?> query) {
        String queryString = query.getLogString();
        String newQueryString = "-- " + queryString;
        return new SQLQueryAdapter(newQueryString);
    }

    @Override
    protected Loggable infoToLoggable(String time, String databaseName, String databaseVersion, long seedValue) {
        StringBuilder sb = new StringBuilder();
        sb.append("-- Time: ").append(time).append("\n");
        sb.append("-- Database: ").append(databaseName).append("\n");
        sb.append("-- Database version: ").append(databaseVersion).append("\n");
        sb.append("-- seed value: ").append(seedValue).append("\n");
        return new LoggedString(sb.toString());
    }

    @Override
    public Loggable convertStacktraceToLoggable(Throwable throwable) {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        throwable.printStackTrace(pw);
        return new LoggedString("--" + sw.toString().replace("\n", "\n--"));
    }
}

