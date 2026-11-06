/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.gen;

import java.util.List;
import sqlancer.Randomly;

public abstract class AbstractInsertGenerator<C> {
    protected StringBuilder sb = new StringBuilder();

    protected void insertColumns(List<C> columns) {
        for (int nrRows = 0; nrRows < Randomly.smallNumber() + 1; ++nrRows) {
            if (nrRows != 0) {
                this.sb.append(", ");
            }
            this.sb.append("(");
            for (int nrColumn = 0; nrColumn < columns.size(); ++nrColumn) {
                if (nrColumn != 0) {
                    this.sb.append(", ");
                }
                this.insertValue(columns.get(nrColumn));
            }
            this.sb.append(")");
        }
    }

    protected abstract void insertValue(C var1);
}

