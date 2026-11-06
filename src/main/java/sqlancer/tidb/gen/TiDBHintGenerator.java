/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.gen;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.tidb.TiDBSchema;
import sqlancer.tidb.ast.TiDBSelect;
import sqlancer.tidb.ast.TiDBText;

public class TiDBHintGenerator {
    private final TiDBSelect select;
    private final List<TiDBSchema.TiDBTable> tables;
    private final StringBuilder sb = new StringBuilder();

    public TiDBHintGenerator(TiDBSelect select, List<TiDBSchema.TiDBTable> tables) {
        this.select = select;
        this.tables = tables;
    }

    public static void generateHints(TiDBSelect select, List<TiDBSchema.TiDBTable> tables) {
        new TiDBHintGenerator(select, tables).randomHint();
    }

    public static List<TiDBText> generateAllHints(TiDBSelect select, List<TiDBSchema.TiDBTable> tables) {
        TiDBHintGenerator generator = new TiDBHintGenerator(select, tables);
        return generator.allHints();
    }

    private void randomHint() {
        TiDBSchema.TiDBTable table = Randomly.fromList(this.tables);
        IndexHint chosenhint = Randomly.fromOptions(IndexHint.values());
        this.generate(table, chosenhint);
    }

    private List<TiDBText> allHints() {
        ArrayList<TiDBText> results = new ArrayList<TiDBText>();
        IndexHint[] values = IndexHint.values();
        ArrayList<IndexHint> availableHints = new ArrayList<IndexHint>(Arrays.asList(values));
        for (IndexHint hint : availableHints) {
            try {
                TiDBText generatedHint = this.generate(Randomly.fromList(this.tables), hint);
                results.add(generatedHint);
            }
            catch (IgnoreMeException e) {}
        }
        return results;
    }

    private TiDBText generate(TiDBSchema.TiDBTable table, IndexHint chosenhint) {
        this.sb.setLength(0);
        switch (chosenhint) {
            case MERGE_JOIN: {
                this.tablesHint("MERGE_JOIN");
                break;
            }
            case INL_JOIN: {
                this.tablesHint("INL_JOIN");
                break;
            }
            case INL_HASH_JOIN: {
                this.tablesHint("INL_HASH_JOIN");
                break;
            }
            case INL_MERGE_JOIN: {
                this.tablesHint("INL_MERGE_JOIN");
                break;
            }
            case HASH_JOIN: {
                this.tablesHint("HASH_JOIN");
                break;
            }
            case READ_FROM_TIKV: {
                this.storageHint("READ_FROM_STORAGE(TIKV");
                break;
            }
            case READ_FROM_TIFLASH: {
                this.storageHint("READ_FROM_STORAGE(TIFLASH");
                break;
            }
            case HASH_AGG: {
                this.sb.append("HASH_AGG()");
                break;
            }
            case STREAM_AGG: {
                this.sb.append("STREAM_AGG()");
                break;
            }
            case MPP_1PHASE_AGG: {
                this.sb.append("MPP_1PHASE_AGG()");
                break;
            }
            case MPP_2PHASE_AGG: {
                this.sb.append("MPP_2PHASE_AGG()");
                break;
            }
            case LIMIT_TO_COP: {
                this.sb.append("LIMIT_TO_COP()");
                break;
            }
            case USE_INDEX: {
                this.indexesHint("USE_INDEX");
                break;
            }
            case IGNORE_INDEX: {
                this.indexesHint("IGNORE_INDEX");
                break;
            }
            case AGG_TO_COP: {
                this.sb.append("AGG_TO_COP()");
                break;
            }
            case SHUFFLE_JOIN: {
                this.twoTablesHint("SHUFFLE_JOIN", table);
                break;
            }
            case USE_INDEX_MERGE: {
                if (Randomly.getBoolean()) {
                    if (table.hasIndexes()) {
                        this.tablesHint("USE_INDEX_MERGE");
                        break;
                    }
                    throw new IgnoreMeException();
                }
                this.twoTablesHint("USE_INDEX_MERGE", table);
                break;
            }
            case NO_INDEX_MERGE: {
                this.sb.append("NO_INDEX_MERGE()");
                break;
            }
            case USE_TOJA: {
                this.sb.append("USE_TOJA(");
                this.sb.append(Randomly.getBoolean());
                this.sb.append(")");
                break;
            }
            case HASH_JOIN_BUILD: {
                this.tablesHint("HASH_JOIN_BUILD");
                break;
            }
            case HASH_JOIN_PROBE: {
                this.tablesHint("HASH_JOIN_PROBE");
                break;
            }
            case BROADCAST_JOIN: {
                this.twoTablesHint("BROADCAST_JOIN", table);
                break;
            }
            default: {
                throw new AssertionError();
            }
        }
        TiDBText hint = new TiDBText(this.sb.toString());
        this.select.setHint(hint);
        return hint;
    }

    private void indexesHint(String string) {
        this.sb.append(string);
        this.sb.append("(");
        TiDBSchema.TiDBTable table = Randomly.fromList(this.tables);
        List allIndexes = table.getIndexes();
        if (allIndexes.isEmpty()) {
            throw new IgnoreMeException();
        }
        List<sqlancer.common.schema.TableIndex> indexSubset = Randomly.nonEmptySubset(allIndexes);
        this.sb.append(table.getName());
        this.sb.append(", ");
        this.sb.append(indexSubset.stream().map(i -> i.getIndexName()).distinct().collect(Collectors.joining(", ")));
        this.sb.append(")");
    }

    private void tablesHint(String string) {
        this.sb.append(string);
        this.sb.append("(");
        this.appendTables();
        this.sb.append(")");
    }

    private void storageHint(String string) {
        this.sb.append(string);
        this.sb.append("[");
        this.appendTables();
        this.sb.append("])");
    }

    private void twoTablesHint(String string, TiDBSchema.TiDBTable table) {
        if (!table.hasIndexes()) {
            throw new IgnoreMeException();
        }
        this.sb.append(string);
        this.sb.append("(");
        this.sb.append(table.getName());
        this.sb.append(", ");
        List<sqlancer.common.schema.TableIndex> indexes = Randomly.nonEmptySubset(table.getIndexes());
        this.sb.append(indexes.stream().map(i -> i.getIndexName()).collect(Collectors.joining(", ")));
        this.sb.append(")");
    }

    private void appendTables() {
        List<TiDBSchema.TiDBTable> tableSubset = Randomly.nonEmptySubset(this.tables);
        this.sb.append(tableSubset.stream().map(t -> t.getName()).collect(Collectors.joining(", ")));
    }

    static enum IndexHint {
        MERGE_JOIN,
        INL_JOIN,
        INL_HASH_JOIN,
        INL_MERGE_JOIN,
        HASH_JOIN,
        READ_FROM_TIKV,
        READ_FROM_TIFLASH,
        HASH_AGG,
        STREAM_AGG,
        USE_INDEX,
        IGNORE_INDEX,
        AGG_TO_COP,
        USE_INDEX_MERGE,
        NO_INDEX_MERGE,
        USE_TOJA,
        HASH_JOIN_BUILD,
        HASH_JOIN_PROBE,
        MPP_1PHASE_AGG,
        MPP_2PHASE_AGG,
        LIMIT_TO_COP,
        SHUFFLE_JOIN,
        BROADCAST_JOIN;

    }
}

