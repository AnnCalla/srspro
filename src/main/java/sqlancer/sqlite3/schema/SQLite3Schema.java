/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.schema;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.SQLConnection;
import sqlancer.common.schema.AbstractRelationalTable;
import sqlancer.common.schema.AbstractRowValue;
import sqlancer.common.schema.AbstractSchema;
import sqlancer.common.schema.AbstractTableColumn;
import sqlancer.common.schema.AbstractTables;
import sqlancer.common.schema.TableIndex;
import sqlancer.sqlite3.SQLite3GlobalState;
import sqlancer.sqlite3.ast.SQLite3Constant;
import sqlancer.sqlite3.schema.SQLite3DataType;

public class SQLite3Schema
extends AbstractSchema<SQLite3GlobalState, SQLite3Schema.SQLite3Table> {
    public static final List<String> ROWID_STRINGS = Collections.unmodifiableList(Arrays.asList("rowid", "_rowid_", "oid"));
    private final List<String> indexNames;

    public List<String> getIndexNames() {
        return this.indexNames;
    }

    public String getRandomIndexOrBailout() {
        if (this.indexNames.isEmpty()) {
            throw new IgnoreMeException();
        }
        return Randomly.fromList(this.indexNames);
    }

    public static SQLite3Constant getConstant(ResultSet randomRowValues, int columnIndex, SQLite3DataType valueType) throws SQLException, AssertionError {
        SQLite3Constant constant;
        switch (valueType) {
            case INT: {
                Long value = randomRowValues.getLong(columnIndex);
                constant = SQLite3Constant.createIntConstant(value);
                break;
            }
            case REAL: {
                Double value = randomRowValues.getDouble(columnIndex);
                if (!Double.isFinite(value)) {
                    throw new IgnoreMeException();
                }
                constant = SQLite3Constant.createRealConstant(value);
                break;
            }
            case TEXT: 
            case NONE: {
                String value = randomRowValues.getString(columnIndex);
                constant = SQLite3Constant.createTextConstant(value);
                break;
            }
            case BINARY: {
                byte[] value = randomRowValues.getBytes(columnIndex);
                constant = SQLite3Constant.createBinaryConstant(value);
                if (value.length != 0) break;
                throw new IgnoreMeException();
            }
            case NULL: {
                return SQLite3Constant.createNullConstant();
            }
            default: {
                throw new AssertionError((Object)valueType);
            }
        }
        return constant;
    }

    public SQLite3Schema(List<SQLite3Table> databaseTables, List<String> indexNames) {
        super(databaseTables);
        this.indexNames = indexNames;
    }

    @Override
    public String toString() {
        StringBuffer sb = new StringBuffer();
        for (SQLite3Table t : this.getDatabaseTables()) {
            sb.append(t);
            sb.append("\n");
        }
        return sb.toString();
    }

    public static SQLite3Schema fromConnection(SQLite3GlobalState globalState) throws SQLException {
        ArrayList<SQLite3Table> databaseTables = new ArrayList<SQLite3Table>();
        ArrayList<String> indexNames = new ArrayList<String>();
        SQLConnection con = (SQLConnection)globalState.getConnection();
        try (Statement s = con.createStatement();){
            ResultSet rs2;
            try {
                rs2 = s.executeQuery("SELECT name, type as category, sql FROM sqlite_master UNION SELECT name, 'temp_table' as category, sql FROM sqlite_temp_master WHERE type='table' UNION SELECT name, 'view' as category, sql FROM sqlite_temp_master WHERE type='view' GROUP BY name;");
                try {
                    while (rs2.next()) {
                        String sqlString;
                        String tableName = rs2.getString("name");
                        String tableType = rs2.getString("category");
                        if (databaseTables.stream().anyMatch(t -> t.getName().contentEquals(tableName))) continue;
                        String string = sqlString = rs2.getString("sql") == null ? "" : rs2.getString("sql").toLowerCase();
                        if (tableName.startsWith("sqlite_") || tableType.equals("index") || tableType.equals("trigger") || tableName.endsWith("_idx") || tableName.endsWith("_docsize") || tableName.endsWith("_content") || tableName.endsWith("_data") || tableName.endsWith("_config") || tableName.endsWith("_segdir") || tableName.endsWith("_stat") || tableName.endsWith("_segments") || tableName.contains("_")) continue;
                        boolean isReadOnly = sqlString.contains("using dbstat") ? true : sqlString.contains("content=''");
                        boolean withoutRowid = sqlString.contains("without rowid");
                        boolean isView = tableType.contentEquals("view");
                        boolean isVirtual = sqlString.contains("virtual");
                        boolean isDbStatsTable = sqlString.contains("using dbstat");
                        List<SQLite3Column> databaseColumns = SQLite3Schema.getTableColumns(con, tableName, sqlString, isView, isDbStatsTable);
                        SQLite3Table t2 = new SQLite3Table(tableName, databaseColumns, tableType.contentEquals("temp_table") ? SQLite3Table.TableKind.TEMP : SQLite3Table.TableKind.MAIN, withoutRowid, isView, isVirtual, isReadOnly);
                        if (SQLite3Schema.isRowIdTable(withoutRowid, isView, isVirtual)) {
                            String rowId = Randomly.fromList(ROWID_STRINGS);
                            SQLite3Column rowid = new SQLite3Column(rowId, SQLite3DataType.INT, true, null, true);
                            t2.addRowid(rowid);
                            rowid.setTable(t2);
                        }
                        for (SQLite3Column c : databaseColumns) {
                            c.setTable(t2);
                        }
                        databaseTables.add(t2);
                    }
                }
                finally {
                    if (rs2 != null) {
                        rs2.close();
                    }
                }
            }
            catch (SQLException ignored) {
                // empty catch block
            }
            try {
                rs2 = s.executeQuery("SELECT name FROM SQLite_master WHERE type = 'index' UNION SELECT name FROM sqlite_temp_master WHERE type='index'");
                try {
                    while (rs2.next()) {
                        String name = rs2.getString(1);
                        if (name.contains("_autoindex")) continue;
                        indexNames.add(name);
                    }
                }
                finally {
                    if (rs2 != null) {
                        rs2.close();
                    }
                }
            }
            catch (SQLException e) {
                if (!e.getMessage().contains("The database file is locked")) {
                    throw new AssertionError((Object)e);
                }
            }
        }
        return new SQLite3Schema(databaseTables, indexNames);
    }

    private static boolean isRowIdTable(boolean withoutRowid, boolean isView, boolean isVirtual) {
        return !isView && !isVirtual && !withoutRowid;
    }

    private static List<SQLite3Column> getTableColumns(SQLConnection con, String tableName, String sql, boolean isView, boolean isDbStatsTable) throws SQLException {
        ArrayList<SQLite3Column> databaseColumns = new ArrayList<SQLite3Column>();
        try (Statement s2 = con.createStatement();){
            String tableInfoStr = String.format("PRAGMA table_xinfo(%s)", tableName);
            try (ResultSet columnRs = s2.executeQuery(tableInfoStr);){
                String[] columnCreates = sql.split(",");
                int columnCreateIndex = 0;
                while (columnRs.next()) {
                    SQLite3Column.SQLite3CollateSequence collate;
                    String columnName = columnRs.getString("name");
                    if (columnName.contentEquals("docid") || columnName.contentEquals("rank") || columnName.contentEquals(tableName) || columnName.contentEquals("__langid") || isDbStatsTable && columnName.contentEquals("aggregate")) continue;
                    String columnTypeString = columnRs.getString("type");
                    boolean isPrimaryKey = columnRs.getBoolean("pk");
                    SQLite3DataType columnType = SQLite3Schema.getColumnType(columnTypeString);
                    if (!isDbStatsTable) {
                        String columnSql = columnCreates[columnCreateIndex++];
                        collate = SQLite3Schema.getCollate(columnSql, isView);
                    } else {
                        collate = SQLite3Column.SQLite3CollateSequence.BINARY;
                    }
                    databaseColumns.add(new SQLite3Column(columnName, columnType, columnTypeString.contentEquals("INTEGER"), isPrimaryKey, collate));
                }
            }
        }
        catch (SQLException sQLException) {
            // empty catch block
        }
        if (databaseColumns.isEmpty()) {
            throw new IgnoreMeException();
        }
        assert (!databaseColumns.isEmpty()) : tableName;
        return databaseColumns;
    }

    private static SQLite3Column.SQLite3CollateSequence getCollate(String sql, boolean isView) {
        SQLite3Column.SQLite3CollateSequence collate = isView ? SQLite3Column.SQLite3CollateSequence.BINARY : (sql.contains("collate binary") ? SQLite3Column.SQLite3CollateSequence.BINARY : (sql.contains("collate rtrim") ? SQLite3Column.SQLite3CollateSequence.RTRIM : (sql.contains("collate nocase") ? SQLite3Column.SQLite3CollateSequence.NOCASE : SQLite3Column.SQLite3CollateSequence.BINARY)));
        return collate;
    }

    public static SQLite3DataType getColumnType(String columnTypeString) {
        SQLite3DataType columnType;
        String trimmedTypeString;
        switch (trimmedTypeString = columnTypeString.toUpperCase().replace(" GENERATED ALWAYS", "")) {
            case "TEXT": {
                columnType = SQLite3DataType.TEXT;
                break;
            }
            case "INTEGER": {
                columnType = SQLite3DataType.INT;
                break;
            }
            case "INT": 
            case "BOOLEAN": {
                columnType = SQLite3DataType.INT;
                break;
            }
            case "": {
                columnType = SQLite3DataType.NONE;
                break;
            }
            case "BLOB": {
                columnType = SQLite3DataType.BINARY;
                break;
            }
            case "REAL": 
            case "NUM": {
                columnType = SQLite3DataType.REAL;
                break;
            }
            case "NULL": {
                columnType = SQLite3DataType.NULL;
                break;
            }
            default: {
                throw new AssertionError((Object)trimmedTypeString);
            }
        }
        return columnType;
    }

    public SQLite3Table getRandomVirtualTable() {
        return this.getRandomTable(p -> p.isVirtual);
    }

    public SQLite3Tables getTables() {
        return new SQLite3Tables(this.getDatabaseTables());
    }

    public SQLite3Tables getRandomTableNonEmptyTables() {
        if (this.getDatabaseTables().isEmpty()) {
            throw new IgnoreMeException();
        }
        return new SQLite3Tables(Randomly.nonEmptySubset(this.getDatabaseTables()));
    }

    public SQLite3Table getRandomTableNoViewNoVirtualTable() {
        return Randomly.fromList(this.getDatabaseTablesWithoutViewsWithoutVirtualTables());
    }

    public List<SQLite3Table> getDatabaseTablesWithoutViewsWithoutVirtualTables() {
        return this.getDatabaseTables().stream().filter(t -> !t.isView() && !t.isVirtual).collect(Collectors.toList());
    }

    public String getFreeVirtualTableName() {
        String tableName;
        int i = 0;
        if (Randomly.getBooleanWithRatherLowProbability()) {
            i = (int)Randomly.getNotCachedInteger(0, 100);
        }
        do {
            tableName = String.format("vt%d", i++);
            String candidateName = tableName;
            if (this.getDatabaseTables().stream().noneMatch(t -> t.getName().equalsIgnoreCase(candidateName))) {
                break;
            }
        } while (true);
        return tableName;
    }

    public String getFreeRtreeTableName() {
        String tableName;
        int i = 0;
        if (Randomly.getBooleanWithRatherLowProbability()) {
            i = (int)Randomly.getNotCachedInteger(0, 100);
        }
        do {
            tableName = String.format("rt%d", i++);
            String candidateName = tableName;
            if (this.getDatabaseTables().stream().noneMatch(t -> t.getName().equalsIgnoreCase(candidateName))) {
                break;
            }
        } while (true);
        return tableName;
    }

    public static class SQLite3RowValue
    extends AbstractRowValue<SQLite3Tables, SQLite3Column, SQLite3Constant> {
        SQLite3RowValue(SQLite3Tables tables, Map<SQLite3Column, SQLite3Constant> values) {
            super(tables, values);
        }
    }

    public static class SQLite3Table
    extends AbstractRelationalTable<SQLite3Column, TableIndex, SQLite3GlobalState> {
        private final TableKind tableType;
        private SQLite3Column rowid;
        private final boolean withoutRowid;
        private final boolean isVirtual;
        private final boolean isReadOnly;

        public SQLite3Table(String tableName, List<SQLite3Column> columns, TableKind tableType, boolean withoutRowid, boolean isView, boolean isVirtual, boolean isReadOnly) {
            super(tableName, columns, Collections.emptyList(), isView);
            this.tableType = tableType;
            this.withoutRowid = withoutRowid;
            this.isVirtual = isVirtual;
            this.isReadOnly = isReadOnly;
        }

        public boolean hasWithoutRowid() {
            return this.withoutRowid;
        }

        public void addRowid(SQLite3Column rowid) {
            this.rowid = rowid;
        }

        public SQLite3Column getRowid() {
            return this.rowid;
        }

        public TableKind getTableType() {
            return this.tableType;
        }

        public boolean isVirtual() {
            return this.isVirtual;
        }

        public boolean isSystemTable() {
            return this.getName().startsWith("sqlit");
        }

        public boolean isTemp() {
            return this.tableType == TableKind.TEMP;
        }

        public boolean isReadOnly() {
            return this.isReadOnly;
        }

        public static enum TableKind {
            MAIN,
            TEMP;

        }
    }

    public static class SQLite3Tables
    extends AbstractTables<SQLite3Table, SQLite3Column> {
        public SQLite3Tables(List<SQLite3Table> tables) {
            super(tables);
        }

        public SQLite3RowValue getRandomRowValue(SQLConnection con) throws SQLException {
            String randomRow = String.format("SELECT %s, %s FROM %s ORDER BY RANDOM() LIMIT 1", this.columnNamesAsString(c -> ((SQLite3Table)c.getTable()).getName() + "." + c.getName() + " AS " + ((SQLite3Table)c.getTable()).getName() + c.getName()), this.columnNamesAsString(c -> "typeof(" + ((SQLite3Table)c.getTable()).getName() + "." + c.getName() + ")"), this.tableNamesAsString());
            HashMap<SQLite3Column, SQLite3Constant> values = new HashMap<SQLite3Column, SQLite3Constant>();
            try (Statement s = con.createStatement();){
                ResultSet randomRowValues;
                try {
                    randomRowValues = s.executeQuery(randomRow);
                }
                catch (SQLException e) {
                    throw new IgnoreMeException();
                }
                if (!randomRowValues.next()) {
                    throw new IgnoreMeException();
                }
                for (int i = 0; i < this.getColumns().size(); ++i) {
                    SQLite3Column column = (SQLite3Column)this.getColumns().get(i);
                    int columnIndex = randomRowValues.findColumn(((SQLite3Table)column.getTable()).getName() + column.getName());
                    assert (columnIndex == i + 1);
                    String typeString = randomRowValues.getString(columnIndex + this.getColumns().size());
                    SQLite3DataType valueType = SQLite3Schema.getColumnType(typeString);
                    SQLite3Constant constant = SQLite3Schema.getConstant(randomRowValues, columnIndex, valueType);
                    values.put(column, constant);
                }
                assert (!randomRowValues.next());
                SQLite3RowValue sQLite3RowValue = new SQLite3RowValue(this, (Map<SQLite3Column, SQLite3Constant>)values);
                return sQLite3RowValue;
            }
        }
    }

    public static class SQLite3Column
    extends AbstractTableColumn<SQLite3Table, SQLite3DataType> {
        private final boolean isInteger;
        private final SQLite3CollateSequence collate;
        boolean generated;
        private final boolean isPrimaryKey;

        public SQLite3Column(String name, SQLite3DataType columnType, boolean isInteger, boolean isPrimaryKey, SQLite3CollateSequence collate) {
            super(name, null, columnType);
            this.isInteger = isInteger;
            this.isPrimaryKey = isPrimaryKey;
            this.collate = collate;
            this.generated = false;
            assert (!isInteger || columnType == SQLite3DataType.INT);
        }

        public SQLite3Column(String rowId, SQLite3DataType columnType, boolean isInteger, SQLite3CollateSequence collate, boolean generated) {
            this(rowId, columnType, isInteger, generated, collate);
            this.generated = generated;
        }

        public boolean isPrimaryKey() {
            return this.isPrimaryKey;
        }

        public boolean isOnlyPrimaryKey() {
            return this.isPrimaryKey && ((SQLite3Table)this.getTable()).getColumns().stream().filter(c -> c.isPrimaryKey()).count() == 1L;
        }

        public boolean isIntegerPrimaryKey() {
            return this.isInteger && this.isOnlyPrimaryKey() && !((SQLite3Table)this.getTable()).hasWithoutRowid();
        }

        public SQLite3CollateSequence getCollateSequence() {
            return this.collate;
        }

        public boolean isGenerated() {
            return this.generated;
        }

        public static SQLite3Column createDummy(String name) {
            return new SQLite3Column(name, SQLite3DataType.INT, false, false, null);
        }

        public static enum SQLite3CollateSequence {
            NOCASE,
            RTRIM,
            BINARY;


            public static SQLite3CollateSequence random() {
                return Randomly.fromOptions(SQLite3CollateSequence.values());
            }
        }
    }
}

