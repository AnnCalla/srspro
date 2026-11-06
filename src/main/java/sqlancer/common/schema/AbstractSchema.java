/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.schema;

import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import sqlancer.GlobalState;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.common.schema.AbstractTable;

public class AbstractSchema<G extends GlobalState<?, ?, ?>, A extends AbstractTable<?, ?, G>> {
    private final List<A> databaseTables;

    public AbstractSchema(List<A> databaseTables) {
        this.databaseTables = Collections.unmodifiableList(databaseTables);
    }

    public String toString() {
        StringBuffer sb = new StringBuffer();
        for (AbstractTable t : this.getDatabaseTables()) {
            sb.append(t);
            sb.append("\n");
        }
        return sb.toString();
    }

    public A getRandomTable() {
        return (A)((AbstractTable)Randomly.fromList(this.getDatabaseTables()));
    }

    public A getRandomTableOrBailout() {
        if (this.databaseTables.isEmpty()) {
            throw new IgnoreMeException();
        }
        return (A)((AbstractTable)Randomly.fromList(this.getDatabaseTables()));
    }

    public A getRandomTable(Predicate<A> predicate) {
        return (A)((AbstractTable)Randomly.fromList(this.getDatabaseTables().stream().filter(predicate).collect(Collectors.toList())));
    }

    public A getRandomTableOrBailout(Function<A, Boolean> f) {
        List relevantTables = this.databaseTables.stream().filter(f::apply).collect(Collectors.toList());
        if (relevantTables.isEmpty()) {
            throw new IgnoreMeException();
        }
        return (A)((AbstractTable)Randomly.fromList(relevantTables));
    }

    public List<A> getDatabaseTables() {
        return this.databaseTables;
    }

    public List<A> getTables(Predicate<A> predicate) {
        return this.databaseTables.stream().filter(predicate).collect(Collectors.toList());
    }

    public List<A> getDatabaseTablesRandomSubsetNotEmpty() {
        return Randomly.nonEmptySubset(this.databaseTables);
    }

    public A getDatabaseTable(String name) {
        return (A)((AbstractTable)this.databaseTables.stream().filter(t -> t.getName().equals(name)).findAny().orElse(null));
    }

    public List<A> getViews() {
        return this.databaseTables.stream().filter(t -> t.isView()).collect(Collectors.toList());
    }

    public List<A> getDatabaseTablesWithoutViews() {
        return this.databaseTables.stream().filter(t -> !t.isView()).collect(Collectors.toList());
    }

    public A getRandomViewOrBailout() {
        if (this.getViews().isEmpty()) {
            throw new IgnoreMeException();
        }
        return (A)((AbstractTable)Randomly.fromList(this.getViews()));
    }

    public A getRandomTableNoViewOrBailout() {
        List<A> databaseTablesWithoutViews = this.getDatabaseTablesWithoutViews();
        if (databaseTablesWithoutViews.isEmpty()) {
            throw new IgnoreMeException();
        }
        return (A)((AbstractTable)Randomly.fromList(databaseTablesWithoutViews));
    }

    public String getFreeIndexName() {
        String indexName;
        boolean indexNameFound;
        int i = 0;
        if (Randomly.getBooleanWithRatherLowProbability()) {
            i = (int)Randomly.getNotCachedInteger(0, 100);
        }
        block0: do {
            indexName = String.format("i%d", i++);
            String candidateName = indexName;
            indexNameFound = false;
            for (A table : this.databaseTables) {
                if (!table.getIndexes().stream().anyMatch(ind -> ind.getIndexName().contentEquals(candidateName))) continue;
                indexNameFound = true;
                continue block0;
            }
        } while (indexNameFound);
        return indexName;
    }

    public String getFreeTableName() {
        String tableName;
        int i = 0;
        if (Randomly.getBooleanWithRatherLowProbability()) {
            i = (int)Randomly.getNotCachedInteger(0, 100);
        }
        do {
            tableName = String.format("t%d", i++);
            String candidateName = tableName;
            if (this.databaseTables.stream().noneMatch(t -> t.getName().equalsIgnoreCase(candidateName))) {
                break;
            }
        } while (true);
        return tableName;
    }

    public String getFreeViewName() {
        String tableName;
        int i = 0;
        if (Randomly.getBooleanWithRatherLowProbability()) {
            i = (int)Randomly.getNotCachedInteger(0, 100);
        }
        do {
            tableName = String.format("v%d", i++);
            String candidateName = tableName;
            if (this.databaseTables.stream().noneMatch(t -> t.getName().contentEquals(candidateName))) {
                break;
            }
        } while (true);
        return tableName;
    }

    public boolean containsTableWithZeroRows(G globalState) {
        return this.databaseTables.stream().anyMatch(t -> t.getNrRows(globalState) == 0L);
    }
}

