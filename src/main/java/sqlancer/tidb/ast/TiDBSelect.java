/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.ast;

import sqlancer.common.ast.SelectBase;
import sqlancer.tidb.ast.TiDBExpression;

public class TiDBSelect
extends SelectBase<TiDBExpression>
implements TiDBExpression {
    private TiDBExpression hint;
    private boolean isDistinct;

    public void setDistinct(boolean isDistinct) {
        this.isDistinct = isDistinct;
    }

    public boolean isDistinct() {
        return this.isDistinct;
    }

    public void setHint(TiDBExpression hint) {
        this.hint = hint;
    }

    public TiDBExpression getHint() {
        return this.hint;
    }
}

