/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql;

import sqlancer.common.query.ExpectedErrors;
import sqlancer.mysql.MySQLBugs;

public final class MySQLErrors {
    private MySQLErrors() {
    }

    public static void addExpressionErrors(ExpectedErrors errors) {
        errors.add("BIGINT value is out of range");
        errors.add("is not valid for CHARACTER SET");
        errors.add("For input string");
        if (MySQLBugs.bug111471) {
            errors.add("Memory capacity exceeded");
        }
    }

    public static void addInsertUpdateErrors(ExpectedErrors errors) {
        errors.add("doesn't have a default value");
        errors.add("Data truncation");
        errors.add("Incorrect integer value");
        errors.add("Duplicate entry");
        errors.add("Data truncated for column");
        errors.add("Data truncated for functional index");
        errors.add("cannot be null");
        errors.add("Incorrect decimal value");
        errors.add("Incorrect FLOAT value:");
        errors.add("Incorrect DOUBLE value:");
        errors.add("Incorrect DECIMAL value:");
    }
}

