/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.ast;

import sqlancer.Randomly;
import sqlancer.sqlite3.ast.SQLite3Expression;
import sqlancer.sqlite3.schema.SQLite3Schema;

public class SQLite3SetClause
extends SQLite3Expression {
    private final SQLite3Expression left;
    private final SQLite3Expression right;
    private final SQLite3ClauseType type;

    public SQLite3SetClause(SQLite3Expression left, SQLite3Expression right, SQLite3ClauseType type) {
        this.left = left;
        this.right = right;
        this.type = type;
    }

    public SQLite3Expression getLeft() {
        return this.left;
    }

    public SQLite3Expression getRight() {
        return this.right;
    }

    public SQLite3ClauseType getType() {
        return this.type;
    }

    @Override
    public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
        return null;
    }

    public static enum SQLite3ClauseType {
        UNION("UNION"),
        UNION_ALL("UNION ALL"),
        INTERSECT("INTERSECT"),
        EXCEPT("EXCEPT");

        private final String textRepresentation;

        private SQLite3ClauseType(String textRepresentation) {
            this.textRepresentation = textRepresentation;
        }

        public static SQLite3ClauseType getRandom() {
            return Randomly.fromOptions(SQLite3ClauseType.values());
        }

        public String getTextRepresentation() {
            return this.textRepresentation;
        }
    }
}

