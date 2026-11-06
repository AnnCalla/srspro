/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.gen;

import sqlancer.Randomly;

public class SQLite3MatchStringGenerator {
    private final Randomly r;
    private int depth;
    private final StringBuilder sb = new StringBuilder();

    public SQLite3MatchStringGenerator(Randomly r) {
        this.r = r;
        this.depth = r.getInteger(0, 10);
    }

    public static String generateMatchString(Randomly r) {
        SQLite3MatchStringGenerator gen = new SQLite3MatchStringGenerator(r);
        gen.generate();
        return gen.sb.toString();
    }

    private void generate() {
        if (this.depth == 0) {
            for (int i = 0; i < Randomly.smallNumber(); ++i) {
                if (i != 0) {
                    this.sb.append(" ");
                }
                this.sb.append(this.r.getString());
            }
        } else {
            --this.depth;
            MatchAction action = Randomly.fromOptions(MatchAction.values());
            switch (action) {
                case STRING: {
                    this.sb.append(this.r.getString());
                    this.sb.append(" ");
                    break;
                }
                case COLSPEC: {
                    this.appendColspec();
                    break;
                }
                case COLUMN: {
                    this.sb.append("c");
                    this.sb.append(Randomly.smallNumber());
                    break;
                }
                case NEAR: {
                    this.generate();
                    if (Randomly.getBoolean()) {
                        this.sb.append(" NEAR ");
                    } else {
                        this.sb.append(String.format("NEAR/%d", this.r.getInteger()));
                    }
                    this.generate();
                    break;
                }
                case LOGICAL_BINARY_OPERATOR: {
                    this.generate();
                    this.sb.append(" ");
                    this.sb.append(Randomly.fromOptions("AND", "OR", "+"));
                    this.sb.append(" ");
                    this.generate();
                    break;
                }
                case NOT: {
                    this.sb.append(Randomly.fromOptions("-", "NOT"));
                    this.sb.append(" ");
                    this.generate();
                    break;
                }
                default: {
                    throw new AssertionError();
                }
            }
        }
    }

    private void appendColspec() {
        boolean braces = Randomly.getBoolean();
        if (braces) {
            this.sb.append("{");
        }
        for (int i = 0; i < Randomly.smallNumber() + 1; ++i) {
            if (i != 0) {
                this.sb.append(", ");
            }
            this.sb.append("c");
            this.sb.append(Randomly.smallNumber());
        }
        if (braces) {
            this.sb.append("}");
        }
    }

    static enum MatchAction {
        NEAR,
        LOGICAL_BINARY_OPERATOR,
        NOT,
        COLUMN,
        COLSPEC,
        STRING;

    }
}

