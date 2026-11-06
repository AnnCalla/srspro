/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import sqlancer.Randomly;
import sqlancer.SQLConnection;
import sqlancer.cockroachdb.CockroachDBBugs;
import sqlancer.cockroachdb.CockroachDBProvider;
import sqlancer.common.schema.AbstractRelationalTable;
import sqlancer.common.schema.AbstractSchema;
import sqlancer.common.schema.AbstractTableColumn;
import sqlancer.common.schema.AbstractTables;
import sqlancer.common.schema.TableIndex;

public class CockroachDBSchema
extends AbstractSchema<CockroachDBProvider.CockroachDBGlobalState, CockroachDBSchema.CockroachDBTable> {
    public CockroachDBSchema(List<CockroachDBTable> databaseTables) {
        super(databaseTables);
    }

    public CockroachDBTables getRandomTableNonEmptyTables() {
        return new CockroachDBTables(Randomly.nonEmptySubset(this.getDatabaseTables()));
    }

    public CockroachDBTables getRandomTableNonEmptyTables(int nr) {
        return new CockroachDBTables(Randomly.nonEmptySubset(this.getDatabaseTables(), nr));
    }

    private static CockroachDBCompositeDataType getColumnType(String typeString) {
        if (typeString.endsWith("[]")) {
            String substring = typeString.substring(0, typeString.length() - 2);
            CockroachDBCompositeDataType elementType = CockroachDBSchema.getColumnType(substring);
            return new CockroachDBCompositeDataType(CockroachDBDataType.ARRAY, elementType);
        }
        if (typeString.startsWith("STRING COLLATE")) {
            return new CockroachDBCompositeDataType(CockroachDBDataType.STRING);
        }
        if (typeString.startsWith("BIT(")) {
            int val = Integer.parseInt(typeString.substring(4, typeString.length() - 1));
            return CockroachDBCompositeDataType.getBit(val);
        }
        if (typeString.startsWith("VARBIT(")) {
            int val = Integer.parseInt(typeString.substring(7, typeString.length() - 1));
            return CockroachDBCompositeDataType.getBit(val);
        }
        switch (typeString) {
            case "VARBIT": {
                return CockroachDBCompositeDataType.getVarBit(-1);
            }
            case "BIT": {
                return CockroachDBCompositeDataType.getBit(1);
            }
            case "INT8": {
                return CockroachDBCompositeDataType.getInt(8);
            }
            case "INT4": {
                return CockroachDBCompositeDataType.getInt(4);
            }
            case "INT2": {
                return CockroachDBCompositeDataType.getInt(2);
            }
            case "BOOL": {
                return new CockroachDBCompositeDataType(CockroachDBDataType.BOOL);
            }
            case "STRING": {
                return new CockroachDBCompositeDataType(CockroachDBDataType.STRING);
            }
            case "FLOAT8": {
                return new CockroachDBCompositeDataType(CockroachDBDataType.FLOAT);
            }
            case "BYTES": {
                return new CockroachDBCompositeDataType(CockroachDBDataType.BYTES);
            }
            case "INTERVAL": {
                return new CockroachDBCompositeDataType(CockroachDBDataType.INTERVAL);
            }
            case "DECIMAL": {
                return new CockroachDBCompositeDataType(CockroachDBDataType.DECIMAL);
            }
            case "TIMESTAMP": {
                return new CockroachDBCompositeDataType(CockroachDBDataType.TIMESTAMP);
            }
            case "TIMESTAMPTZ": {
                return new CockroachDBCompositeDataType(CockroachDBDataType.TIMESTAMPTZ);
            }
            case "JSONB": {
                return new CockroachDBCompositeDataType(CockroachDBDataType.JSONB);
            }
            case "TIME": {
                return new CockroachDBCompositeDataType(CockroachDBDataType.TIME);
            }
            case "TIMETZ": {
                return new CockroachDBCompositeDataType(CockroachDBDataType.TIMETZ);
            }
        }
        throw new AssertionError((Object)typeString);
    }

    public int getIndexCount() {
        int count = 0;
        for (CockroachDBTable table : this.getDatabaseTables()) {
            count += table.getIndexes().size();
        }
        return count;
    }

    public static CockroachDBSchema fromConnection(SQLConnection con, String databaseName) throws SQLException {
        ArrayList<CockroachDBTable> databaseTables = new ArrayList<CockroachDBTable>();
        List<String> tableNames = CockroachDBSchema.getTableNames(con);
        for (String tableName : tableNames) {
            List<CockroachDBColumn> databaseColumns = CockroachDBSchema.getTableColumns(con, tableName);
            List<TableIndex> indexes = CockroachDBSchema.getIndexes(con, tableName);
            boolean isView = tableName.startsWith("v");
            CockroachDBTable t = new CockroachDBTable(tableName, databaseColumns, indexes, isView);
            for (CockroachDBColumn c : databaseColumns) {
                c.setTable(t);
            }
            if (databaseColumns.isEmpty()) continue;
            databaseTables.add(t);
        }
        return new CockroachDBSchema((List<CockroachDBTable>)databaseTables);
    }

    private static List<String> getTableNames(SQLConnection con) throws SQLException {
        ArrayList<String> tableNames = new ArrayList<String>();
        try (Statement s = con.createStatement();){
            ResultSet tableRs = s.executeQuery("SELECT table_name FROM information_schema.tables WHERE TABLE_TYPE IN ('BASE TABLE', 'LOCAL TEMPORARY');");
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
                String indexName = rs.getString("index_name");
                indexes.add(TableIndex.create(indexName));
            }
        }
        return indexes;
    }

    private static List<CockroachDBColumn> getTableColumns(SQLConnection con, String tableName) throws SQLException {
        ArrayList<CockroachDBColumn> columns = new ArrayList<CockroachDBColumn>();
        try (Statement s = con.createStatement();){
            try (ResultSet rs = s.executeQuery("SHOW COLUMNS FROM " + tableName);){
                while (rs.next()) {
                    String columnName = rs.getString("column_name");
                    if (columnName.contains("crdb_internal")) continue;
                    String dataType = rs.getString("data_type");
                    boolean isNullable = rs.getBoolean("is_nullable");
                    String indices = rs.getString("indices");
                    boolean isPrimaryKey = indices.contains("primary");
                    CockroachDBColumn c = new CockroachDBColumn(columnName, CockroachDBSchema.getColumnType(dataType), isPrimaryKey, isNullable);
                    columns.add(c);
                }
            }
            catch (SQLException e) {
                if (CockroachDBBugs.bug85394 && e.getMessage().contains("incompatible type annotation for ARRAY")) {
                    ArrayList<CockroachDBColumn> arrayList = columns;
                    if (s != null) {
                        s.close();
                    }
                    return arrayList;
                }
                throw e;
            }
        }
        return columns;
    }

    public static class CockroachDBTable
    extends AbstractRelationalTable<CockroachDBColumn, TableIndex, CockroachDBProvider.CockroachDBGlobalState> {
        public CockroachDBTable(String tableName, List<CockroachDBColumn> columns, List<TableIndex> indexes, boolean isView) {
            super(tableName, columns, indexes, isView);
        }
    }

    public static class CockroachDBTables
    extends AbstractTables<CockroachDBTable, CockroachDBColumn> {
        public CockroachDBTables(List<CockroachDBTable> tables) {
            super(tables);
        }
    }

    public static class CockroachDBColumn
    extends AbstractTableColumn<CockroachDBTable, CockroachDBCompositeDataType> {
        private final boolean isPrimaryKey;
        private final boolean isNullable;

        public CockroachDBColumn(String name, CockroachDBCompositeDataType columnType, boolean isPrimaryKey, boolean isNullable) {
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

    public static class CockroachDBCompositeDataType {
        private final CockroachDBDataType dataType;
        private final int size;
        private CockroachDBCompositeDataType elementType;

        public CockroachDBCompositeDataType(CockroachDBDataType dataType) {
            this.dataType = dataType;
            this.size = -1;
        }

        public CockroachDBCompositeDataType(CockroachDBDataType dataType, int size) {
            this.dataType = dataType;
            this.size = size;
        }

        public CockroachDBCompositeDataType(CockroachDBDataType dataType, CockroachDBCompositeDataType elementType) {
            if (dataType != CockroachDBDataType.ARRAY) {
                throw new IllegalArgumentException();
            }
            this.dataType = dataType;
            this.size = -1;
            this.elementType = elementType;
        }

        public CockroachDBDataType getPrimitiveDataType() {
            return this.dataType;
        }

        public int getSize() {
            if (this.size == -1) {
                throw new AssertionError(this);
            }
            return this.size;
        }

        public boolean isString() {
            return this.dataType == CockroachDBDataType.STRING;
        }

        public static CockroachDBCompositeDataType getInt(int size) {
            return new CockroachDBCompositeDataType(CockroachDBDataType.INT, size);
        }

        public static CockroachDBCompositeDataType getBit(int size) {
            return new CockroachDBCompositeDataType(CockroachDBDataType.BIT, size);
        }

        public String toString() {
            switch (this.dataType) {
                case INT: {
                    switch (this.size) {
                        case 2: {
                            return Randomly.fromOptions("INT2", "SMALLINT");
                        }
                        case 4: {
                            return "INT4";
                        }
                        case 8: {
                            return Randomly.fromOptions("INT8", "INT64", "BIGINT");
                        }
                    }
                    return "INT";
                }
                case SERIAL: {
                    switch (this.size) {
                        case 2: {
                            return Randomly.fromOptions("SERIAL2", "SMALLSERIAL");
                        }
                        case 4: {
                            return "SERIAL4";
                        }
                        case 8: {
                            return Randomly.fromOptions("SERIAL8", "BIGSERIAL");
                        }
                    }
                    throw new AssertionError();
                }
                case BIT: {
                    if (this.size == 1 && Randomly.getBoolean()) {
                        return "BIT";
                    }
                    return String.format("BIT(%d)", this.size);
                }
                case VARBIT: {
                    if (this.size == -1) {
                        return String.format("VARBIT", new Object[0]);
                    }
                    return String.format("VARBIT(%d)", this.size);
                }
                case ARRAY: {
                    return String.format("%s[]", this.elementType.toString());
                }
            }
            return this.dataType.toString();
        }

        public static CockroachDBCompositeDataType getRandom() {
            CockroachDBDataType randomDataType = CockroachDBDataType.getRandom();
            return CockroachDBCompositeDataType.getRandomForType(randomDataType);
        }

        private static CockroachDBCompositeDataType getRandomForType(CockroachDBDataType randomDataType) {
            if (randomDataType == CockroachDBDataType.INT || randomDataType == CockroachDBDataType.SERIAL) {
                return new CockroachDBCompositeDataType(randomDataType, Randomly.fromOptions(2, 4, 8));
            }
            if (randomDataType == CockroachDBDataType.BIT) {
                return new CockroachDBCompositeDataType(randomDataType, (int)Randomly.getNotCachedInteger(1, 200));
            }
            if (randomDataType == CockroachDBDataType.VARBIT) {
                return new CockroachDBCompositeDataType(randomDataType, (int)Randomly.getNotCachedInteger(1, 200));
            }
            if (randomDataType == CockroachDBDataType.ARRAY) {
                return new CockroachDBCompositeDataType(randomDataType, CockroachDBCompositeDataType.getRandomForType(CockroachDBCompositeDataType.getArrayElementType()));
            }
            return new CockroachDBCompositeDataType(randomDataType);
        }

        private static CockroachDBDataType getArrayElementType() {
            CockroachDBDataType type;
            while ((type = CockroachDBDataType.getRandom()) == CockroachDBDataType.ARRAY || type == CockroachDBDataType.JSONB) {
            }
            return type;
        }

        public static CockroachDBCompositeDataType getVarBit(int maxSize) {
            return new CockroachDBCompositeDataType(CockroachDBDataType.VARBIT, maxSize);
        }

        public CockroachDBCompositeDataType getElementType() {
            return this.elementType;
        }
    }

    public static enum CockroachDBDataType {
        INT,
        BOOL,
        STRING,
        FLOAT,
        BYTES,
        BIT,
        VARBIT,
        SERIAL,
        INTERVAL,
        TIMESTAMP,
        TIMESTAMPTZ,
        DECIMAL,
        JSONB,
        TIME,
        TIMETZ,
        ARRAY;


        public static CockroachDBDataType getRandom() {
            return Randomly.fromOptions(CockroachDBDataType.values());
        }

        public CockroachDBCompositeDataType get() {
            return CockroachDBCompositeDataType.getRandomForType(this);
        }
    }
}

