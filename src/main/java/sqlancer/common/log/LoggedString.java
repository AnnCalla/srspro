/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.log;

import sqlancer.common.log.Loggable;

public class LoggedString
implements Loggable {
    private final String loggedString;

    public LoggedString(String loggedString) {
        this.loggedString = loggedString;
    }

    @Override
    public String getLogString() {
        return this.loggedString;
    }
}

