/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.schema;

import sqlancer.IgnoreMeException;

public enum SQLite3DataType {
    NULL,
    INT,
    TEXT,
    REAL,
    NONE,
    BINARY;


    public static SQLite3DataType getTypeFromName(String name) {
        if (name.equals("integer")) {
            return INT;
        }
        if (name.equals("real")) {
            return REAL;
        }
        if (name.equals("text")) {
            return TEXT;
        }
        if (name.equals("blob")) {
            return NONE;
        }
        if (name.equals("null")) {
            return NULL;
        }
        throw new IgnoreMeException();
    }
}

