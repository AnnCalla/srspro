/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.oracle;

import sqlancer.Randomly;
import sqlancer.common.oracle.TestOracle;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.postgres.PostgresGlobalState;
import sqlancer.postgres.PostgresVisitor;
import sqlancer.postgres.gen.PostgresRandomQueryGenerator;

public class PostgresFuzzer
implements TestOracle<PostgresGlobalState> {
    private final PostgresGlobalState globalState;

    public PostgresFuzzer(PostgresGlobalState globalState) {
        this.globalState = globalState;
    }

    @Override
    public void check() throws Exception {
        String s = PostgresVisitor.asString(PostgresRandomQueryGenerator.createRandomQuery(Randomly.smallNumber() + 1, this.globalState)) + ";";
        try {
            this.globalState.executeStatement(new SQLQueryAdapter(s), new String[0]);
            this.globalState.getManager().incrementSelectQueryCount();
        }
        catch (Error error) {
            // empty catch block
        }
    }
}

