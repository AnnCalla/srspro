/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.gen;

import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;

public abstract class AbstractGenerator {
    protected final ExpectedErrors errors = new ExpectedErrors();
    protected final StringBuilder sb = new StringBuilder();
    protected boolean canAffectSchema;

    public SQLQueryAdapter getQuery() {
        this.buildStatement();
        return new SQLQueryAdapter(this.sb.toString(), this.errors, this.canAffectSchema);
    }

    public abstract void buildStatement();
}

