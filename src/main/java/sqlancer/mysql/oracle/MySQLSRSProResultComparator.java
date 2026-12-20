/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.oracle;

import com.mysql.cj.jdbc.result.ResultSetMetaData;
import com.mysql.cj.result.Field;
import java.nio.charset.StandardCharsets;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import sqlancer.SQLConnection;
import sqlancer.mysql.MySQLGlobalState;

final class MySQLSRSProResultComparator {
    private static final AtomicLong TEMPORARY_TABLE_ID = new AtomicLong();

    private MySQLSRSProResultComparator() {
    }

    static boolean isRepresentativeCandidate(String leftQuery, String rightQuery) {
        String sql = MySQLSRSProResultComparator.stripSqlLiterals(leftQuery + "\n" + rightQuery).toUpperCase(Locale.ROOT);
        if (sql.matches("(?s).*\\bBINARY\\b.*") || sql.matches("(?s).*\\bCOLLATE\\b.*(?:_BIN|_CS|BINARY).*") || sql.matches("(?s).*\\b(HEX|UNHEX|OCTET_LENGTH|LENGTH|ASCII|ORD)\\s*\\(.*")) {
            return false;
        }
        return sql.matches("(?s).*\\b(DISTINCT|GROUP\\s+BY|UNION(?!\\s+ALL)|INTERSECT)\\b.*") || sql.matches("(?s).*\\b(COUNT|MIN|MAX)\\s*\\(.*");
    }

    static boolean containsUnionAll(String leftQuery, String rightQuery) {
        return MySQLSRSProResultComparator.stripSqlLiterals(leftQuery + "\n" + rightQuery).toUpperCase(Locale.ROOT).matches("(?s).*\\bUNION\\s+ALL\\b.*");
    }

    private static String stripSqlLiterals(String sql) {
        StringBuilder result = new StringBuilder(sql.length());
        char quote = '\u0000';
        boolean lineComment = false;
        boolean blockComment = false;
        for (int i = 0; i < sql.length(); ++i) {
            char next;
            char c = sql.charAt(i);
            char c2 = next = i + 1 < sql.length() ? sql.charAt(i + 1) : (char)'\u0000';
            if (lineComment) {
                if (c != '\n' && c != '\r') continue;
                lineComment = false;
                result.append(c);
                continue;
            }
            if (blockComment) {
                if (c != '*' || next != '/') continue;
                blockComment = false;
                ++i;
                continue;
            }
            if (quote != '\u0000') {
                if (c == quote) {
                    if (next == quote) {
                        ++i;
                        continue;
                    }
                    quote = '\u0000';
                    continue;
                }
                if (c != '\\') continue;
                ++i;
                continue;
            }
            if (c == '-' && next == '-') {
                lineComment = true;
                ++i;
                continue;
            }
            if (c == '/' && next == '*') {
                blockComment = true;
                ++i;
                continue;
            }
            if (c == '\'' || c == '\"' || c == '`') {
                quote = c;
                result.append(' ');
                continue;
            }
            result.append(c);
        }
        return result.toString();
    }

    static ResultMetadata captureMetadata(java.sql.ResultSetMetaData metadata) {
        if (metadata == null) {
            return null;
        }
        try {
            ResultSetMetaData mysqlMetadata = metadata.unwrap(ResultSetMetaData.class);
            Field[] fields = mysqlMetadata.getFields();
            if (fields == null || fields.length != metadata.getColumnCount()) {
                return null;
            }
            ArrayList<ColumnMetadata> columns = new ArrayList<ColumnMetadata>();
            for (int i = 1; i <= metadata.getColumnCount(); ++i) {
                columns.add(new ColumnMetadata(MySQLSRSProResultComparator.typeFamily(metadata.getColumnType(i), metadata.getColumnTypeName(i)), fields[i - 1].getCollationIndex()));
            }
            return new ResultMetadata(columns);
        }
        catch (RuntimeException | SQLException unsupportedMetadata) {
            return null;
        }
    }

    static boolean frozenResultsEqualUnderMySQLCollation(List<List<String>> leftRaw, List<List<String>> rightRaw, ResultMetadata leftMetadata, ResultMetadata rightMetadata, Kind kind, MySQLGlobalState state) {
        if (leftRaw == null || rightRaw == null || leftMetadata == null || rightMetadata == null || state == null || state.getConnection() == null || !MySQLSRSProResultComparator.metadataMatchesRows(leftMetadata, leftRaw) || !MySQLSRSProResultComparator.metadataMatchesRows(rightMetadata, rightRaw) || leftMetadata.columns.size() != rightMetadata.columns.size()) {
            return false;
        }
        HashMap<Integer, Collation> collations = new HashMap<Integer, Collation>();
        ArrayList<FrozenColumn> columns = new ArrayList<FrozenColumn>();
        boolean hasSemanticTextColumn = false;
        for (int i = 0; i < leftMetadata.columns.size(); ++i) {
            ColumnMetadata leftColumn = leftMetadata.columns.get(i);
            ColumnMetadata rightColumn = rightMetadata.columns.get(i);
            Collation collation = null;
            if ("MYSQL_TEXT".equals(leftColumn.typeFamily) && leftColumn.typeFamily.equals(rightColumn.typeFamily) && leftColumn.collationIndex > 0 && leftColumn.collationIndex == rightColumn.collationIndex) {
                collation = MySQLSRSProResultComparator.resolveCollation(leftColumn.collationIndex, collations, state);
                if (collation == null) {
                    return false;
                }
                hasSemanticTextColumn = true;
            }
            columns.add(new FrozenColumn(collation));
        }
        return hasSemanticTextColumn && MySQLSRSProResultComparator.compareFrozenTables(leftRaw, rightRaw, columns, kind, state);
    }

    private static String typeFamily(int jdbcType, String typeName) {
        String normalizedName;
        switch (normalizedName = typeName == null ? "" : typeName.toUpperCase(Locale.ROOT)) {
            case "CHAR": 
            case "VARCHAR": 
            case "LONGVARCHAR": 
            case "NCHAR": 
            case "NVARCHAR": 
            case "TINYTEXT": 
            case "TEXT": 
            case "MEDIUMTEXT": 
            case "LONGTEXT": {
                return "MYSQL_TEXT";
            }
        }
        return "EXACT:" + jdbcType + ":" + normalizedName;
    }

    private static boolean metadataMatchesRows(ResultMetadata metadata, List<List<String>> rows) {
        if (metadata.columns.isEmpty()) {
            return false;
        }
        return rows.stream().allMatch(row -> row != null && row.size() == metadata.columns.size());
    }

    private static boolean compareFrozenTables(List<List<String>> left, List<List<String>> right,
            List<FrozenColumn> columns, Kind kind, MySQLGlobalState state) {
        long id = TEMPORARY_TABLE_ID.incrementAndGet();
        String leftTable = "srs_frozen_left_" + id;
        String rightTable = "srs_frozen_right_" + id;
        try {
            createFrozenTable(leftTable, columns, state);
            createFrozenTable(rightTable, columns, state);
            insertFrozenRows(leftTable, left, columns, state);
            insertFrozenRows(rightTable, right, columns, state);
            String names = columnList(columns.size());
            String leftSource = kind == Kind.SET ? distinctSource(leftTable, names) : quote(leftTable);
            String rightSource = kind == Kind.SET ? distinctSource(rightTable, names) : quote(rightTable);
            String query = "SELECT 1 FROM (SELECT " + names + ", 1 AS srs_delta FROM " + leftSource
                    + " UNION ALL SELECT " + names + ", -1 AS srs_delta FROM " + rightSource
                    + ") AS srs_frozen_rows GROUP BY " + names + " HAVING SUM(srs_delta) <> 0 LIMIT 1";
            try (Statement statement = state.getConnection().createStatement();
                    ResultSet result = statement.executeQuery(query)) {
                return !result.next();
            }
        } catch (RuntimeException | SQLException unsupportedComparison) {
            return false;
        } finally {
            dropFrozenTable(leftTable, state);
            dropFrozenTable(rightTable, state);
        }
    }

    private static void createFrozenTable(String table, List<FrozenColumn> columns, MySQLGlobalState state) throws SQLException {
        StringBuilder definition = new StringBuilder("CREATE TEMPORARY TABLE ").append(MySQLSRSProResultComparator.quote(table)).append(" (");
        for (int i = 0; i < columns.size(); ++i) {
            if (i != 0) {
                definition.append(", ");
            }
            definition.append(MySQLSRSProResultComparator.column(i)).append(" ").append(columns.get(i).sqlType());
        }
        definition.append(") ENGINE=InnoDB");
        try (Statement statement = ((SQLConnection)state.getConnection()).createStatement();){
            statement.execute(definition.toString());
        }
    }

    private static void insertFrozenRows(String table, List<List<String>> rows, List<FrozenColumn> columns, MySQLGlobalState state) throws SQLException {
        if (rows.isEmpty()) {
            return;
        }
        String placeholders = String.join((CharSequence)", ", Collections.nCopies(columns.size(), "?"));
        String insert = "INSERT INTO " + MySQLSRSProResultComparator.quote(table) + " VALUES (" + placeholders + ")";
        try (PreparedStatement statement = (PreparedStatement)((SQLConnection)state.getConnection()).prepareStatement(insert);){
            for (List<String> row : rows) {
                for (int i = 0; i < columns.size(); ++i) {
                    String value = row.get(i);
                    if (value == null) {
                        statement.setNull(i + 1, columns.get(i).isText() ? -1 : -4);
                        continue;
                    }
                    if (columns.get(i).isText()) {
                        statement.setString(i + 1, value);
                        continue;
                    }
                    statement.setBytes(i + 1, value.getBytes(StandardCharsets.UTF_8));
                }
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private static String distinctSource(String table, String columns) {
        return "(SELECT DISTINCT " + columns + " FROM " + MySQLSRSProResultComparator.quote(table) + ") AS " + MySQLSRSProResultComparator.quote(table + "_distinct");
    }

    private static String columnList(int count) {
        ArrayList<String> columns = new ArrayList<String>();
        for (int i = 0; i < count; ++i) {
            columns.add(MySQLSRSProResultComparator.column(i));
        }
        return String.join((CharSequence)", ", columns);
    }

    private static String column(int index) {
        return MySQLSRSProResultComparator.quote("srs_c" + index);
    }

    private static String quote(String identifier) {
        return "`" + identifier.replace("`", "``") + "`";
    }

    private static void dropFrozenTable(String table, MySQLGlobalState state) {
        try (Statement statement = ((SQLConnection)state.getConnection()).createStatement();){
            statement.execute("DROP TEMPORARY TABLE IF EXISTS " + MySQLSRSProResultComparator.quote(table));
        }
        catch (RuntimeException | SQLException exception) {
            // empty catch block
        }
    }

    private static Collation resolveCollation(int index, Map<Integer, Collation> cache, MySQLGlobalState state) {
        if (cache.containsKey(index)) {
            return cache.get(index);
        }
        Collation resolved = null;
        String query = "SELECT COLLATION_NAME, CHARACTER_SET_NAME FROM information_schema.COLLATIONS WHERE ID = " + index;
        try (Statement statement = ((SQLConnection)state.getConnection()).createStatement();
             ResultSet result = statement.executeQuery(query);){
            if (result.next()) {
                String name = result.getString(1);
                String characterSet = result.getString(2);
                if (MySQLSRSProResultComparator.isSafeIdentifier(name) && MySQLSRSProResultComparator.isSafeIdentifier(characterSet) && !result.next()) {
                    resolved = new Collation(name, characterSet);
                }
            }
        }
        catch (RuntimeException | SQLException exception) {
            // empty catch block
        }
        cache.put(index, resolved);
        return resolved;
    }

    private static boolean isSafeIdentifier(String value) {
        return value != null && value.matches("[A-Za-z0-9_]+");
    }

    private static final class FrozenColumn {
        private final Collation collation;

        private FrozenColumn(Collation collation) {
            this.collation = collation;
        }

        private boolean isText() {
            return this.collation != null;
        }

        private String sqlType() {
            if (!this.isText()) {
                return "LONGBLOB";
            }
            return "LONGTEXT CHARACTER SET " + this.collation.characterSet + " COLLATE " + this.collation.name;
        }
    }

    private static final class Collation {
        private final String name;
        private final String characterSet;

        private Collation(String name, String characterSet) {
            this.name = name;
            this.characterSet = characterSet;
        }
    }

    private static final class ColumnMetadata {
        private final String typeFamily;
        private final int collationIndex;

        private ColumnMetadata(String typeFamily, int collationIndex) {
            this.typeFamily = typeFamily;
            this.collationIndex = collationIndex;
        }
    }

    static final class ResultMetadata {
        private final List<ColumnMetadata> columns;

        ResultMetadata(List<ColumnMetadata> columns) {
            this.columns = new ArrayList<ColumnMetadata>(columns);
        }
    }

    static enum Kind {
        BAG,
        SET;

    }
}

