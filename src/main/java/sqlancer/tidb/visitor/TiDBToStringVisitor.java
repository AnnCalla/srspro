/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.visitor;

import sqlancer.common.visitor.ToStringVisitor;
import sqlancer.tidb.ast.TiDBAggregate;
import sqlancer.tidb.ast.TiDBCase;
import sqlancer.tidb.ast.TiDBCastOperation;
import sqlancer.tidb.ast.TiDBColumnReference;
import sqlancer.tidb.ast.TiDBConstant;
import sqlancer.tidb.ast.TiDBExpression;
import sqlancer.tidb.ast.TiDBFunctionCall;
import sqlancer.tidb.ast.TiDBJoin;
import sqlancer.tidb.ast.TiDBSelect;
import sqlancer.tidb.ast.TiDBTableReference;
import sqlancer.tidb.ast.TiDBText;
import sqlancer.tidb.visitor.TiDBVisitor;

public class TiDBToStringVisitor
extends ToStringVisitor<TiDBExpression>
implements TiDBVisitor {
    @Override
    public void visitSpecific(TiDBExpression expr) {
        TiDBVisitor.super.visit(expr);
    }

    @Override
    public void visit(TiDBConstant c) {
        this.sb.append(c.toString());
    }

    public String getString() {
        return this.sb.toString();
    }

    @Override
    public void visit(TiDBColumnReference c) {
        if (c.getColumn().getTable() == null) {
            this.sb.append(c.getColumn().getName());
        } else {
            this.sb.append(c.getColumn().getFullQualifiedName());
        }
    }

    @Override
    public void visit(TiDBTableReference expr) {
        this.sb.append(expr.getTable().getName());
    }

    @Override
    public void visit(TiDBSelect select) {
        this.sb.append("SELECT ");
        if (select.isDistinct()) {
            this.sb.append("DISTINCT ");
        }
        if (select.getHint() != null) {
            this.sb.append("/*+ ");
            this.visit(select.getHint());
            this.sb.append("*/");
        }
        this.visit(select.getFetchColumns());
        this.sb.append(" FROM ");
        this.visit(select.getFromList());
        if (!select.getJoinList().isEmpty()) {
            this.visit(select.getJoinList());
        }
        if (select.getWhereClause() != null) {
            this.sb.append(" WHERE ");
            this.visit((TiDBExpression)select.getWhereClause());
        }
        if (select.getHavingClause() != null) {
            this.sb.append(" HAVING ");
            this.visit((TiDBExpression)select.getHavingClause());
        }
        if (!select.getOrderByClause().isEmpty()) {
            this.sb.append(" ORDER BY ");
            this.visit(select.getOrderByClause());
        }
    }

    @Override
    public void visit(TiDBFunctionCall call) {
        this.sb.append((Object)call.getFunction());
        this.sb.append("(");
        this.visit(call.getArgs());
        this.sb.append(")");
    }

    @Override
    public void visit(TiDBJoin join) {
        this.sb.append(" ");
        switch (join.getJoinType()) {
            case INNER: {
                this.sb.append("INNER JOIN ");
                this.visit(join.getRightTable());
                if (join.getOnCondition() == null) break;
                this.sb.append(" ON ");
                this.visit(join.getOnCondition());
                break;
            }
            case LEFT: {
                this.sb.append("LEFT JOIN ");
                this.visit(join.getRightTable());
                this.sb.append(" ON ");
                this.visit(join.getOnCondition());
                break;
            }
            case RIGHT: {
                this.sb.append("RIGHT JOIN ");
                this.visit(join.getRightTable());
                this.sb.append(" ON ");
                this.visit(join.getOnCondition());
                break;
            }
            case STRAIGHT: {
                this.sb.append("STRAIGHT_JOIN ");
                this.visit(join.getRightTable());
                this.sb.append(" ON ");
                this.visit(join.getOnCondition());
                break;
            }
            case NATURAL: {
                this.sb.append("NATURAL ");
                this.sb.append("JOIN ");
                this.visit(join.getRightTable());
                break;
            }
            case CROSS: {
                this.sb.append("CROSS JOIN ");
                this.visit(join.getRightTable());
                if (join.getOnCondition() == null) break;
                this.sb.append(" ON ");
                this.visit(join.getOnCondition());
                break;
            }
            case SEMI: {
                this.sb.append(" WHERE EXISTS (SELECT 1 FROM ");
                this.visit(join.getRightTable());
                this.sb.append(" WHERE ");
                this.visit(join.getOnCondition());
                this.sb.append(")");
                break;
            }
            case ANTI: {
                this.sb.append(" WHERE NOT EXISTS (SELECT 1 FROM ");
                this.visit(join.getRightTable());
                this.sb.append(" WHERE ");
                this.visit(join.getOnCondition());
                this.sb.append(")");
                break;
            }
            default: {
                throw new AssertionError();
            }
        }
    }

    @Override
    public void visit(TiDBText text) {
        this.sb.append(text.getText());
    }

    @Override
    public void visit(TiDBAggregate aggr) {
        this.sb.append(aggr.getFunction());
        this.sb.append("(");
        this.visit(aggr.getArgs());
        this.sb.append(")");
    }

    @Override
    public void visit(TiDBCastOperation cast) {
        this.sb.append("CAST(");
        this.visit(cast.getExpr());
        this.sb.append(" AS ");
        this.sb.append(cast.getType());
        this.sb.append(")");
    }

    @Override
    public void visit(TiDBCase op) {
        this.sb.append("(CASE ");
        this.visit(op.getSwitchCondition());
        for (int i = 0; i < op.getConditions().size(); ++i) {
            this.sb.append(" WHEN ");
            this.visit(op.getConditions().get(i));
            this.sb.append(" THEN ");
            this.visit(op.getExpressions().get(i));
        }
        if (op.getElseExpr() != null) {
            this.sb.append(" ELSE ");
            this.visit(op.getElseExpr());
        }
        this.sb.append(" END )");
    }
}

