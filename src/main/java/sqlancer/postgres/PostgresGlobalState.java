/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import sqlancer.Randomly;
import sqlancer.SQLConnection;
import sqlancer.SQLGlobalState;
import sqlancer.postgres.PostgresOptions;
import sqlancer.postgres.PostgresSchema;

public class PostgresGlobalState
extends SQLGlobalState<PostgresOptions, PostgresSchema> {
    public static final char IMMUTABLE = 'i';
    public static final char STABLE = 's';
    public static final char VOLATILE = 'v';
    private List<String> operators = Collections.emptyList();
    private List<String> collates = Collections.emptyList();
    private List<String> opClasses = Collections.emptyList();
    private List<String> tableAccessMethods = Collections.emptyList();
    private final Map<String, Character> functionsAndTypes = new HashMap<String, Character>();
    private List<Character> allowedFunctionTypes = Arrays.asList(Character.valueOf('i'), Character.valueOf('s'), Character.valueOf('v'));

    @Override
    public void setConnection(SQLConnection con) {
        super.setConnection(con);
        try {
            this.opClasses = this.getOpclasses((SQLConnection)this.getConnection());
            this.operators = this.getOperators((SQLConnection)this.getConnection());
            this.collates = this.getCollnames((SQLConnection)this.getConnection());
            this.tableAccessMethods = this.getTableAccessMethods((SQLConnection)this.getConnection());
        }
        catch (SQLException e) {
            throw new AssertionError((Object)e);
        }
    }

    private List<String> getCollnames(SQLConnection con) throws SQLException {
        ArrayList<String> collNames = new ArrayList<String>();
        try (Statement s = con.createStatement();
             ResultSet rs = s.executeQuery("SELECT collname FROM pg_collation WHERE collname LIKE '%utf8' or collname = 'C';");){
            while (rs.next()) {
                collNames.add(rs.getString(1));
            }
        }
        return collNames;
    }

    private List<String> getOpclasses(SQLConnection con) throws SQLException {
        ArrayList<String> opClasses = new ArrayList<String>();
        try (Statement s = con.createStatement();
             ResultSet rs = s.executeQuery("select opcname FROM pg_opclass;");){
            while (rs.next()) {
                opClasses.add(rs.getString(1));
            }
        }
        return opClasses;
    }

    private List<String> getOperators(SQLConnection con) throws SQLException {
        ArrayList<String> operators = new ArrayList<String>();
        try (Statement s = con.createStatement();
             ResultSet rs = s.executeQuery("SELECT oprname FROM pg_operator;");){
            while (rs.next()) {
                operators.add(rs.getString(1));
            }
        }
        return operators;
    }

    private List<String> getTableAccessMethods(SQLConnection con) throws SQLException {
        ArrayList<String> tableAccessMethods = new ArrayList<String>();
        try (Statement s = con.createStatement();
             ResultSet rs = s.executeQuery("SELECT amname FROM pg_am WHERE amtype = 't';");){
            while (rs.next()) {
                tableAccessMethods.add(rs.getString(1));
            }
        }
        return tableAccessMethods;
    }

    public List<String> getOperators() {
        return this.operators;
    }

    public String getRandomOperator() {
        return Randomly.fromList(this.operators);
    }

    public List<String> getCollates() {
        return this.collates;
    }

    public String getRandomCollate() {
        return Randomly.fromList(this.collates);
    }

    public List<String> getOpClasses() {
        return this.opClasses;
    }

    public String getRandomOpclass() {
        return Randomly.fromList(this.opClasses);
    }

    public List<String> getTableAccessMethods() {
        return this.tableAccessMethods;
    }

    public String getRandomTableAccessMethod() {
        return Randomly.fromList(this.tableAccessMethods);
    }

    @Override
    public PostgresSchema readSchema() throws SQLException {
        return PostgresSchema.fromConnection((SQLConnection)this.getConnection(), this.getDatabaseName());
    }

    public void addFunctionAndType(String functionName, Character functionType) {
        this.functionsAndTypes.put(functionName, functionType);
    }

    public Map<String, Character> getFunctionsAndTypes() {
        return this.functionsAndTypes;
    }

    public void setAllowedFunctionTypes(List<Character> types) {
        this.allowedFunctionTypes = types;
    }

    public void setDefaultAllowedFunctionTypes() {
        this.allowedFunctionTypes = Arrays.asList(Character.valueOf('i'), Character.valueOf('s'), Character.valueOf('v'));
    }

    public List<Character> getAllowedFunctionTypes() {
        return this.allowedFunctionTypes;
    }
}

