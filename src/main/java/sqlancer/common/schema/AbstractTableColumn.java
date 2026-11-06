/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.schema;

import sqlancer.common.schema.AbstractTable;

public class AbstractTableColumn<T extends AbstractTable<?, ?, ?>, U>
implements Comparable<AbstractTableColumn<T, U>> {
    private final String name;
    private final U type;
    private T table;

    public AbstractTableColumn(String name, T table, U type) {
        this.name = name;
        this.table = table;
        this.type = type;
    }

    public String getName() {
        return this.name;
    }

    public String getFullQualifiedName() {
        if (this.table == null) {
            return this.getName();
        }
        return ((AbstractTable)this.table).getName() + "." + this.getName();
    }

    public void setTable(T table) {
        this.table = table;
    }

    public T getTable() {
        return this.table;
    }

    public U getType() {
        return this.type;
    }

    public String toString() {
        if (this.table == null) {
            return String.format("%s: %s", this.getName(), this.getType());
        }
        return String.format("%s.%s: %s", ((AbstractTable)this.table).getName(), this.getName(), this.getType());
    }

    public boolean equals(Object obj) {
        if (!(obj instanceof AbstractTableColumn)) {
            return false;
        }
        AbstractTableColumn c = (AbstractTableColumn)obj;
        if (c.getTable() == null) {
            return this.getName().equals(c.getName());
        }
        return ((AbstractTable)this.table).getName().contentEquals(((AbstractTable)c.getTable()).getName()) && this.getName().equals(c.getName());
    }

    public int hashCode() {
        return this.getName().hashCode() + 11 * this.getType().hashCode();
    }

    @Override
    public int compareTo(AbstractTableColumn<T, U> o) {
        if (o.getTable().equals(this.getTable())) {
            return this.getName().compareTo(o.getName());
        }
        return ((AbstractTable)o.getTable()).compareTo((AbstractTable<?, ?, ?>)this.getTable());
    }
}

