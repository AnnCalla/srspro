/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mariadb.ast;

import java.util.List;
import sqlancer.mariadb.ast.MariaDBAggregate;
import sqlancer.mariadb.ast.MariaDBBinaryOperator;
import sqlancer.mariadb.ast.MariaDBColumnName;
import sqlancer.mariadb.ast.MariaDBConstant;
import sqlancer.mariadb.ast.MariaDBExpression;
import sqlancer.mariadb.ast.MariaDBFunction;
import sqlancer.mariadb.ast.MariaDBInOperation;
import sqlancer.mariadb.ast.MariaDBJoin;
import sqlancer.mariadb.ast.MariaDBPostfixUnaryOperation;
import sqlancer.mariadb.ast.MariaDBSelect;
import sqlancer.mariadb.ast.MariaDBTableReference;
import sqlancer.mariadb.ast.MariaDBText;
import sqlancer.mariadb.ast.MariaDBUnaryPrefixOperation;
import sqlancer.mariadb.ast.MariaDBVisitor;

public class MariaDBStringVisitor
extends MariaDBVisitor {
    private final StringBuilder sb = new StringBuilder();

    @Override
    public void visit(MariaDBConstant c) {
        this.sb.append(c.toString());
    }

    public String getString() {
        return this.sb.toString();
    }

    @Override
    public void visit(MariaDBPostfixUnaryOperation op) {
        this.sb.append("(");
        this.visit(op.getRandomWhereCondition());
        this.sb.append(" ");
        this.sb.append(op.getOperator().getTextRepresentation());
        this.sb.append(")");
    }

    @Override
    public void visit(MariaDBColumnName c) {
        this.sb.append(c.getColumn().getFullQualifiedName());
    }

    @Override
    public void visit(MariaDBSelect s) {
        this.sb.append("SELECT ");
        switch (s.getSelectType()) {
            case DISTINCT: {
                this.sb.append("DISTINCT ");
                break;
            }
            case ALL: {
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
        int i = 0;
        for (MariaDBExpression column : s.getColumns()) {
            if (i++ != 0) {
                this.sb.append(", ");
            }
            this.visit(column);
        }
        this.sb.append(" FROM ");
        for (int j = 0; j < s.getFromList().size(); ++j) {
            if (j != 0) {
                this.sb.append(", ");
            }
            this.visit((MariaDBExpression)s.getFromList().get(j));
        }
        for (MariaDBExpression j : s.getJoinList()) {
            this.visit(j);
        }
        if (s.getWhereCondition() != null) {
            this.sb.append(" WHERE ");
            this.visit(s.getWhereCondition());
        }
        if (s.getGroupBys().size() != 0) {
            this.sb.append(" GROUP BY ");
            for (i = 0; i < s.getGroupBys().size(); ++i) {
                if (i != 0) {
                    this.sb.append(", ");
                }
                this.visit(s.getGroupBys().get(i));
            }
        }
        if (s.getHavingClause() != null) {
            MariaDBExpression havingClause = (MariaDBExpression)s.getHavingClause();
            this.sb.append(" HAVING ");
            this.visit(havingClause);
        }
        if (!s.getOrderByClause().isEmpty()) {
            this.sb.append(" ORDER BY ");
            this.visitList(s.getOrderByClause());
        }
        if (s.getLimitClause() != null) {
            this.sb.append(" LIMIT ");
            this.visit((MariaDBExpression)s.getLimitClause());
            if (s.getOffsetClause() != null) {
                this.sb.append(" OFFSET ");
                this.visit((MariaDBExpression)s.getOffsetClause());
            }
        }
    }

    @Override
    public void visit(MariaDBText t) {
        if (t.isPrefix()) {
            this.sb.append(t.getText());
            if (t.getExpr() != null) {
                this.visit(t.getExpr());
            }
        } else {
            if (t.getExpr() != null) {
                this.visit(t.getExpr());
            }
            this.sb.append(t.getText());
        }
    }

    @Override
    public void visit(MariaDBAggregate aggr) {
        this.sb.append((Object)aggr.getAggr());
        this.sb.append("(");
        this.visit(aggr.getExpr());
        this.sb.append(")");
    }

    @Override
    public void visit(MariaDBBinaryOperator comp) {
        this.sb.append("(");
        this.visit(comp.getLeft());
        this.sb.append(" ");
        this.sb.append(comp.getOp().getTextRepresentation());
        this.sb.append(" ");
        this.visit(comp.getRight());
        this.sb.append(")");
    }

    @Override
    public void visit(MariaDBUnaryPrefixOperation op) {
        this.sb.append("(");
        this.sb.append(op.getOp().textRepresentation);
        this.sb.append(" ");
        this.visit(op.getExpr());
        this.sb.append(")");
    }

    @Override
    public void visit(MariaDBFunction func) {
        this.sb.append(func.getFunc().getFunctionName());
        this.sb.append("(");
        for (int i = 0; i < func.getArgs().size(); ++i) {
            if (i != 0) {
                this.sb.append(", ");
            }
            this.visit(func.getArgs().get(i));
        }
        this.sb.append(")");
    }

    @Override
    public void visit(MariaDBInOperation op) {
        this.sb.append("(");
        this.visit(op.getExpr());
        if (op.isNegated()) {
            this.sb.append(" NOT");
        }
        this.sb.append(" IN (");
        this.visitList(op.getList());
        this.sb.append("))");
    }

    private void visitList(List<MariaDBExpression> list) {
        for (int i = 0; i < list.size(); ++i) {
            if (i != 0) {
                this.sb.append(", ");
            }
            this.visit(list.get(i));
        }
    }

    @Override
    public void visit(MariaDBJoin join) {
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
    public void visit(MariaDBTableReference ref) {
        this.sb.append(ref.getTable().getName());
    }
}

