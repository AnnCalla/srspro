/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.gen.ddl;

import java.util.ArrayList;
import java.util.Arrays;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.common.DBMSCommon;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.sqlite3.SQLite3GlobalState;
import sqlancer.sqlite3.SQLite3Options;
import sqlancer.sqlite3.schema.SQLite3Schema;

public class SQLite3CreateVirtualFTSTableGenerator {
    private final String tableName;
    private final Randomly r;
    private final StringBuilder sb = new StringBuilder();

    public SQLite3CreateVirtualFTSTableGenerator(String tableName, Randomly r) {
        this.tableName = tableName;
        this.r = r;
    }

    public static SQLQueryAdapter createRandomTableStatement(SQLite3GlobalState globalState) {
        if (((SQLite3Schema)globalState.getSchema()).getTables().getTables().size() > ((SQLite3Options)globalState.getDbmsSpecificOptions()).maxNumTables) {
            throw new IgnoreMeException();
        }
        return SQLite3CreateVirtualFTSTableGenerator.createTableStatement(((SQLite3Schema)globalState.getSchema()).getFreeVirtualTableName(), globalState.getRandomly());
    }

    public static SQLQueryAdapter createTableStatement(String tableName, Randomly r) {
        return new SQLite3CreateVirtualFTSTableGenerator(tableName, r).create();
    }

    public SQLQueryAdapter create() {
        this.sb.append("CREATE VIRTUAL TABLE ");
        this.sb.append(this.tableName);
        this.sb.append(" USING ");
        if (Randomly.getBoolean()) {
            this.createFts4Table();
        } else {
            this.createFts5Table();
        }
        return new SQLQueryAdapter(this.sb.toString(), ExpectedErrors.from("unrecognized parameter", "unknown tokenizer: ascii"), true);
    }

    private void createFts4Table() {
        this.createTable("fts4", () -> {
            if (Randomly.getBoolean()) {
                this.sb.append(" UNINDEXED");
            }
        }, () -> {
            ArrayList<Fts4Options> possibleActions = new ArrayList<Fts4Options>(Arrays.asList(Fts4Options.values()));
            block9: for (int i = 0; i < Randomly.smallNumber(); ++i) {
                this.sb.append(", ");
                Fts4Options option = Randomly.fromList(possibleActions);
                switch (option) {
                    case COMPRESS: {
                        this.sb.append("compress=likely, uncompress=likely");
                        continue block9;
                    }
                    case MATCHINFO: {
                        this.sb.append("matchinfo=fts3");
                        continue block9;
                    }
                    case TOKENIZE: {
                        this.sb.append("tokenize=");
                        this.sb.append(Randomly.fromOptions("simple", "porter", "unicode61"));
                        possibleActions.remove((Object)Fts4Options.TOKENIZE);
                        continue block9;
                    }
                    case PREFIX: {
                        this.sb.append("prefix=");
                        this.sb.append(this.r.getInteger(1, 999));
                        this.sb.append("");
                        continue block9;
                    }
                    case ORDER: {
                        this.sb.append("order=");
                        this.sb.append(Randomly.fromOptions("ASC", "DESC"));
                        continue block9;
                    }
                    case LANGUAGEID: {
                        this.sb.append("languageid=\"lid\"");
                        continue block9;
                    }
                    case NOT_INDEXED: {
                        this.sb.append("notindexed=c0");
                        continue block9;
                    }
                    default: {
                        throw new AssertionError();
                    }
                }
            }
        });
    }

    private void prefix() {
        this.sb.append("prefix = ");
        this.sb.append(this.r.getInteger(1, 999));
    }

    private void createFts5Table() throws AssertionError {
        this.createTable("fts5", () -> {
            if (Randomly.getBoolean()) {
                this.sb.append(" UNINDEXED");
            }
        }, () -> {
            ArrayList<Fts5Options> possibleActions = new ArrayList<Fts5Options>(Arrays.asList(Fts5Options.values()));
            block7: for (int i = 0; i < Randomly.smallNumber(); ++i) {
                Fts5Options option = Randomly.fromList(possibleActions);
                this.sb.append(", ");
                switch (option) {
                    case COLUMNSIZE: {
                        if (!Randomly.getBoolean()) continue block7;
                        this.sb.append(", columnsize=");
                        this.sb.append(Randomly.fromOptions(0, 1));
                        continue block7;
                    }
                    case DETAIL: {
                        this.sb.append("detail=");
                        this.sb.append(Randomly.fromOptions("full", "column", "none"));
                        continue block7;
                    }
                    case PREFIX: {
                        this.prefix();
                        continue block7;
                    }
                    case TOKENIZE: {
                        this.sb.append("tokenize = ");
                        this.sb.append("\"");
                        String tokenizer = Randomly.fromOptions("porter ascii", "porter", "unicode61", "ascii");
                        this.sb.append(tokenizer);
                        if (tokenizer.contentEquals("unicode61")) {
                            if (Randomly.getBoolean()) {
                                this.sb.append(" remove_diacritics ");
                                this.sb.append(Randomly.fromOptions(0, 1, 2));
                            }
                            if (Randomly.getBoolean()) {
                                this.sb.append(" tokenchars ");
                                this.getString();
                            }
                            if (Randomly.getBoolean()) {
                                this.sb.append(" separators ");
                                this.getString();
                            }
                        }
                        this.sb.append("\"");
                        possibleActions.remove((Object)Fts5Options.TOKENIZE);
                        continue block7;
                    }
                    case CONTENTLESS: {
                        this.sb.append("content=''");
                        possibleActions.remove((Object)Fts5Options.CONTENTLESS);
                        continue block7;
                    }
                    default: {
                        throw new AssertionError((Object)option);
                    }
                }
            }
        });
    }

    private void getString() {
        this.sb.append("'");
        this.sb.append(this.r.getString().replace("'", "''").replace("\"", "\"\""));
        this.sb.append("'");
    }

    private void createTable(String ftsVersion, Ac columnAction, Ac tableAction) {
        this.sb.append(ftsVersion);
        this.sb.append("(");
        for (int i = 0; i < 1 + Randomly.smallNumber(); ++i) {
            if (i != 0) {
                this.sb.append(", ");
            }
            this.sb.append(DBMSCommon.createColumnName(i));
            columnAction.action();
        }
        tableAction.action();
        this.sb.append(")");
    }

    public static interface Ac {
        public void action();
    }

    private static enum Fts4Options {
        MATCHINFO,
        TOKENIZE,
        PREFIX,
        ORDER,
        LANGUAGEID,
        COMPRESS,
        NOT_INDEXED;

    }

    private static enum Fts5Options {
        PREFIX,
        TOKENIZE,
        COLUMNSIZE,
        DETAIL,
        CONTENTLESS;

    }
}

