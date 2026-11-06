/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.oracle;

import sqlancer.GlobalState;
import sqlancer.Main;
import sqlancer.MainOptions;
import sqlancer.SQLConnection;
import sqlancer.SQLGlobalState;
import sqlancer.common.oracle.TestOracle;
import sqlancer.common.query.ExpectedErrors;

public abstract class NoRECBase<S extends SQLGlobalState<?, ?>>
implements TestOracle<S> {
    protected final S state;
    protected final ExpectedErrors errors = new ExpectedErrors();
    protected final Main.StateLogger logger;
    protected final MainOptions options;
    protected final SQLConnection con;
    protected String optimizedQueryString;
    protected String unoptimizedQueryString;

    protected NoRECBase(S state) {
        this.state = state;
        this.con = (SQLConnection)((GlobalState)state).getConnection();
        this.logger = ((GlobalState)state).getLogger();
        this.options = ((GlobalState)state).getOptions();
    }
}

