/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.gen;

import java.sql.SQLException;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.common.gen.SRSProDataValues;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.mysql.MySQLErrors;
import sqlancer.mysql.MySQLGlobalState;
import sqlancer.mysql.MySQLOptions;
import sqlancer.mysql.MySQLSchema;
import sqlancer.mysql.MySQLVisitor;
import sqlancer.mysql.gen.MySQLExpressionGenerator;

public class MySQLInsertGenerator {
    private final MySQLSchema.MySQLTable table;
    private final StringBuilder sb = new StringBuilder();
    private final ExpectedErrors errors = new ExpectedErrors();
    private final MySQLGlobalState globalState;

    public MySQLInsertGenerator(MySQLGlobalState globalState, MySQLSchema.MySQLTable table) {
        this.globalState = globalState;
        this.table = table;
    }

    public static SQLQueryAdapter insertRow(MySQLGlobalState globalState) throws SQLException {
        MySQLSchema.MySQLTable table = (MySQLSchema.MySQLTable)((MySQLSchema)globalState.getSchema()).getRandomTable();
        return MySQLInsertGenerator.insertRow(globalState, table);
    }

    public static SQLQueryAdapter insertRow(MySQLGlobalState globalState, MySQLSchema.MySQLTable table) throws SQLException {
        double insertProbability = 0.8;
        if ((double)globalState.getRandomly().getInteger(0, 100) < insertProbability * 100.0) {
            return new MySQLInsertGenerator(globalState, table).generateInsert();
        }
        return new MySQLInsertGenerator(globalState, table).generateReplace();
    }

    private SQLQueryAdapter generateReplace() {
        this.sb.append("REPLACE");
        if (Randomly.getBoolean()) {
            this.sb.append(" ");
            this.sb.append(Randomly.fromOptions("LOW_PRIORITY", "DELAYED"));
        }
        return this.generateInto();
    }

    private SQLQueryAdapter generateInsert() {
        this.sb.append("INSERT");
        if (Randomly.getBoolean()) {
            this.sb.append(" ");
            this.sb.append(Randomly.fromOptions("LOW_PRIORITY", "DELAYED", "HIGH_PRIORITY"));
        }
        if (Randomly.getBoolean()) {
            this.sb.append(" IGNORE");
        }
        return this.generateInto();
    }

    private SQLQueryAdapter generateInto() {
        this.sb.append(" INTO ");
        this.sb.append(this.table.getName());
        List<MySQLSchema.MySQLColumn> columns = this.table.getRandomNonEmptyColumnSubset();
        this.sb.append("(");
        this.sb.append(columns.stream().map(c -> c.getName()).collect(Collectors.joining(", ")));
        this.sb.append(") ");
        this.sb.append("VALUES");
        MySQLExpressionGenerator gen = new MySQLExpressionGenerator(this.globalState);
        int poolProbability = ((MySQLOptions)this.globalState.getDbmsSpecificOptions()).getTestOracleFactory().contains(MySQLOptions.MySQLOracleFactory.SRSPRO) ? ((MySQLOptions)this.globalState.getDbmsSpecificOptions()).getSRSDataPoolProbability() : 0;
        int nrRows = Randomly.getBoolean() ? 1 : 1 + Randomly.smallNumber();
        for (int row = 0; row < nrRows; ++row) {
            if (row != 0) {
                this.sb.append(", ");
            }
            this.sb.append("(");
            for (int c2 = 0; c2 < columns.size(); ++c2) {
                String pooled;
                if (c2 != 0) {
                    this.sb.append(", ");
                }
                this.sb.append((pooled = SRSProDataValues.choose(this.globalState.getRandomly(), poolProbability, ((MySQLSchema.MySQLDataType)((Object)((MySQLSchema.MySQLColumn)columns.get(c2)).getType())).name())) == null ? MySQLVisitor.asString(gen.generateConstant()) : pooled);
            }
            this.sb.append(")");
        }
        MySQLErrors.addInsertUpdateErrors(this.errors);
        return new SQLQueryAdapter(this.sb.toString(), this.errors);
    }
}

