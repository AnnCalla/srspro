/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.ast;

import java.util.List;
import sqlancer.Randomly;
import sqlancer.common.ast.SelectBase;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.ast.PostgresExpression;
import sqlancer.postgres.ast.PostgresJoin;

public class PostgresSelect
extends SelectBase<PostgresExpression>
implements PostgresExpression {
    private SelectType selectOption = SelectType.ALL;
    private PostgresExpression distinctOnClause;
    private ForClause forClause;

    public void setSelectType(SelectType fromOptions) {
        this.setSelectOption(fromOptions);
    }

    public void setDistinctOnClause(PostgresExpression distinctOnClause) {
        if (this.selectOption != SelectType.DISTINCT) {
            throw new IllegalArgumentException();
        }
        this.distinctOnClause = distinctOnClause;
    }

    public SelectType getSelectOption() {
        return this.selectOption;
    }

    public void setSelectOption(SelectType fromOptions) {
        this.selectOption = fromOptions;
    }

    @Override
    public PostgresSchema.PostgresDataType getExpressionType() {
        return null;
    }

    public void setJoinClauses(List<PostgresJoin> joinStatements) {
    }

    public List<PostgresJoin> getJoinClauses() {
        return null;
    }

    public PostgresExpression getDistinctOnClause() {
        return this.distinctOnClause;
    }

    public void setForClause(ForClause forClause) {
        this.forClause = forClause;
    }

    public ForClause getForClause() {
        return this.forClause;
    }

    public static enum SelectType {
        DISTINCT,
        ALL;


        public static SelectType getRandom() {
            return Randomly.fromOptions(SelectType.values());
        }
    }

    public static class PostgresSubquery
    implements PostgresExpression {
        private final PostgresSelect s;
        private final String name;

        public PostgresSubquery(PostgresSelect s, String name) {
            this.s = s;
            this.name = name;
        }

        public PostgresSelect getSelect() {
            return this.s;
        }

        public String getName() {
            return this.name;
        }

        @Override
        public PostgresSchema.PostgresDataType getExpressionType() {
            return null;
        }
    }

    public static class PostgresFromTable
    implements PostgresExpression {
        private final PostgresSchema.PostgresTable t;
        private final boolean only;

        public PostgresFromTable(PostgresSchema.PostgresTable t, boolean only) {
            this.t = t;
            this.only = only;
        }

        public PostgresSchema.PostgresTable getTable() {
            return this.t;
        }

        public boolean isOnly() {
            return this.only;
        }

        @Override
        public PostgresSchema.PostgresDataType getExpressionType() {
            return null;
        }
    }

    public static enum ForClause {
        UPDATE("UPDATE"),
        NO_KEY_UPDATE("NO KEY UPDATE"),
        SHARE("SHARE"),
        KEY_SHARE("KEY SHARE");

        private final String textRepresentation;

        private ForClause(String textRepresentation) {
            this.textRepresentation = textRepresentation;
        }

        public String getTextRepresentation() {
            return this.textRepresentation;
        }

        public static ForClause getRandom() {
            return Randomly.fromOptions(ForClause.values());
        }
    }
}

