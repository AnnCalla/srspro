/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.schema;

import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import sqlancer.GlobalState;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.common.schema.AbstractTableColumn;
import sqlancer.common.schema.TableIndex;

public abstract class AbstractTable<C extends AbstractTableColumn<?, ?>, I extends TableIndex, G extends GlobalState<?, ?, ?>>
implements Comparable<AbstractTable<?, ?, ?>> {
    protected static final int NO_ROW_COUNT_AVAILABLE = -1;
    protected final String name;
    private final List<C> columns;
    private final List<I> indexes;
    private final boolean isView;
    protected long rowCount = -1L;

    protected AbstractTable(String name, List<C> columns, List<I> indexes, boolean isView) {
        this.name = name;
        this.indexes = indexes;
        this.isView = isView;
        this.columns = Collections.unmodifiableList(columns);
    }

    public String getName() {
        return this.name;
    }

    @Override
    public int compareTo(AbstractTable<?, ?, ?> o) {
        return o.getName().compareTo(this.getName());
    }

    public String toString() {
        StringBuffer sb = new StringBuffer();
        sb.append(this.getName());
        sb.append("\n");
        for (AbstractTableColumn c : this.columns) {
            sb.append("\t").append(c).append("\n");
        }
        return sb.toString();
    }

    public List<I> getIndexes() {
        return this.indexes;
    }

    public List<C> getColumns() {
        return this.columns;
    }

    public String getColumnsAsString() {
        return this.columns.stream().map(c -> c.getName()).collect(Collectors.joining(", "));
    }

    public C getRandomColumn() {
        return (C)((AbstractTableColumn)Randomly.fromList(this.columns));
    }

    public C getRandomColumnOrBailout(Predicate<C> predicate) {
        List relevantColumns = this.columns.stream().filter(predicate).collect(Collectors.toList());
        if (relevantColumns.isEmpty()) {
            throw new IgnoreMeException();
        }
        return (C)((AbstractTableColumn)Randomly.fromList(relevantColumns));
    }

    public boolean hasIndexes() {
        return !this.indexes.isEmpty();
    }

    public TableIndex getRandomIndex() {
        return (TableIndex)Randomly.fromList(this.indexes);
    }

    public List<C> getRandomNonEmptyColumnSubset() {
        return Randomly.nonEmptySubset(this.getColumns());
    }

    public List<C> getRandomNonEmptyColumnSubset(int size) {
        return Randomly.nonEmptySubset(this.getColumns(), size);
    }

    public boolean isView() {
        return this.isView;
    }

    public String getFreeColumnName() {
        String columnName;
        int i = 0;
        if (Randomly.getBooleanWithRatherLowProbability()) {
            i = (int)Randomly.getNotCachedInteger(0, 100);
        }
        do {
            columnName = String.format("c%d", i++);
            String candidateName = columnName;
            if (this.columns.stream().noneMatch(t -> t.getName().contentEquals(candidateName))) {
                break;
            }
        } while (true);
        return columnName;
    }

    public void recomputeCount() {
        this.rowCount = -1L;
    }

    public abstract long getNrRows(G var1);
}

