/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.duckdb;

import sqlancer.common.ast.newast.NewToStringVisitor;
import sqlancer.common.ast.newast.Node;
import sqlancer.duckdb.ast.DuckDBConstant;
import sqlancer.duckdb.ast.DuckDBExpression;
import sqlancer.duckdb.ast.DuckDBJoin;
import sqlancer.duckdb.ast.DuckDBSelect;
import sqlancer.duckdb.ast.DuckDBText;

public class DuckDBToStringVisitor
extends NewToStringVisitor<DuckDBExpression> {
    @Override
    public void visitSpecific(Node<DuckDBExpression> expr) {
        if (expr instanceof DuckDBConstant) {
            this.visit((DuckDBConstant)expr);
        } else if (expr instanceof DuckDBSelect) {
            this.visit((DuckDBSelect)expr);
        } else if (expr instanceof DuckDBJoin) {
            this.visit((DuckDBJoin)expr);
        } else if (expr instanceof DuckDBText) {
            this.visit((DuckDBText)expr);
        } else {
            throw new AssertionError(expr.getClass());
        }
    }

    private void visit(DuckDBJoin join) {
        this.sb.append(" ");
        this.sb.append((Object)join.getJoinType());
        this.sb.append(" JOIN ");
        this.visit(join.getRightTable());
        if (join.getOnClause() != null) {
            this.sb.append(" ON ");
            this.visit(join.getOnClause());
        }
    }

    private void visit(DuckDBConstant constant) {
        this.sb.append(constant.toString());
    }

    private void visit(DuckDBSelect select) {
        this.sb.append("SELECT ");
        if (select.isDistinct()) {
            this.sb.append("DISTINCT ");
        }
        this.visit(select.getFetchColumns());
        this.sb.append(" FROM ");
        this.visit(select.getFromList());
        if (!select.getJoinList().isEmpty()) {
            this.visit(select.getJoinList());
        }
        if (select.getWhereClause() != null) {
            this.sb.append(" WHERE ");
            this.visit((Node)select.getWhereClause());
        }
        if (!select.getGroupByExpressions().isEmpty()) {
            this.sb.append(" GROUP BY ");
            this.visit(select.getGroupByExpressions());
        }
        if (select.getHavingClause() != null) {
            this.sb.append(" HAVING ");
            this.visit((Node)select.getHavingClause());
        }
        if (!select.getOrderByClause().isEmpty()) {
            this.sb.append(" ORDER BY ");
            this.visit(select.getOrderByClause());
        }
        if (select.getLimitClause() != null) {
            this.sb.append(" LIMIT ");
            this.visit((Node)select.getLimitClause());
        }
        if (select.getOffsetClause() != null) {
            this.sb.append(" OFFSET ");
            this.visit((Node)select.getOffsetClause());
        }
    }

    public static String asString(Node<DuckDBExpression> expr) {
        DuckDBToStringVisitor visitor = new DuckDBToStringVisitor();
        visitor.visit(expr);
        return visitor.get();
    }

    private void visit(DuckDBText text) {
        this.sb.append(text.getString());
    }
}

