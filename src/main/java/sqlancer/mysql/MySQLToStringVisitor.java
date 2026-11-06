/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql;

import java.util.List;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.common.visitor.ToStringVisitor;
import sqlancer.mysql.MySQLVisitor;
import sqlancer.mysql.ast.MySQLBetweenOperation;
import sqlancer.mysql.ast.MySQLBinaryComparisonOperation;
import sqlancer.mysql.ast.MySQLBinaryLogicalOperation;
import sqlancer.mysql.ast.MySQLBinaryOperation;
import sqlancer.mysql.ast.MySQLCastOperation;
import sqlancer.mysql.ast.MySQLCollate;
import sqlancer.mysql.ast.MySQLColumnReference;
import sqlancer.mysql.ast.MySQLComputableFunction;
import sqlancer.mysql.ast.MySQLConstant;
import sqlancer.mysql.ast.MySQLExists;
import sqlancer.mysql.ast.MySQLExpression;
import sqlancer.mysql.ast.MySQLInOperation;
import sqlancer.mysql.ast.MySQLJoin;
import sqlancer.mysql.ast.MySQLOrderByTerm;
import sqlancer.mysql.ast.MySQLSelect;
import sqlancer.mysql.ast.MySQLStringExpression;
import sqlancer.mysql.ast.MySQLTableReference;
import sqlancer.mysql.ast.MySQLText;
import sqlancer.mysql.ast.MySQLUnaryPostfixOperation;

public class MySQLToStringVisitor
extends ToStringVisitor<MySQLExpression>
implements MySQLVisitor {
    int ref;

    @Override
    public void visitSpecific(MySQLExpression expr) {
        MySQLVisitor.super.visit(expr);
    }

    @Override
    public void visit(MySQLSelect s) {
        int i;
        this.sb.append("SELECT ");
        switch (s.getFromOptions()) {
            case DISTINCT: {
                this.sb.append("DISTINCT ");
                break;
            }
            case ALL: {
                this.sb.append(Randomly.fromOptions("ALL ", ""));
                break;
            }
            case DISTINCTROW: {
                this.sb.append("DISTINCTROW ");
                break;
            }
            default: {
                throw new AssertionError();
            }
        }
        this.sb.append(s.getModifiers().stream().collect(Collectors.joining(" ")));
        if (s.getModifiers().size() > 0) {
            this.sb.append(" ");
        }
        if (s.getFetchColumns() == null) {
            this.sb.append("*");
        } else {
            for (i = 0; i < s.getFetchColumns().size(); ++i) {
                if (i != 0) {
                    this.sb.append(", ");
                }
                this.visit((MySQLExpression)s.getFetchColumns().get(i));
                this.sb.append(" AS ");
                this.sb.append("ref");
                this.sb.append(this.ref++);
            }
        }
        this.sb.append(" FROM ");
        for (i = 0; i < s.getFromList().size(); ++i) {
            if (i != 0) {
                this.sb.append(", ");
            }
            this.visit((MySQLExpression)s.getFromList().get(i));
        }
        for (MySQLExpression j : s.getJoinList()) {
            this.visit(j);
        }
        if (s.getWhereClause() != null) {
            MySQLExpression whereClause = (MySQLExpression)s.getWhereClause();
            this.sb.append(" WHERE ");
            this.visit(whereClause);
        }
        if (s.getGroupByExpressions() != null && s.getGroupByExpressions().size() > 0) {
            this.sb.append(" ");
            this.sb.append("GROUP BY ");
            List groupBys = s.getGroupByExpressions();
            for (int i2 = 0; i2 < groupBys.size(); ++i2) {
                if (i2 != 0) {
                    this.sb.append(", ");
                }
                this.visit((MySQLExpression)groupBys.get(i2));
            }
        }
        if (s.getHavingClause() != null) {
            MySQLExpression havingClause = (MySQLExpression)s.getHavingClause();
            this.sb.append(" HAVING ");
            this.visit(havingClause);
        }
        if (!s.getOrderByClause().isEmpty()) {
            this.sb.append(" ORDER BY ");
            List orderBys = s.getOrderByClause();
            for (int i3 = 0; i3 < orderBys.size(); ++i3) {
                if (i3 != 0) {
                    this.sb.append(", ");
                }
                this.visit((MySQLExpression)s.getOrderByClause().get(i3));
            }
        }
        if (s.getLimitClause() != null) {
            this.sb.append(" LIMIT ");
            this.visit((MySQLExpression)s.getLimitClause());
        }
        if (s.getOffsetClause() != null) {
            this.sb.append(" OFFSET ");
            this.visit((MySQLExpression)s.getOffsetClause());
        }
    }

    @Override
    public void visit(MySQLConstant constant) {
        this.sb.append(constant.getTextRepresentation());
    }

    @Override
    public String get() {
        return this.sb.toString();
    }

    @Override
    public void visit(MySQLColumnReference column) {
        this.sb.append(column.getColumn().getFullQualifiedName());
    }

    @Override
    public void visit(MySQLUnaryPostfixOperation op) {
        this.sb.append("(");
        this.visit(op.getExpression());
        this.sb.append(")");
        this.sb.append(" IS ");
        if (op.isNegated()) {
            this.sb.append("NOT ");
        }
        switch (op.getOperator()) {
            case IS_FALSE: {
                this.sb.append("FALSE");
                break;
            }
            case IS_NULL: {
                if (Randomly.getBoolean()) {
                    this.sb.append("UNKNOWN");
                    break;
                }
                this.sb.append("NULL");
                break;
            }
            case IS_TRUE: {
                this.sb.append("TRUE");
                break;
            }
            default: {
                throw new AssertionError(op);
            }
        }
    }

    @Override
    public void visit(MySQLComputableFunction f) {
        this.sb.append(f.getFunction().getName());
        this.sb.append("(");
        for (int i = 0; i < f.getArguments().length; ++i) {
            if (i != 0) {
                this.sb.append(", ");
            }
            this.visit(f.getArguments()[i]);
        }
        this.sb.append(")");
    }

    @Override
    public void visit(MySQLBinaryLogicalOperation op) {
        this.sb.append("(");
        this.visit(op.getLeft());
        this.sb.append(")");
        this.sb.append(" ");
        this.sb.append(op.getTextRepresentation());
        this.sb.append(" ");
        this.sb.append("(");
        this.visit(op.getRight());
        this.sb.append(")");
    }

    @Override
    public void visit(MySQLBinaryComparisonOperation op) {
        this.sb.append("(");
        this.visit(op.getLeft());
        this.sb.append(") ");
        this.sb.append(op.getOp().getTextRepresentation());
        this.sb.append(" (");
        this.visit(op.getRight());
        this.sb.append(")");
    }

    @Override
    public void visit(MySQLCastOperation op) {
        this.sb.append("CAST(");
        this.visit(op.getExpr());
        this.sb.append(" AS ");
        this.sb.append((Object)op.getType());
        this.sb.append(")");
    }

    @Override
    public void visit(MySQLInOperation op) {
        this.sb.append("(");
        this.visit(op.getExpr());
        this.sb.append(")");
        if (!op.isTrue()) {
            this.sb.append(" NOT");
        }
        this.sb.append(" IN ");
        this.sb.append("(");
        for (int i = 0; i < op.getListElements().size(); ++i) {
            if (i != 0) {
                this.sb.append(", ");
            }
            this.visit(op.getListElements().get(i));
        }
        this.sb.append(")");
    }

    @Override
    public void visit(MySQLBinaryOperation op) {
        this.sb.append("(");
        this.visit(op.getLeft());
        this.sb.append(") ");
        this.sb.append(op.getOp().getTextRepresentation());
        this.sb.append(" (");
        this.visit(op.getRight());
        this.sb.append(")");
    }

    @Override
    public void visit(MySQLOrderByTerm op) {
        this.visit(op.getExpr());
        this.sb.append(" ");
        this.sb.append(op.getOrder() == MySQLOrderByTerm.MySQLOrder.ASC ? "ASC" : "DESC");
    }

    @Override
    public void visit(MySQLExists op) {
        this.sb.append(" EXISTS (");
        this.visit(op.getExpr());
        this.sb.append(")");
    }

    @Override
    public void visit(MySQLStringExpression op) {
        this.sb.append(op.getStr());
    }

    @Override
    public void visit(MySQLBetweenOperation op) {
        this.sb.append("(");
        this.visit(op.getExpr());
        this.sb.append(") BETWEEN (");
        this.visit(op.getLeft());
        this.sb.append(") AND (");
        this.visit(op.getRight());
        this.sb.append(")");
    }

    @Override
    public void visit(MySQLTableReference ref) {
        this.sb.append(ref.getTable().getName());
    }

    @Override
    public void visit(MySQLCollate collate) {
        this.sb.append("(");
        this.visit((MySQLExpression)collate.getExpression());
        this.sb.append(" ");
        this.sb.append(collate.getOperatorRepresentation());
        this.sb.append(")");
    }

    @Override
    public void visit(MySQLJoin join) {
        this.sb.append(" ");
        switch (join.getType()) {
            case NATURAL: {
                this.sb.append("NATURAL ");
                this.sb.append("JOIN ");
                this.sb.append(join.getTable().getName());
                break;
            }
            case INNER: {
                this.sb.append("INNER ");
                this.sb.append("JOIN ");
                this.sb.append(join.getTable().getName());
                this.sb.append(" ON ");
                this.visit(join.getOnClause());
                break;
            }
            case STRAIGHT: {
                this.sb.append("STRAIGHT_");
                this.sb.append("JOIN ");
                this.sb.append(join.getTable().getName());
                this.sb.append(" ON ");
                this.visit(join.getOnClause());
                break;
            }
            case LEFT: {
                this.sb.append("LEFT ");
                this.sb.append("JOIN ");
                this.sb.append(join.getTable().getName());
                this.sb.append(" ON ");
                this.visit(join.getOnClause());
                break;
            }
            case RIGHT: {
                this.sb.append("RIGHT ");
                this.sb.append("JOIN ");
                this.sb.append(join.getTable().getName());
                this.sb.append(" ON ");
                this.visit(join.getOnClause());
                break;
            }
            case CROSS: {
                this.sb.append("CROSS ");
                this.sb.append("JOIN ");
                this.sb.append(join.getTable().getName());
                if (join.getOnClause() == null) break;
                this.sb.append(" ON ");
                this.visit(join.getOnClause());
                break;
            }
            case ANTI: {
                this.sb.append(" WHERE");
                this.sb.append(" NOT EXISTS");
                this.sb.append(" (SELECT 1 FROM ");
                this.sb.append(join.getTable().getName());
                this.sb.append(" WHERE ");
                this.visit(join.getOnClause());
                this.sb.append(")");
                break;
            }
            case SEMI: {
                this.sb.append(" WHERE");
                this.sb.append(" EXISTS");
                this.sb.append(" (SELECT 1 FROM ");
                this.sb.append(join.getTable().getName());
                this.sb.append(" WHERE ");
                this.visit(join.getOnClause());
                this.sb.append(")");
                break;
            }
            default: {
                throw new AssertionError((Object)join.getType());
            }
        }
    }

    @Override
    public void visit(MySQLText text) {
        this.sb.append(text.getText());
    }
}

