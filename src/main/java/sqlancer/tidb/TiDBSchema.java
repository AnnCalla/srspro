/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import sqlancer.Randomly;
import sqlancer.SQLConnection;
import sqlancer.common.schema.AbstractRelationalTable;
import sqlancer.common.schema.AbstractSchema;
import sqlancer.common.schema.AbstractTableColumn;
import sqlancer.common.schema.AbstractTables;
import sqlancer.common.schema.TableIndex;
import sqlancer.tidb.TiDBProvider;

public class TiDBSchema
extends AbstractSchema<TiDBProvider.TiDBGlobalState, TiDBSchema.TiDBTable> {
    public TiDBSchema(List<TiDBTable> databaseTables) {
        super(databaseTables);
    }

    public TiDBTables getRandomTableNonEmptyTables() {
        return new TiDBTables(Randomly.nonEmptySubset(this.getDatabaseTables()));
    }

    public TiDBTables getRandomTableNonEmptyTables(int nr) {
        return new TiDBTables(Randomly.nonEmptySubset(this.getDatabaseTables(), nr));
    }

    public int getIndexCount() {
        int count = 0;
        for (TiDBTable table : this.getDatabaseTables()) {
            count += table.getIndexes().size();
        }
        return count;
    }

    private static TiDBCompositeDataType getColumnType(String typeString) {
        TiDBDataType primitiveType;
        String trimmedStringType = typeString.replace(" zerofill", "").replace(" unsigned", "");
        if (trimmedStringType.contains("decimal")) {
            return new TiDBCompositeDataType(TiDBDataType.DECIMAL);
        }
        if (trimmedStringType.startsWith("var_string") || trimmedStringType.contains("binary") || trimmedStringType.startsWith("varchar")) {
            return new TiDBCompositeDataType(TiDBDataType.TEXT);
        }
        if (trimmedStringType.startsWith("char")) {
            return new TiDBCompositeDataType(TiDBDataType.CHAR);
        }
        int size = -1;
        if (trimmedStringType.startsWith("bigint")) {
            primitiveType = TiDBDataType.INT;
            size = 8;
        } else {
            switch (trimmedStringType) {
                case "text": 
                case "mediumtext": 
                case "longtext": 
                case "tinytext": {
                    primitiveType = TiDBDataType.TEXT;
                    break;
                }
                case "float": {
                    size = 4;
                    primitiveType = TiDBDataType.FLOATING;
                    break;
                }
                case "double": 
                case "double(8,6)": 
                case "double(23,16)": {
                    size = 8;
                    primitiveType = TiDBDataType.FLOATING;
                    break;
                }
                case "int": {
                    primitiveType = TiDBDataType.INT;
                    size = 4;
                    break;
                }
                case "smallint": {
                    primitiveType = TiDBDataType.INT;
                    size = 2;
                    break;
                }
                case "tinyint": {
                    primitiveType = TiDBDataType.INT;
                    size = 1;
                    break;
                }
                case "tinyint(1)": {
                    primitiveType = TiDBDataType.BOOL;
                    size = 1;
                    break;
                }
                case "null": {
                    primitiveType = TiDBDataType.INT;
                    size = 1;
                    break;
                }
                case "tinyint(3)": 
                case "tinyint(4)": {
                    primitiveType = TiDBDataType.INT;
                    size = 1;
                    break;
                }
                case "smallint(5)": 
                case "smallint(6)": {
                    primitiveType = TiDBDataType.INT;
                    size = 2;
                    break;
                }
                case "int(10)": 
                case "int(11)": {
                    primitiveType = TiDBDataType.INT;
                    size = 4;
                    break;
                }
                case "blob": 
                case "longblob": 
                case "tinyblob": {
                    primitiveType = TiDBDataType.BLOB;
                    break;
                }
                case "date": 
                case "datetime": 
                case "datetime(6)": 
                case "timestamp": 
                case "time": 
                case "year": {
                    primitiveType = TiDBDataType.NUMERIC;
                    break;
                }
                default: {
                    throw new AssertionError((Object)trimmedStringType);
                }
            }
        }
        return new TiDBCompositeDataType(primitiveType, size);
    }

    public static TiDBSchema fromConnection(SQLConnection con, String databaseName) throws SQLException {
        ArrayList<TiDBTable> databaseTables = new ArrayList<TiDBTable>();
        List<String> tableNames = TiDBSchema.getTableNames(con);
        for (String tableName : tableNames) {
            List<TiDBColumn> databaseColumns = TiDBSchema.getTableColumns(con, tableName);
            if (databaseColumns.isEmpty()) continue;
            List<TableIndex> indexes = TiDBSchema.getIndexes(con, tableName);
            boolean isView = tableName.startsWith("v");
            boolean isPartitioned = TiDBSchema.isPartitioned(con, tableName);
            TiDBTable t = new TiDBTable(tableName, databaseColumns, indexes, isView, isPartitioned);
            for (TiDBColumn c : databaseColumns) {
                c.setTable(t);
            }
            databaseTables.add(t);
        }
        return new TiDBSchema((List<TiDBTable>)databaseTables);
    }

    private static boolean isPartitioned(SQLConnection con, String tableName) throws SQLException {
        String escapedTableName = tableName.replace("'", "''");
        String query = "SELECT 1 FROM information_schema.PARTITIONS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = '" + escapedTableName + "' AND PARTITION_NAME IS NOT NULL LIMIT 1";
        try (Statement statement = con.createStatement();){
            boolean bl;
            block12: {
                ResultSet resultSet = statement.executeQuery(query);
                try {
                    bl = resultSet.next();
                    if (resultSet == null) break block12;
                }
                catch (Throwable throwable) {
                    if (resultSet != null) {
                        try {
                            resultSet.close();
                        }
                        catch (Throwable throwable2) {
                            throwable.addSuppressed(throwable2);
                        }
                    }
                    throw throwable;
                }
                resultSet.close();
            }
            return bl;
        }
    }

    private static List<String> getTableNames(SQLConnection con) throws SQLException {
        ArrayList<String> tableNames = new ArrayList<String>();
        try (Statement s = con.createStatement();){
            ResultSet tableRs = s.executeQuery("SHOW TABLES");
            while (tableRs.next()) {
                String tableName = tableRs.getString(1);
                tableNames.add(tableName);
            }
        }
        return tableNames;
    }

    private static List<TableIndex> getIndexes(SQLConnection con, String tableName) throws SQLException {
        ArrayList<TableIndex> indexes = new ArrayList<TableIndex>();
        try (Statement s = con.createStatement();
             ResultSet rs = s.executeQuery(String.format("SHOW INDEX FROM %s", tableName));){
            while (rs.next()) {
                String indexName = rs.getString("Key_name");
                indexes.add(TableIndex.create(indexName));
            }
        }
        return indexes;
    }

    private static List<TiDBColumn> getTableColumns(SQLConnection con, String tableName) throws SQLException {
        ArrayList<TiDBColumn> columns = new ArrayList<TiDBColumn>();
        try (Statement s = con.createStatement();
             ResultSet rs = s.executeQuery("SHOW COLUMNS FROM " + tableName);){
            while (rs.next()) {
                String columnName = rs.getString("Field");
                String dataType = rs.getString("Type");
                boolean isNullable = rs.getString("Null").contentEquals("YES");
                boolean isPrimaryKey = rs.getString("Key").contains("PRI");
                boolean hasDefault = rs.getString("Default") != null;
                TiDBColumn c = new TiDBColumn(columnName, TiDBSchema.getColumnType(dataType), isPrimaryKey, isNullable, hasDefault);
                columns.add(c);
            }
        }
        catch (SQLException sQLException) {
            // empty catch block
        }
        return columns;
    }

    public static class TiDBTable
    extends AbstractRelationalTable<TiDBColumn, TableIndex, TiDBProvider.TiDBGlobalState> {
        private final boolean partitioned;

        public TiDBTable(String tableName, List<TiDBColumn> columns, List<TableIndex> indexes, boolean isView, boolean partitioned) {
            super(tableName, columns, indexes, isView);
            this.partitioned = partitioned;
        }

        public boolean hasPrimaryKey() {
            return this.getColumns().stream().anyMatch(c -> c.isPrimaryKey());
        }

        public boolean isPartitioned() {
            return this.partitioned;
        }
    }

    public static class TiDBTables
    extends AbstractTables<TiDBTable, TiDBColumn> {
        public TiDBTables(List<TiDBTable> tables) {
            super(tables);
        }
    }

    public static class TiDBColumn
    extends AbstractTableColumn<TiDBTable, TiDBCompositeDataType> {
        private final boolean isPrimaryKey;
        private final boolean isNullable;
        private final boolean hasDefault;

        public TiDBColumn(String name, TiDBCompositeDataType columnType, boolean isPrimaryKey, boolean isNullable, boolean hasDefault) {
            super(name, null, columnType);
            this.isPrimaryKey = isPrimaryKey;
            this.isNullable = isNullable;
            this.hasDefault = hasDefault;
        }

        public boolean isPrimaryKey() {
            return this.isPrimaryKey;
        }

        public boolean isNullable() {
            return this.isNullable;
        }

        public boolean hasDefault() {
            return this.hasDefault;
        }
    }

    public static class TiDBCompositeDataType {
        private final TiDBDataType dataType;
        private final int size;

        public TiDBCompositeDataType(TiDBDataType dataType) {
            this.dataType = dataType;
            this.size = -1;
        }

        public TiDBCompositeDataType(TiDBDataType dataType, int size) {
            this.dataType = dataType;
            this.size = size;
        }

        public TiDBDataType getPrimitiveDataType() {
            return this.dataType;
        }

        public int getSize() {
            if (this.size == -1) {
                throw new AssertionError(this);
            }
            return this.size;
        }

        public static TiDBCompositeDataType getInt(int size) {
            return new TiDBCompositeDataType(TiDBDataType.INT, size);
        }

        public static TiDBCompositeDataType getRandom() {
            TiDBDataType primitiveType = TiDBDataType.getRandom();
            int size = -1;
            switch (primitiveType) {
                case INT: {
                    size = Randomly.fromOptions(1, 2, 4, 8);
                    break;
                }
                case FLOATING: {
                    size = Randomly.fromOptions(4, 8);
                    break;
                }
            }
            return new TiDBCompositeDataType(primitiveType, size);
        }

        public String toString() {
            switch (this.getPrimitiveDataType()) {
                case INT: {
                    switch (this.size) {
                        case 1: {
                            return "TINYINT";
                        }
                        case 2: {
                            return "SMALLINT";
                        }
                        case 3: {
                            return "MEDIUMINT";
                        }
                        case 4: {
                            return "INTEGER";
                        }
                        case 8: {
                            return "BIGINT";
                        }
                    }
                    throw new AssertionError(this.size);
                }
                case FLOATING: {
                    switch (this.size) {
                        case 4: {
                            return "FLOAT";
                        }
                        case 8: {
                            return "DOUBLE";
                        }
                    }
                    throw new AssertionError(this.size);
                }
            }
            return this.getPrimitiveDataType().toString();
        }
    }

    public static enum TiDBDataType {
        INT,
        TEXT,
        BOOL,
        FLOATING,
        CHAR,
        DECIMAL,
        NUMERIC,
        BLOB;

        private final boolean isPrimitive;

        private TiDBDataType() {
            this.isPrimitive = true;
        }

        private TiDBDataType(boolean isPrimitive) {
            this.isPrimitive = isPrimitive;
        }

        public static TiDBDataType getRandom() {
            return Randomly.fromOptions(TiDBDataType.values());
        }

        public boolean isPrimitive() {
            return this.isPrimitive;
        }

        public boolean isNumeric() {
            switch (this) {
                case INT: 
                case DECIMAL: 
                case FLOATING: 
                case BOOL: 
                case NUMERIC: {
                    return true;
                }
                case CHAR: 
                case TEXT: 
                case BLOB: {
                    return false;
                }
            }
            throw new AssertionError((Object)this);
        }

        public boolean canHaveDefault() {
            switch (this) {
                case INT: 
                case DECIMAL: 
                case FLOATING: 
                case BOOL: 
                case CHAR: {
                    return true;
                }
                case NUMERIC: 
                case TEXT: 
                case BLOB: {
                    return false;
                }
            }
            throw new AssertionError((Object)this);
        }
    }
}

