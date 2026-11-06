/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.schema;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import sqlancer.common.schema.AbstractTable;
import sqlancer.common.schema.AbstractTableColumn;

public class AbstractTables<T extends AbstractTable<C, ?, ?>, C extends AbstractTableColumn<?, ?>> {
    private final List<T> tables;
    private final List<C> columns;

    public AbstractTables(List<T> tables) {
        this.tables = tables;
        this.columns = new ArrayList<C>();
        for (AbstractTable t : tables) {
            this.columns.addAll(t.getColumns());
        }
    }

    public String tableNamesAsString() {
        return this.tables.stream().map(t -> t.getName()).collect(Collectors.joining(", "));
    }

    public List<T> getTables() {
        return this.tables;
    }

    public List<C> getColumns() {
        return this.columns;
    }

    public String columnNamesAsString(Function<C, String> function) {
        return this.getColumns().stream().map(function).collect(Collectors.joining(", "));
    }
}

