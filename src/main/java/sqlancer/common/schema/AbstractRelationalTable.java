/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.schema;

import java.util.List;
import sqlancer.IgnoreMeException;
import sqlancer.SQLGlobalState;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.common.query.SQLancerResultSet;
import sqlancer.common.schema.AbstractTable;
import sqlancer.common.schema.AbstractTableColumn;
import sqlancer.common.schema.TableIndex;

public class AbstractRelationalTable<C extends AbstractTableColumn<?, ?>, I extends TableIndex, G extends SQLGlobalState<?, ?>>
extends AbstractTable<C, I, G> {
    public AbstractRelationalTable(String name, List<C> columns, List<I> indexes, boolean isView) {
        super(name, columns, indexes, isView);
    }

    @Override
    public long getNrRows(G globalState) {
        if (this.rowCount == -1L) {
            SQLQueryAdapter q = new SQLQueryAdapter("SELECT COUNT(*) FROM " + this.name);
            try (SQLancerResultSet query = q.executeAndGet(globalState, new String[0])) {
                if (query == null) {
                    throw new IgnoreMeException();
                }
                query.next();
                this.rowCount = query.getLong(1);
                return this.rowCount;
            } catch (Throwable error) {
                throw new IgnoreMeException();
            }
        }
        return this.rowCount;
    }
}

