/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mariadb.ast;

import java.util.ArrayList;
import java.util.List;
import sqlancer.common.ast.SelectBase;
import sqlancer.mariadb.ast.MariaDBExpression;

public class MariaDBSelect
extends SelectBase<MariaDBExpression>
implements MariaDBExpression {
    private List<MariaDBExpression> columns = new ArrayList<MariaDBExpression>();
    private MariaDBSelectType selectType = MariaDBSelectType.ALL;
    private MariaDBExpression whereCondition;

    public void setGroupByClause(List<MariaDBExpression> groupBys) {
        this.setGroupByExpressions(groupBys);
    }

    @Override
    public void setFetchColumns(List<MariaDBExpression> columns) {
        this.columns = columns;
    }

    public void setSelectType(MariaDBSelectType selectType) {
        this.selectType = selectType;
    }

    @Override
    public void setWhereClause(MariaDBExpression whereCondition) {
        this.whereCondition = whereCondition;
    }

    public List<MariaDBExpression> getColumns() {
        return this.columns;
    }

    public List<MariaDBExpression> getGroupBys() {
        return this.getGroupByExpressions();
    }

    public MariaDBSelectType getSelectType() {
        return this.selectType;
    }

    public MariaDBExpression getWhereCondition() {
        return this.whereCondition;
    }

    public static enum MariaDBSelectType {
        ALL,
        DISTINCT,
        DISTINCTROW;

    }
}

