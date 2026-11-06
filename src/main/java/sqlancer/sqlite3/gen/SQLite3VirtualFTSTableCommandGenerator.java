/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.gen;

import sqlancer.Randomly;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.sqlite3.SQLite3GlobalState;
import sqlancer.sqlite3.schema.SQLite3Schema;

public class SQLite3VirtualFTSTableCommandGenerator {
    private final StringBuilder sb = new StringBuilder();
    private final SQLite3Schema s;
    private final Randomly r;
    private final ExpectedErrors errors = new ExpectedErrors();

    public static SQLQueryAdapter create(SQLite3GlobalState globalState) {
        return new SQLite3VirtualFTSTableCommandGenerator((SQLite3Schema)globalState.getSchema(), globalState.getRandomly()).generate();
    }

    public SQLite3VirtualFTSTableCommandGenerator(SQLite3Schema s, Randomly r) {
        this.s = s;
        this.r = r;
    }

    private SQLQueryAdapter generate() {
        this.errors.add("has no column named rank");
        SQLite3Schema.SQLite3Table vTable = this.s.getRandomTableOrBailout(t -> t.isVirtual() && t.getName().startsWith("vt"));
        Action a = Randomly.fromOptions(Action.values());
        switch (a) {
            case AUTOMERGE: 
            case CRISISMERGE: 
            case USER_MERGE: {
                this.sb.append("INSERT INTO ");
                this.sb.append(vTable.getName());
                if (a == Action.AUTOMERGE) {
                    if (Randomly.getBoolean()) {
                        this.sb.append(String.format("(%s, rank)", vTable.getName()));
                        this.sb.append(String.format(" VALUES('automerge', %d)", this.r.getInteger(0, 16)));
                        break;
                    }
                    this.sb.append(String.format("(%s)", vTable.getName()));
                    this.sb.append(String.format(" VALUES('automerge=%d')", this.r.getInteger(0, 16)));
                    this.errors.add("SQL logic error");
                    break;
                }
                if (a == Action.CRISISMERGE) {
                    this.sb.append(String.format("(%s, rank)", vTable.getName()));
                    this.sb.append(String.format(" VALUES('crisismerge', %d)", this.r.getLong(0L, Integer.MAX_VALUE)));
                    break;
                }
                this.sb.append(String.format("(%s, rank)", vTable.getName()));
                this.sb.append(String.format(" VALUES('usermerge', %d)", this.r.getLong(2L, 16L)));
                break;
            }
            case INTEGRITYCHECK: {
                this.sb.append(String.format("INSERT INTO %s(%s) VALUES('integrity-check');", vTable.getName(), vTable.getName()));
                break;
            }
            case MERGE: {
                if (Randomly.getBoolean()) {
                    this.sb.append(String.format("INSERT INTO %s(%s, rank) VALUES('merge', %d);\n", vTable.getName(), vTable.getName(), this.r.getInteger()));
                    break;
                }
                this.sb.append(String.format("INSERT INTO %s(%s) VALUES('merge=%d,%d');\n", vTable.getName(), vTable.getName(), this.r.getInteger(), this.r.getInteger(2, 16)));
                this.errors.add("SQL logic error");
                break;
            }
            case OPTIMIZE: {
                this.sb.append(String.format("INSERT INTO %s(%s) VALUES('optimize');", vTable.getName(), vTable.getName()));
                break;
            }
            case REBUILD: {
                this.errors.add("'rebuild' may not be used with a contentless fts5 table");
                this.sb.append(String.format("INSERT INTO %s(%s) VALUES('rebuild');", vTable.getName(), vTable.getName()));
                break;
            }
            case PGSZ: {
                this.sb.append(String.format("INSERT INTO %s(%s, rank) VALUES('pgsz', '%d');", vTable.getName(), vTable.getName(), this.r.getLong(32L, 65536L)));
                break;
            }
            case RANK: {
                this.sb.append(String.format("INSERT INTO %s(%s, rank) VALUES('rank', 'bm25(10.0, 5.0)');", vTable.getName(), vTable.getName()));
                break;
            }
            default: {
                throw new AssertionError();
            }
        }
        this.errors.add("The database file is locked");
        return new SQLQueryAdapter(this.sb.toString(), this.errors);
    }

    private static enum Action {
        AUTOMERGE,
        CRISISMERGE,
        INTEGRITYCHECK,
        MERGE,
        OPTIMIZE,
        REBUILD,
        USER_MERGE,
        PGSZ,
        RANK;

    }
}

