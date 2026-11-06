/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.log;

import java.text.SimpleDateFormat;
import java.util.Date;
import sqlancer.common.log.Loggable;
import sqlancer.common.query.Query;

public abstract class LoggableFactory {
    public Loggable createLoggableWithNoLinebreak(String input) {
        return this.createLoggable(input, "");
    }

    public Loggable createLoggable(String input) {
        return this.createLoggable(input, "\n");
    }

    protected abstract Loggable createLoggable(String var1, String var2);

    public abstract Query<?> getQueryForStateToReproduce(String var1);

    @Deprecated
    public abstract Query<?> commentOutQuery(Query<?> var1);

    public Loggable getInfo(String databaseName, String databaseVersion, long seedValue) {
        Date date = new Date();
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy/MM/dd HH:mm:ss");
        return this.infoToLoggable(dateFormat.format(date), databaseName, databaseVersion, seedValue);
    }

    protected abstract Loggable infoToLoggable(String var1, String var2, String var3, long var4);

    public abstract Loggable convertStacktraceToLoggable(Throwable var1);
}

