/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.duckdb;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.SQLConnection;
import sqlancer.common.DBMSCommon;
import sqlancer.common.schema.AbstractRelationalTable;
import sqlancer.common.schema.AbstractSchema;
import sqlancer.common.schema.AbstractTableColumn;
import sqlancer.common.schema.AbstractTables;
import sqlancer.common.schema.TableIndex;
import sqlancer.duckdb.DuckDBProvider;

public class DuckDBSchema
extends AbstractSchema<DuckDBProvider.DuckDBGlobalState, DuckDBSchema.DuckDBTable> {
    public DuckDBSchema(List<DuckDBTable> databaseTables) {
        super(databaseTables);
    }

    public DuckDBTables getRandomTableNonEmptyTables() {
        return new DuckDBTables(Randomly.nonEmptySubset(this.getDatabaseTables()));
    }

    public DuckDBTables getRandomTableNonEmptyTables(int nr) {
        return new DuckDBTables(Randomly.nonEmptySubset(this.getDatabaseTables(), nr));
    }

    private static DuckDBCompositeDataType getColumnType(String typeString) {
        DuckDBDataType primitiveType;
        int size = -1;
        if (typeString.startsWith("DECIMAL")) {
            return new DuckDBCompositeDataType(DuckDBDataType.FLOAT, 8);
        }
        switch (typeString) {
            case "INTEGER": {
                primitiveType = DuckDBDataType.INT;
                size = 4;
                break;
            }
            case "SMALLINT": {
                primitiveType = DuckDBDataType.INT;
                size = 2;
                break;
            }
            case "BIGINT": 
            case "HUGEINT": {
                primitiveType = DuckDBDataType.INT;
                size = 8;
                break;
            }
            case "TINYINT": {
                primitiveType = DuckDBDataType.INT;
                size = 1;
                break;
            }
            case "VARCHAR": {
                primitiveType = DuckDBDataType.VARCHAR;
                break;
            }
            case "FLOAT": {
                primitiveType = DuckDBDataType.FLOAT;
                size = 4;
                break;
            }
            case "DOUBLE": {
                primitiveType = DuckDBDataType.FLOAT;
                size = 8;
                break;
            }
            case "BOOLEAN": {
                primitiveType = DuckDBDataType.BOOLEAN;
                break;
            }
            case "DATE": {
                primitiveType = DuckDBDataType.DATE;
                break;
            }
            case "TIMESTAMP": {
                primitiveType = DuckDBDataType.TIMESTAMP;
                break;
            }
            case "NULL": {
                primitiveType = DuckDBDataType.NULL;
                break;
            }
            case "INTERVAL": {
                throw new IgnoreMeException();
            }
            default: {
                throw new AssertionError((Object)typeString);
            }
        }
        return new DuckDBCompositeDataType(primitiveType, size);
    }

    public static DuckDBSchema fromConnection(SQLConnection con, String databaseName) throws SQLException {
        ArrayList<DuckDBTable> databaseTables = new ArrayList<DuckDBTable>();
        List<String> tableNames = DuckDBSchema.getTableNames(con);
        for (String tableName : tableNames) {
            if (DBMSCommon.matchesIndexName(tableName)) continue;
            List<DuckDBColumn> databaseColumns = DuckDBSchema.getTableColumns(con, tableName);
            boolean isView = tableName.startsWith("v");
            DuckDBTable t = new DuckDBTable(tableName, databaseColumns, isView);
            for (DuckDBColumn c : databaseColumns) {
                c.setTable(t);
            }
            databaseTables.add(t);
        }
        return new DuckDBSchema((List<DuckDBTable>)databaseTables);
    }

    private static List<String> getTableNames(SQLConnection con) throws SQLException {
        ArrayList<String> tableNames = new ArrayList<String>();
        try (Statement s = con.createStatement();
             ResultSet rs = s.executeQuery("SELECT * FROM sqlite_master WHERE type='table' or type='view'");){
            while (rs.next()) {
                tableNames.add(rs.getString("name"));
            }
        }
        return tableNames;
    }

    private static List<DuckDBColumn> getTableColumns(SQLConnection con, String tableName) throws SQLException {
        ArrayList<DuckDBColumn> columns = new ArrayList<DuckDBColumn>();
        try (Statement s = con.createStatement();
             ResultSet rs = s.executeQuery(String.format("SELECT * FROM pragma_table_info('%s');", tableName));){
            while (rs.next()) {
                String columnName = rs.getString("name");
                String dataType = rs.getString("type");
                boolean isNullable = rs.getString("notnull").contentEquals("false");
                boolean isPrimaryKey = rs.getString("pk").contains("true");
                DuckDBColumn c2 = new DuckDBColumn(columnName, DuckDBSchema.getColumnType(dataType), isPrimaryKey, isNullable);
                columns.add(c2);
            }
        }
        if (columns.stream().noneMatch(c -> c.isPrimaryKey())) {
            columns.add(new DuckDBColumn("rowid", new DuckDBCompositeDataType(DuckDBDataType.INT, 4), false, false));
        }
        return columns;
    }

    public static class DuckDBTable
    extends AbstractRelationalTable<DuckDBColumn, TableIndex, DuckDBProvider.DuckDBGlobalState> {
        public DuckDBTable(String tableName, List<DuckDBColumn> columns, boolean isView) {
            super(tableName, columns, Collections.emptyList(), isView);
        }
    }

    public static class DuckDBTables
    extends AbstractTables<DuckDBTable, DuckDBColumn> {
        public DuckDBTables(List<DuckDBTable> tables) {
            super(tables);
        }
    }

    public static class DuckDBColumn
    extends AbstractTableColumn<DuckDBTable, DuckDBCompositeDataType> {
        private final boolean isPrimaryKey;
        private final boolean isNullable;

        public DuckDBColumn(String name, DuckDBCompositeDataType columnType, boolean isPrimaryKey, boolean isNullable) {
            super(name, null, columnType);
            this.isPrimaryKey = isPrimaryKey;
            this.isNullable = isNullable;
        }

        public boolean isPrimaryKey() {
            return this.isPrimaryKey;
        }

        public boolean isNullable() {
            return this.isNullable;
        }
    }

    public static class DuckDBCompositeDataType {
        private final DuckDBDataType dataType;
        private final int size;

        public DuckDBCompositeDataType(DuckDBDataType dataType, int size) {
            this.dataType = dataType;
            this.size = size;
        }

        public DuckDBDataType getPrimitiveDataType() {
            return this.dataType;
        }

        public int getSize() {
            if (this.size == -1) {
                throw new AssertionError(this);
            }
            return this.size;
        }

        public static DuckDBCompositeDataType getRandomWithoutNull() {
            DuckDBDataType type = DuckDBDataType.getRandomWithoutNull();
            int size = -1;
            switch (type) {
                case INT: {
                    size = Randomly.fromOptions(1, 2, 4, 8);
                    break;
                }
                case FLOAT: {
                    size = Randomly.fromOptions(4, 8);
                    break;
                }
                case BOOLEAN: 
                case VARCHAR: 
                case DATE: 
                case TIMESTAMP: {
                    size = 0;
                    break;
                }
                default: {
                    throw new AssertionError((Object)type);
                }
            }
            return new DuckDBCompositeDataType(type, size);
        }

        public String toString() {
            switch (this.getPrimitiveDataType()) {
                case INT: {
                    switch (this.size) {
                        case 8: {
                            return Randomly.fromOptions("BIGINT", "INT8");
                        }
                        case 4: {
                            return Randomly.fromOptions("INTEGER", "INT", "INT4", "SIGNED");
                        }
                        case 2: {
                            return Randomly.fromOptions("SMALLINT", "INT2");
                        }
                        case 1: {
                            return Randomly.fromOptions("TINYINT", "INT1");
                        }
                    }
                    throw new AssertionError(this.size);
                }
                case VARCHAR: {
                    return "VARCHAR";
                }
                case FLOAT: {
                    switch (this.size) {
                        case 8: {
                            return Randomly.fromOptions("DOUBLE");
                        }
                        case 4: {
                            return Randomly.fromOptions("REAL", "FLOAT4");
                        }
                    }
                    throw new AssertionError(this.size);
                }
                case BOOLEAN: {
                    return Randomly.fromOptions("BOOLEAN", "BOOL");
                }
                case TIMESTAMP: {
                    return Randomly.fromOptions("TIMESTAMP", "DATETIME");
                }
                case DATE: {
                    return Randomly.fromOptions("DATE");
                }
                case NULL: {
                    return Randomly.fromOptions("NULL");
                }
            }
            throw new AssertionError((Object)this.getPrimitiveDataType());
        }
    }

    public static enum DuckDBDataType {
        INT,
        VARCHAR,
        BOOLEAN,
        FLOAT,
        DATE,
        TIMESTAMP,
        NULL;


        public static DuckDBDataType getRandomWithoutNull() {
            DuckDBDataType dt;
            while ((dt = Randomly.fromOptions(DuckDBDataType.values())) == NULL) {
            }
            return dt;
        }
    }
}

