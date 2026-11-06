/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.ast;

import sqlancer.cockroachdb.ast.CockroachDBExpression;
import sqlancer.common.ast.SelectBase;

public class CockroachDBSelect
extends SelectBase<CockroachDBExpression>
implements CockroachDBExpression {
    private boolean isDistinct;

    public boolean isDistinct() {
        return this.isDistinct;
    }

    public void setDistinct(boolean isDistinct) {
        this.isDistinct = isDistinct;
    }
}

