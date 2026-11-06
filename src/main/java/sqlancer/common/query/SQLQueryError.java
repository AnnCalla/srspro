/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.query;

public class SQLQueryError
implements Comparable<SQLQueryError> {
    private ErrorLevel level;
    private int code;
    private String message;

    public void setLevel(String level) {
        this.level = ErrorLevel.valueOf(level.toUpperCase());
    }

    public void setCode(int code) {
        this.code = code;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public ErrorLevel getLevel() {
        return this.level;
    }

    public int getCode() {
        return this.code;
    }

    public String getMessage() {
        return this.message;
    }

    public boolean hasSameLevel(SQLQueryError that) {
        if (this.level == null && that.getLevel() == null) {
            return true;
        }
        return this.level != null && this.level.equals((Object)that.getLevel());
    }

    public boolean hasSameCodeAndMessage(SQLQueryError that) {
        if (this.code != that.getCode()) {
            return false;
        }
        if (this.message == null && that.getMessage() == null) {
            return true;
        }
        return this.message != null && this.message.equals(that.getMessage());
    }

    public boolean equals(Object that) {
        SQLQueryError thatError;
        if (that == null) {
            return false;
        }
        return that instanceof SQLQueryError && this.hasSameLevel(thatError = (SQLQueryError)that) && this.hasSameCodeAndMessage(thatError);
    }

    public String toString() {
        return String.format("Level: %s; Code: %d; Message: %s.", new Object[]{this.level, this.code, this.message});
    }

    @Override
    public int compareTo(SQLQueryError that) {
        int res;
        if (this.code < that.getCode()) {
            return -1;
        }
        if (this.code > that.getCode()) {
            return 1;
        }
        if (this.level == null && that.getLevel() != null) {
            return -1;
        }
        if (this.level != null && that.getLevel() == null) {
            return 1;
        }
        if (this.level != null && that.getLevel() != null && (res = this.level.compareTo(that.getLevel())) != 0) {
            return res;
        }
        if (this.message == null && that.getMessage() != null) {
            return -1;
        }
        if (this.message != null && that.getMessage() == null) {
            return 1;
        }
        if (this.message != null && that.getMessage() != null && (res = this.message.compareTo(that.getMessage())) != 0) {
            return res;
        }
        return 0;
    }

    public static enum ErrorLevel {
        WARNING,
        ERROR;

    }
}

