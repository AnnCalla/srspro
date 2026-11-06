/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.postgresql.util.PSQLException;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.SQLConnection;
import sqlancer.common.DBMSCommon;
import sqlancer.common.schema.AbstractRelationalTable;
import sqlancer.common.schema.AbstractRowValue;
import sqlancer.common.schema.AbstractSchema;
import sqlancer.common.schema.AbstractTableColumn;
import sqlancer.common.schema.AbstractTables;
import sqlancer.common.schema.TableIndex;
import sqlancer.postgres.PostgresGlobalState;
import sqlancer.postgres.PostgresProvider;
import sqlancer.postgres.ast.PostgresConstant;

public class PostgresSchema
extends AbstractSchema<PostgresGlobalState, PostgresSchema.PostgresTable> {
    private final String databaseName;

    public static PostgresDataType getColumnType(String typeString) {
        switch (typeString) {
            case "smallint": 
            case "integer": 
            case "bigint": {
                return PostgresDataType.INT;
            }
            case "boolean": {
                return PostgresDataType.BOOLEAN;
            }
            case "text": 
            case "character": 
            case "character varying": 
            case "name": 
            case "regclass": {
                return PostgresDataType.TEXT;
            }
            case "numeric": {
                return PostgresDataType.DECIMAL;
            }
            case "double precision": {
                return PostgresDataType.FLOAT;
            }
            case "real": {
                return PostgresDataType.REAL;
            }
            case "int4range": {
                return PostgresDataType.RANGE;
            }
            case "money": {
                return PostgresDataType.MONEY;
            }
            case "bit": 
            case "bit varying": {
                return PostgresDataType.BIT;
            }
            case "inet": {
                return PostgresDataType.INET;
            }
        }
        throw new AssertionError((Object)typeString);
    }

    public static PostgresSchema fromConnection(SQLConnection con, String databaseName) throws SQLException {
        try {
            ArrayList<PostgresTable> databaseTables = new ArrayList<PostgresTable>();
            try (Statement s = con.createStatement();
                 ResultSet rs = s.executeQuery("SELECT table_name, table_schema, table_type, is_insertable_into FROM information_schema.tables WHERE table_schema='public' OR table_schema LIKE 'pg_temp_%' ORDER BY table_name;");){
                while (rs.next()) {
                    String tableName = rs.getString("table_name");
                    String tableTypeSchema = rs.getString("table_schema");
                    boolean isInsertable = rs.getBoolean("is_insertable_into");
                    boolean isView = tableName.startsWith("v");
                    PostgresTable.TableType tableType = PostgresSchema.getTableType(tableTypeSchema);
                    List<PostgresColumn> databaseColumns = PostgresSchema.getTableColumns(con, tableName);
                    List<PostgresIndex> indexes = PostgresSchema.getIndexes(con, tableName);
                    List<PostgresStatisticsObject> statistics = PostgresSchema.getStatistics(con);
                    PostgresTable t = new PostgresTable(tableName, databaseColumns, indexes, tableType, statistics, isView, isInsertable);
                    for (PostgresColumn c : databaseColumns) {
                        c.setTable(t);
                    }
                    databaseTables.add(t);
                }
            }
            return new PostgresSchema(databaseTables, databaseName);
        }
        catch (SQLIntegrityConstraintViolationException e) {
            throw new AssertionError((Object)e);
        }
    }

    protected static List<PostgresStatisticsObject> getStatistics(SQLConnection con) throws SQLException {
        ArrayList<PostgresStatisticsObject> statistics = new ArrayList<PostgresStatisticsObject>();
        try (Statement s = con.createStatement();
             ResultSet rs = s.executeQuery("SELECT stxname FROM pg_statistic_ext ORDER BY stxname;");){
            while (rs.next()) {
                statistics.add(new PostgresStatisticsObject(rs.getString("stxname")));
            }
        }
        return statistics;
    }

    protected static PostgresTable.TableType getTableType(String tableTypeStr) throws AssertionError {
        PostgresTable.TableType tableType;
        if (tableTypeStr.contentEquals("public")) {
            tableType = PostgresTable.TableType.STANDARD;
        } else if (tableTypeStr.startsWith("pg_temp")) {
            tableType = PostgresTable.TableType.TEMPORARY;
        } else {
            throw new AssertionError((Object)tableTypeStr);
        }
        return tableType;
    }

    protected static List<PostgresIndex> getIndexes(SQLConnection con, String tableName) throws SQLException {
        ArrayList<PostgresIndex> indexes = new ArrayList<PostgresIndex>();
        try (Statement s = con.createStatement();
             ResultSet rs = s.executeQuery(String.format("SELECT indexname FROM pg_indexes WHERE tablename='%s' ORDER BY indexname;", tableName));){
            while (rs.next()) {
                String indexName = rs.getString("indexname");
                if (!DBMSCommon.matchesIndexName(indexName)) continue;
                indexes.add(PostgresIndex.create(indexName));
            }
        }
        return indexes;
    }

    protected static List<PostgresColumn> getTableColumns(SQLConnection con, String tableName) throws SQLException {
        ArrayList<PostgresColumn> columns = new ArrayList<PostgresColumn>();
        try (Statement s = con.createStatement();
             ResultSet rs = s.executeQuery("select column_name, data_type from INFORMATION_SCHEMA.COLUMNS where table_name = '" + tableName + "' ORDER BY column_name");){
            while (rs.next()) {
                String columnName = rs.getString("column_name");
                String dataType = rs.getString("data_type");
                PostgresColumn c = new PostgresColumn(columnName, PostgresSchema.getColumnType(dataType));
                columns.add(c);
            }
        }
        return columns;
    }

    public PostgresSchema(List<PostgresTable> databaseTables, String databaseName) {
        super(databaseTables);
        this.databaseName = databaseName;
    }

    public PostgresTables getRandomTableNonEmptyTables() {
        return new PostgresTables(Randomly.nonEmptySubset(this.getDatabaseTables()));
    }

    public PostgresTables getRandomTableNonEmptyTables(int nr) {
        return new PostgresTables(Randomly.nonEmptySubset(this.getDatabaseTables(), nr));
    }

    public String getDatabaseName() {
        return this.databaseName;
    }

    public static final class PostgresIndex
    extends TableIndex {
        private PostgresIndex(String indexName) {
            super(indexName);
        }

        public static PostgresIndex create(String indexName) {
            return new PostgresIndex(indexName);
        }

        @Override
        public String getIndexName() {
            if (super.getIndexName().contentEquals("PRIMARY")) {
                return "`PRIMARY`";
            }
            return super.getIndexName();
        }
    }

    public static final class PostgresStatisticsObject {
        private final String name;

        public PostgresStatisticsObject(String name) {
            this.name = name;
        }

        public String getName() {
            return this.name;
        }
    }

    public static class PostgresTable
    extends AbstractRelationalTable<PostgresColumn, PostgresIndex, PostgresGlobalState> {
        private final TableType tableType;
        private final List<PostgresStatisticsObject> statistics;
        private final boolean isInsertable;

        public PostgresTable(String tableName, List<PostgresColumn> columns, List<PostgresIndex> indexes, TableType tableType, List<PostgresStatisticsObject> statistics, boolean isView, boolean isInsertable) {
            super(tableName, columns, indexes, isView);
            this.statistics = statistics;
            this.isInsertable = isInsertable;
            this.tableType = tableType;
        }

        public List<PostgresStatisticsObject> getStatistics() {
            return this.statistics;
        }

        public TableType getTableType() {
            return this.tableType;
        }

        public boolean isInsertable() {
            return this.isInsertable;
        }

        public static enum TableType {
            STANDARD,
            TEMPORARY;

        }
    }

    public static class PostgresRowValue
    extends AbstractRowValue<PostgresTables, PostgresColumn, PostgresConstant> {
        protected PostgresRowValue(PostgresTables tables, Map<PostgresColumn, PostgresConstant> values) {
            super(tables, values);
        }
    }

    public static class PostgresTables
    extends AbstractTables<PostgresTable, PostgresColumn> {
        public PostgresTables(List<PostgresTable> tables) {
            super(tables);
        }

        public PostgresRowValue getRandomRowValue(SQLConnection con) throws SQLException {
            PostgresRowValue postgresRowValue;
            block19: {
                String randomRow = String.format("SELECT %s FROM %s ORDER BY RANDOM() LIMIT 1", this.columnNamesAsString(c -> ((PostgresTable)c.getTable()).getName() + "." + c.getName() + " AS " + ((PostgresTable)c.getTable()).getName() + c.getName()), this.tableNamesAsString());
                HashMap<PostgresColumn, PostgresConstant> values = new HashMap<PostgresColumn, PostgresConstant>();
                Statement s = con.createStatement();
                try {
                    ResultSet randomRowValues = s.executeQuery(randomRow);
                    if (!randomRowValues.next()) {
                        throw new AssertionError((Object)("could not find random row! " + randomRow + "\n"));
                    }
                    for (int i = 0; i < this.getColumns().size(); ++i) {
                        PostgresConstant constant;
                        PostgresColumn column = (PostgresColumn)this.getColumns().get(i);
                        int columnIndex = randomRowValues.findColumn(((PostgresTable)column.getTable()).getName() + column.getName());
                        assert (columnIndex == i + 1);
                        if (randomRowValues.getString(columnIndex) == null) {
                            constant = PostgresConstant.createNullConstant();
                        } else {
                            switch ((PostgresDataType)((Object)column.getType())) {
                                case INT: {
                                    constant = PostgresConstant.createIntConstant(randomRowValues.getLong(columnIndex));
                                    break;
                                }
                                case BOOLEAN: {
                                    constant = PostgresConstant.createBooleanConstant(randomRowValues.getBoolean(columnIndex));
                                    break;
                                }
                                case TEXT: {
                                    constant = PostgresConstant.createTextConstant(randomRowValues.getString(columnIndex));
                                    break;
                                }
                                default: {
                                    throw new IgnoreMeException();
                                }
                            }
                        }
                        values.put(column, constant);
                    }
                    assert (!randomRowValues.next());
                    postgresRowValue = new PostgresRowValue(this, (Map<PostgresColumn, PostgresConstant>)values);
                    if (s == null) break block19;
                }
                catch (Throwable throwable) {
                    try {
                        if (s != null) {
                            try {
                                s.close();
                            }
                            catch (Throwable throwable2) {
                                throwable.addSuppressed(throwable2);
                            }
                        }
                        throw throwable;
                    }
                    catch (PSQLException e) {
                        throw new IgnoreMeException();
                    }
                }
                s.close();
            }
            return postgresRowValue;
        }
    }

    public static class PostgresColumn
    extends AbstractTableColumn<PostgresTable, PostgresDataType> {
        public PostgresColumn(String name, PostgresDataType columnType) {
            super(name, null, columnType);
        }

        public static PostgresColumn createDummy(String name) {
            return new PostgresColumn(name, PostgresDataType.INT);
        }
    }

    public static enum PostgresDataType {
        INT,
        BOOLEAN,
        TEXT,
        DECIMAL,
        FLOAT,
        REAL,
        RANGE,
        MONEY,
        BIT,
        INET;


        public static PostgresDataType getRandomType() {
            ArrayList<PostgresDataType> dataTypes = new ArrayList<PostgresDataType>(Arrays.asList(PostgresDataType.values()));
            if (PostgresProvider.generateOnlyKnown) {
                dataTypes.remove((Object)DECIMAL);
                dataTypes.remove((Object)FLOAT);
                dataTypes.remove((Object)REAL);
                dataTypes.remove((Object)INET);
                dataTypes.remove((Object)RANGE);
                dataTypes.remove((Object)MONEY);
                dataTypes.remove((Object)BIT);
            }
            return Randomly.fromList(dataTypes);
        }
    }
}

