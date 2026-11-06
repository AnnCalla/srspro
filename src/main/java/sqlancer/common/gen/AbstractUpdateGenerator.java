/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.gen;

import java.util.List;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.schema.AbstractTableColumn;

public abstract class AbstractUpdateGenerator<C extends AbstractTableColumn<?, ?>> {
    protected final ExpectedErrors errors = new ExpectedErrors();
    protected StringBuilder sb = new StringBuilder();

    protected void updateColumns(List<C> columns) {
        for (int nrColumn = 0; nrColumn < columns.size(); ++nrColumn) {
            if (nrColumn != 0) {
                this.sb.append(", ");
            }
            this.sb.append((columns.get(nrColumn)).getName());
            this.sb.append("=");
            this.updateValue(columns.get(nrColumn));
        }
    }

    protected abstract void updateValue(C var1);
}

