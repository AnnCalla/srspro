/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mariadb;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import sqlancer.Randomly;
import sqlancer.SQLConnection;
import sqlancer.common.schema.AbstractRelationalTable;
import sqlancer.common.schema.AbstractSchema;
import sqlancer.common.schema.AbstractTableColumn;
import sqlancer.common.schema.TableIndex;
import sqlancer.mariadb.MariaDBProvider;

public class MariaDBSchema
extends AbstractSchema<MariaDBProvider.MariaDBGlobalState, MariaDBSchema.MariaDBTable> {
    private static final int NR_SCHEMA_READ_TRIES = 10;

    private static MariaDBDataType getColumnType(String typeString) {
        switch (typeString) {
            case "tinyint": 
            case "smallint": 
            case "mediumint": 
            case "int": 
            case "bigint": {
                return MariaDBDataType.INT;
            }
            case "varchar": 
            case "tinytext": 
            case "mediumtext": 
            case "text": 
            case "longtext": 
            case "char": {
                return MariaDBDataType.VARCHAR;
            }
            case "real": 
            case "double": {
                return MariaDBDataType.REAL;
            }
        }
        throw new AssertionError((Object)typeString);
    }

    public static MariaDBSchema fromConnection(SQLConnection con, String databaseName) throws SQLException {
        SQLIntegrityConstraintViolationException ex = null;
        for (int i = 0; i < 10; ++i) {
            try {
                ArrayList<MariaDBTable> databaseTables = new ArrayList<MariaDBTable>();
                try (Statement s = con.createStatement();
                     ResultSet rs = s.executeQuery("select TABLE_NAME, ENGINE from information_schema.TABLES where table_schema = '" + databaseName + "';");){
                    while (rs.next()) {
                        String tableName = rs.getString("TABLE_NAME");
                        String tableEngineStr = rs.getString("ENGINE");
                        MariaDBTable.MariaDBEngine engine = MariaDBTable.MariaDBEngine.get(tableEngineStr);
                        List<MariaDBColumn> databaseColumns = MariaDBSchema.getTableColumns(con, tableName, databaseName);
                        List<MariaDBIndex> indexes = MariaDBSchema.getIndexes(con, tableName, databaseName);
                        MariaDBTable t = new MariaDBTable(tableName, databaseColumns, indexes, engine);
                        for (MariaDBColumn c : databaseColumns) {
                            c.setTable(t);
                        }
                        databaseTables.add(t);
                    }
                }
                return new MariaDBSchema((List<MariaDBTable>)databaseTables);
            }
            catch (SQLIntegrityConstraintViolationException e) {
                ex = e;
                continue;
            }
        }
        throw new AssertionError((Object)ex);
    }

    private static List<MariaDBIndex> getIndexes(SQLConnection con, String tableName, String databaseName) throws SQLException {
        ArrayList<MariaDBIndex> indexes = new ArrayList<MariaDBIndex>();
        try (Statement s = con.createStatement();
             ResultSet rs = s.executeQuery(String.format("SELECT INDEX_NAME FROM INFORMATION_SCHEMA.STATISTICS WHERE TABLE_SCHEMA = '%s' AND TABLE_NAME='%s';", databaseName, tableName));){
            while (rs.next()) {
                String indexName = rs.getString("INDEX_NAME");
                indexes.add(new MariaDBIndex(indexName));
            }
        }
        return indexes;
    }

    private static List<MariaDBColumn> getTableColumns(SQLConnection con, String tableName, String databaseName) throws SQLException {
        ArrayList<MariaDBColumn> columns = new ArrayList<MariaDBColumn>();
        try (Statement s = con.createStatement();
             ResultSet rs = s.executeQuery("select * from information_schema.columns where table_schema = '" + databaseName + "' AND TABLE_NAME='" + tableName + "'");){
            while (rs.next()) {
                String columnName = rs.getString("COLUMN_NAME");
                String dataType = rs.getString("DATA_TYPE");
                int precision = rs.getInt("NUMERIC_PRECISION");
                boolean isPrimaryKey = rs.getString("COLUMN_KEY").equals("PRI");
                MariaDBColumn c = new MariaDBColumn(columnName, MariaDBSchema.getColumnType(dataType), isPrimaryKey, precision);
                columns.add(c);
            }
        }
        return columns;
    }

    public MariaDBSchema(List<MariaDBTable> databaseTables) {
        super(databaseTables);
    }

    public MariaDBTables getRandomTableNonEmptyTables() {
        return new MariaDBTables(Randomly.nonEmptySubset(this.getDatabaseTables()));
    }

    public MariaDBTables getRandomTableNonEmptyTables(int nr) {
        return new MariaDBTables(Randomly.nonEmptySubset(this.getDatabaseTables(), nr));
    }

    public static final class MariaDBIndex
    extends TableIndex {
        private MariaDBIndex(String indexName) {
            super(indexName);
        }

        @Override
        public String getIndexName() {
            if (super.getIndexName().contentEquals("PRIMARY")) {
                return "`PRIMARY`";
            }
            return super.getIndexName();
        }
    }

    public static class MariaDBTable
    extends AbstractRelationalTable<MariaDBColumn, MariaDBIndex, MariaDBProvider.MariaDBGlobalState> {
        private final MariaDBEngine engine;

        public MariaDBTable(String tableName, List<MariaDBColumn> columns, List<MariaDBIndex> indexes, MariaDBEngine engine) {
            super(tableName, columns, indexes, false);
            this.engine = engine;
        }

        public MariaDBEngine getEngine() {
            return this.engine;
        }

        public static enum MariaDBEngine {
            INNO_DB("InnoDB"),
            MY_ISAM("MyISAM"),
            ARIA("Aria");

            private String s;

            private MariaDBEngine(String s) {
                this.s = s;
            }

            public String getTextRepresentation() {
                return this.s;
            }

            public static MariaDBEngine get(String val) {
                return Stream.of(MariaDBEngine.values()).filter(engine -> engine.s.equalsIgnoreCase(val)).findFirst().get();
            }

            public static MariaDBEngine getRandomEngine() {
                return Randomly.fromOptions(MariaDBEngine.values());
            }
        }
    }

    public static class MariaDBTables {
        private final List<MariaDBTable> tables;
        private final List<MariaDBColumn> columns;

        public MariaDBTables(List<MariaDBTable> tables) {
            this.tables = tables;
            this.columns = new ArrayList<MariaDBColumn>();
            for (MariaDBTable t : tables) {
                this.columns.addAll(t.getColumns());
            }
        }

        public String tableNamesAsString() {
            return this.tables.stream().map(t -> t.getName()).collect(Collectors.joining(", "));
        }

        public List<MariaDBTable> getTables() {
            return this.tables;
        }

        public List<MariaDBColumn> getColumns() {
            return this.columns;
        }

        public String columnNamesAsString() {
            return this.getColumns().stream().map(t -> ((MariaDBTable)t.getTable()).getName() + "." + t.getName()).collect(Collectors.joining(", "));
        }

        public String columnNamesAsString(Function<MariaDBColumn, String> function) {
            return this.getColumns().stream().map(function).collect(Collectors.joining(", "));
        }
    }

    public static class MariaDBColumn
    extends AbstractTableColumn<MariaDBTable, MariaDBDataType> {
        private final boolean isPrimaryKey;
        private final int precision;

        public MariaDBColumn(String name, MariaDBDataType columnType, boolean isPrimaryKey, int precision) {
            super(name, null, columnType);
            this.isPrimaryKey = isPrimaryKey;
            this.precision = precision;
        }

        public int getPrecision() {
            return this.precision;
        }

        public boolean isPrimaryKey() {
            return this.isPrimaryKey;
        }

        public static enum CollateSequence {
            NOCASE,
            RTRIM,
            BINARY;


            public static CollateSequence random() {
                return Randomly.fromOptions(CollateSequence.values());
            }
        }
    }

    public static enum MariaDBDataType {
        INT,
        VARCHAR,
        REAL,
        BOOLEAN;

    }
}

