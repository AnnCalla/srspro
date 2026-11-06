/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.duckdb;

import java.util.ArrayList;
import java.util.List;
import sqlancer.common.query.ExpectedErrors;

public final class DuckDBErrors {
    private DuckDBErrors() {
    }

    public static List<String> getExpressionErrors() {
        ArrayList<String> errors = new ArrayList<String>();
        errors.add("with non-constant precision is not supported");
        errors.add("Like pattern must not end with escape character");
        errors.add("Could not convert string");
        errors.add("ORDER term out of range - should be between ");
        errors.add("You might need to add explicit type casts.");
        errors.add("can't be cast because the value is out of range for the destination type");
        errors.add("field value out of range");
        errors.add("Unimplemented type for cast");
        errors.add("Escape string must be empty or one character.");
        errors.add("Type mismatch when combining rows");
        errors.add("invalid UTF-8");
        errors.add("String value is not valid UTF8");
        errors.add("Invalid TypeId ");
        errors.add("GROUP BY clause cannot contain aggregates!");
        errors.addAll(DuckDBErrors.getRegexErrors());
        errors.addAll(DuckDBErrors.getFunctionErrors());
        errors.add("Overflow in multiplication");
        errors.add("Out of Range");
        errors.add("Date out of range");
        errors.add("Cannot combine types with different collation!");
        errors.add("collations are only supported for type varchar");
        errors.add("Like pattern must not end with escape character!");
        errors.add("does not have a column named \"rowid\"");
        errors.add("does not have a column named");
        errors.add("Contents of view were altered: types don't match!");
        errors.add("Not implemented: ROUND(DECIMAL, INTEGER) with non-constant precision is not supported");
        errors.add("Cannot subtract infinite timestamps");
        errors.add("Timestamp difference is out of bounds");
        errors.add("syntax error at or near");
        errors.add("an explicit cast is required");
        return errors;
    }

    public static void addExpressionErrors(ExpectedErrors errors) {
        errors.addAll(DuckDBErrors.getExpressionErrors());
    }

    public static List<String> getInsertErrors() {
        ArrayList<String> errors = new ArrayList<String>();
        errors.addAll(DuckDBErrors.getRegexErrors());
        errors.addAll(DuckDBErrors.getFunctionErrors());
        errors.add("NOT NULL constraint failed");
        errors.add("PRIMARY KEY or UNIQUE constraint violated");
        errors.add("duplicate key");
        errors.add("can't be cast because the value is out of range for the destination type");
        errors.add("Could not convert string");
        errors.add("Unimplemented type for cast");
        errors.add("field value out of range");
        errors.add("CHECK constraint failed");
        errors.add("Cannot explicitly insert values into rowid column");
        errors.add(" Column with name rowid does not exist!");
        errors.add("Could not cast value");
        errors.add("create unique index, table contains duplicate data");
        errors.add("Failed to cast");
        errors.add("does not have a column with name \"rowid\"");
        errors.add("does not have a column with name");
        errors.add("violates primary key constraint");
        errors.add("violates unique constraint");
        errors.add("Referenced update column rowid not found in table");
        errors.add("Invalid Input Error: unexpected )");
        errors.add("Argument index \"0\" out of range");
        return errors;
    }

    public static void addInsertErrors(ExpectedErrors errors) {
        errors.addAll(DuckDBErrors.getInsertErrors());
    }

    public static List<String> getGroupByErrors() {
        ArrayList<String> errors = new ArrayList<String>();
        errors.add("must appear in the GROUP BY clause or be used in an aggregate function");
        errors.add("GROUP BY term out of range");
        return errors;
    }

    public static void addGroupByErrors(ExpectedErrors errors) {
        errors.addAll(DuckDBErrors.getGroupByErrors());
    }

    private static List<String> getRegexErrors() {
        ArrayList<String> errors = new ArrayList<String>();
        errors.add("missing ]");
        errors.add("missing )");
        errors.add("invalid escape sequence");
        errors.add("no argument for repetition operator: ");
        errors.add("bad repetition operator");
        errors.add("trailing \\");
        errors.add("invalid perl operator");
        errors.add("invalid character class range");
        errors.add("width is not integer");
        return errors;
    }

    private static List<String> getFunctionErrors() {
        ArrayList<String> errors = new ArrayList<String>();
        errors.add("SUBSTRING cannot handle negative lengths");
        errors.add("is undefined outside [-1,1]");
        errors.add("invalid type specifier");
        errors.add("argument index out of range");
        errors.add("invalid format string");
        errors.add("number is too big");
        errors.add("Like pattern must not end with escape character!");
        errors.add("Could not choose a best candidate function for the function call \"date_part");
        errors.add("extract specifier");
        errors.add("not recognized");
        errors.add("not supported");
        errors.add("Failed to cast");
        errors.add("Conversion Error");
        errors.add("Could not cast value");
        errors.add("Insufficient padding in RPAD");
        errors.add("Could not choose a best candidate function for the function call");
        errors.add("expected a numeric precision field");
        errors.add("with non-constant precision is not supported");
        return errors;
    }
}

