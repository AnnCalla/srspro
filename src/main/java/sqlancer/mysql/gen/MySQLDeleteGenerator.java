/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.gen;

import java.util.Arrays;
import sqlancer.Randomly;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.mysql.MySQLErrors;
import sqlancer.mysql.MySQLGlobalState;
import sqlancer.mysql.MySQLSchema;
import sqlancer.mysql.MySQLVisitor;
import sqlancer.mysql.ast.MySQLExpression;
import sqlancer.mysql.gen.MySQLExpressionGenerator;

public class MySQLDeleteGenerator {
    private final StringBuilder sb = new StringBuilder();
    private final MySQLGlobalState globalState;

    public MySQLDeleteGenerator(MySQLGlobalState globalState) {
        this.globalState = globalState;
    }

    public static SQLQueryAdapter delete(MySQLGlobalState globalState) {
        return new MySQLDeleteGenerator(globalState).generate();
    }

    private SQLQueryAdapter generate() {
        MySQLSchema.MySQLTable randomTable = (MySQLSchema.MySQLTable)((MySQLSchema)this.globalState.getSchema()).getRandomTable();
        MySQLExpressionGenerator gen = (MySQLExpressionGenerator)new MySQLExpressionGenerator(this.globalState).setColumns(randomTable.getColumns());
        ExpectedErrors errors = new ExpectedErrors();
        this.sb.append("DELETE");
        if (Randomly.getBoolean()) {
            this.sb.append(" LOW_PRIORITY");
        }
        if (Randomly.getBoolean()) {
            this.sb.append(" QUICK");
        }
        if (Randomly.getBoolean()) {
            this.sb.append(" IGNORE");
        }
        this.sb.append(" FROM ");
        this.sb.append(randomTable.getName());
        if (Randomly.getBoolean()) {
            this.sb.append(" WHERE ");
            this.sb.append(MySQLVisitor.asString((MySQLExpression)gen.generateExpression()));
            MySQLErrors.addExpressionErrors(errors);
        }
        errors.addAll(Arrays.asList("doesn't have this option", "Truncated incorrect DOUBLE value", "Truncated incorrect INTEGER value", "Truncated incorrect DECIMAL value", "Data truncated for functional index"));
        return new SQLQueryAdapter(this.sb.toString(), errors);
    }
}

