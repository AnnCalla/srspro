/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.oracle;

import sqlancer.Randomly;
import sqlancer.common.oracle.TestOracle;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.sqlite3.SQLite3GlobalState;
import sqlancer.sqlite3.SQLite3Visitor;
import sqlancer.sqlite3.oracle.SQLite3RandomQuerySynthesizer;

public class SQLite3Fuzzer
implements TestOracle<SQLite3GlobalState> {
    private final SQLite3GlobalState globalState;

    public SQLite3Fuzzer(SQLite3GlobalState globalState) {
        this.globalState = globalState;
    }

    @Override
    public void check() throws Exception {
        String s = SQLite3Visitor.asString(SQLite3RandomQuerySynthesizer.generate(this.globalState, Randomly.smallNumber() + 1)) + ";";
        try {
            this.globalState.executeStatement(new SQLQueryAdapter(s), new String[0]);
            this.globalState.getManager().incrementSelectQueryCount();
        }
        catch (Error error) {
            // empty catch block
        }
    }
}

