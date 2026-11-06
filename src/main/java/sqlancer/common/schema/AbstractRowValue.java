/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.schema;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import sqlancer.common.schema.AbstractTable;
import sqlancer.common.schema.AbstractTableColumn;
import sqlancer.common.schema.AbstractTables;

public abstract class AbstractRowValue<T extends AbstractTables<?, C>, C extends AbstractTableColumn<?, ?>, O> {
    private final T tables;
    private final Map<C, O> values;

    protected AbstractRowValue(T tables, Map<C, O> values) {
        this.tables = tables;
        this.values = values;
    }

    public T getTable() {
        return this.tables;
    }

    public Map<C, O> getValues() {
        return this.values;
    }

    public String toString() {
        StringBuffer sb = new StringBuffer();
        int i = 0;
        for (AbstractTableColumn c : this.tables.getColumns()) {
            if (i++ != 0) {
                sb.append(", ");
            }
            sb.append(this.values.get(c));
        }
        return sb.toString();
    }

    public String getRowValuesAsString() {
        List columnsToCheck = this.tables.getColumns();
        return this.getRowValuesAsString(columnsToCheck);
    }

    public String getRowValuesAsString(List<C> columnsToCheck) {
        StringBuilder sb = new StringBuilder();
        Map<C, O> expectedValues = this.getValues();
        for (int i = 0; i < columnsToCheck.size(); ++i) {
            if (i != 0) {
                sb.append(", ");
            }
            O expectedColumnValue = expectedValues.get(columnsToCheck.get(i));
            sb.append(expectedColumnValue);
        }
        return sb.toString();
    }

    public String asStringGroupedByTables() {
        StringBuilder sb = new StringBuilder();
        List<C> columnList = this.getValues().keySet().stream().collect(Collectors.toList());
        List<? extends AbstractTable<?, ?, ?>> tableList = columnList.stream().map(c -> c.getTable()).distinct().sorted().collect(Collectors.toList());
        for (int j = 0; j < tableList.size(); ++j) {
            if (j != 0) {
                sb.append("\n");
            }
            AbstractTable t = (AbstractTable)tableList.get(j);
            sb.append("-- ").append(t.getName()).append("\n");
            List<C> columnsForTable = columnList.stream().filter(c -> c.getTable().equals(t)).collect(Collectors.toList());
            for (int i = 0; i < columnsForTable.size(); ++i) {
                if (i != 0) {
                    sb.append("\n");
                }
                sb.append("--\t");
                sb.append(columnsForTable.get(i));
                sb.append("=");
                sb.append(this.getValues().get(columnsForTable.get(i)));
            }
        }
        return sb.toString();
    }
}

