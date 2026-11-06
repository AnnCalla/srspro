/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.gen;

import java.sql.SQLException;
import java.util.List;
import sqlancer.Randomly;
import sqlancer.common.gen.AbstractUpdateGenerator;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.mysql.MySQLErrors;
import sqlancer.mysql.MySQLGlobalState;
import sqlancer.mysql.MySQLSchema;
import sqlancer.mysql.MySQLVisitor;
import sqlancer.mysql.ast.MySQLExpression;
import sqlancer.mysql.gen.MySQLExpressionGenerator;

public class MySQLUpdateGenerator
extends AbstractUpdateGenerator<MySQLSchema.MySQLColumn> {
    private final MySQLGlobalState globalState;
    private MySQLExpressionGenerator gen;

    public MySQLUpdateGenerator(MySQLGlobalState globalState) {
        this.globalState = globalState;
    }

    public static SQLQueryAdapter create(MySQLGlobalState globalState) throws SQLException {
        return new MySQLUpdateGenerator(globalState).generate();
    }

    private SQLQueryAdapter generate() throws SQLException {
        MySQLSchema.MySQLTable table = ((MySQLSchema)this.globalState.getSchema()).getRandomTable(t -> !t.isView());
        List columns = table.getRandomNonEmptyColumnSubset();
        this.gen = (MySQLExpressionGenerator)new MySQLExpressionGenerator(this.globalState).setColumns(table.getColumns());
        this.sb.append("UPDATE ");
        this.sb.append(table.getName());
        this.sb.append(" SET ");
        this.updateColumns(columns);
        if (Randomly.getBoolean()) {
            this.sb.append(" WHERE ");
            MySQLErrors.addExpressionErrors(this.errors);
            this.sb.append(MySQLVisitor.asString((MySQLExpression)this.gen.generateExpression()));
        }
        MySQLErrors.addInsertUpdateErrors(this.errors);
        this.errors.add("doesn't have this option");
        return new SQLQueryAdapter(this.sb.toString(), this.errors);
    }

    @Override
    protected void updateValue(MySQLSchema.MySQLColumn column) {
        if (Randomly.getBoolean()) {
            this.sb.append(this.gen.generateConstant());
        } else if (Randomly.getBoolean()) {
            this.sb.append("DEFAULT");
        } else {
            this.sb.append(MySQLVisitor.asString((MySQLExpression)this.gen.generateExpression()));
        }
    }
}

