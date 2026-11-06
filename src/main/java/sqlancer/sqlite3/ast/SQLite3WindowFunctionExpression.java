/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.ast;

import java.util.ArrayList;
import java.util.List;
import sqlancer.Randomly;
import sqlancer.sqlite3.ast.SQLite3Expression;
import sqlancer.sqlite3.schema.SQLite3Schema;

public class SQLite3WindowFunctionExpression
extends SQLite3Expression {
    private final SQLite3Expression baseWindowFunction;
    private List<SQLite3Expression> partitionBy = new ArrayList<SQLite3Expression>();
    private List<SQLite3Expression> orderBy = new ArrayList<SQLite3Expression>();
    private SQLite3Expression filterClause;
    private SQLite3Expression frameSpec;
    private SQLite3FrameSpecExclude exclude;
    private SQLite3FrameSpecKind frameSpecKind;

    public SQLite3WindowFunctionExpression(SQLite3Expression baseWindowFunction) {
        this.baseWindowFunction = baseWindowFunction;
    }

    public SQLite3Expression getBaseWindowFunction() {
        return this.baseWindowFunction;
    }

    public List<SQLite3Expression> getPartitionBy() {
        return this.partitionBy;
    }

    public void setPartitionBy(List<SQLite3Expression> partitionBy) {
        this.partitionBy = partitionBy;
    }

    public List<SQLite3Expression> getOrderBy() {
        return this.orderBy;
    }

    public void setOrderBy(List<SQLite3Expression> orderBy) {
        this.orderBy = orderBy;
    }

    @Override
    public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
        return null;
    }

    public SQLite3Expression getFilterClause() {
        return this.filterClause;
    }

    public void setFilterClause(SQLite3Expression filterClause) {
        this.filterClause = filterClause;
    }

    public SQLite3Expression getFrameSpec() {
        return this.frameSpec;
    }

    public void setFrameSpec(SQLite3Expression frameSpec) {
        this.frameSpec = frameSpec;
    }

    public SQLite3FrameSpecExclude getExclude() {
        return this.exclude;
    }

    public void setExclude(SQLite3FrameSpecExclude exclude) {
        this.exclude = exclude;
    }

    public SQLite3FrameSpecKind getFrameSpecKind() {
        return this.frameSpecKind;
    }

    public void setFrameSpecKind(SQLite3FrameSpecKind frameSpecKind) {
        this.frameSpecKind = frameSpecKind;
    }

    public static enum SQLite3FrameSpecKind {
        RANGE,
        ROWS,
        GROUPS;


        public static SQLite3FrameSpecKind getRandom() {
            return Randomly.fromOptions(SQLite3FrameSpecKind.values());
        }
    }

    public static enum SQLite3FrameSpecExclude {
        EXCLUDE_NO_OTHERS("EXCLUDE NO OTHERS"),
        EXCLUDE_CURRENT_ROW("EXCLUDE CURRENT ROW"),
        EXCLUDE_GROUP("EXCLUDE GROUP"),
        EXCLUDE_TIES("EXCLUDE TIES");

        private final String s;

        private SQLite3FrameSpecExclude(String s) {
            this.s = s;
        }

        public static SQLite3FrameSpecExclude getRandom() {
            return Randomly.fromOptions(SQLite3FrameSpecExclude.values());
        }

        public String getString() {
            return this.s;
        }
    }

    public static class SQLite3WindowFunctionFrameSpecBetween
    extends SQLite3Expression {
        private final SQLite3WindowFunctionFrameSpecTerm left;
        private final SQLite3WindowFunctionFrameSpecTerm right;

        public SQLite3WindowFunctionFrameSpecBetween(SQLite3WindowFunctionFrameSpecTerm left, SQLite3WindowFunctionFrameSpecTerm right) {
            this.left = left;
            this.right = right;
        }

        @Override
        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
            return null;
        }

        public SQLite3WindowFunctionFrameSpecTerm getLeft() {
            return this.left;
        }

        public SQLite3WindowFunctionFrameSpecTerm getRight() {
            return this.right;
        }
    }

    public static class SQLite3WindowFunctionFrameSpecTerm
    extends SQLite3Expression {
        private final SQLite3Expression expression;
        private final SQLite3WindowFunctionFrameSpecTermKind kind;

        public SQLite3WindowFunctionFrameSpecTerm(SQLite3Expression expression, SQLite3WindowFunctionFrameSpecTermKind kind) {
            this.expression = expression;
            this.kind = kind;
        }

        public SQLite3WindowFunctionFrameSpecTerm(SQLite3WindowFunctionFrameSpecTermKind kind) {
            this.kind = kind;
            this.expression = null;
        }

        public SQLite3Expression getExpression() {
            return this.expression;
        }

        public SQLite3WindowFunctionFrameSpecTermKind getKind() {
            return this.kind;
        }

        @Override
        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
            return null;
        }

        public static enum SQLite3WindowFunctionFrameSpecTermKind {
            UNBOUNDED_PRECEDING("UNBOUNDED PRECEDING"),
            EXPR_PRECEDING("PRECEDING"),
            CURRENT_ROW("CURRENT ROW"),
            EXPR_FOLLOWING("FOLLOWING"),
            UNBOUNDED_FOLLOWING("UNBOUNDED FOLLOWING");

            String s;

            private SQLite3WindowFunctionFrameSpecTermKind(String s) {
                this.s = s;
            }

            public String getString() {
                return this.s;
            }
        }
    }
}

