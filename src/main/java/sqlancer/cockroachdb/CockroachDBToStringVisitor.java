/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb;

import java.util.List;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.cockroachdb.CockroachDBVisitor;
import sqlancer.cockroachdb.ast.CockroachDBAggregate;
import sqlancer.cockroachdb.ast.CockroachDBBetweenOperation;
import sqlancer.cockroachdb.ast.CockroachDBCaseOperation;
import sqlancer.cockroachdb.ast.CockroachDBColumnReference;
import sqlancer.cockroachdb.ast.CockroachDBConstant;
import sqlancer.cockroachdb.ast.CockroachDBExpression;
import sqlancer.cockroachdb.ast.CockroachDBFunctionCall;
import sqlancer.cockroachdb.ast.CockroachDBInOperation;
import sqlancer.cockroachdb.ast.CockroachDBJoin;
import sqlancer.cockroachdb.ast.CockroachDBMultiValuedComparison;
import sqlancer.cockroachdb.ast.CockroachDBSelect;
import sqlancer.cockroachdb.ast.CockroachDBTableReference;
import sqlancer.cockroachdb.ast.CockroachDBText;
import sqlancer.common.visitor.ToStringVisitor;

public class CockroachDBToStringVisitor
extends ToStringVisitor<CockroachDBExpression>
implements CockroachDBVisitor {
    @Override
    public void visitSpecific(CockroachDBExpression expr) {
        CockroachDBVisitor.super.visit(expr);
    }

    @Override
    public void visit(CockroachDBConstant c) {
        this.sb.append(c.toString());
    }

    public String getString() {
        return this.sb.toString();
    }

    @Override
    public void visit(CockroachDBColumnReference c) {
        if (c.getColumn().getTable() == null) {
            this.sb.append(c.getColumn().getName());
        } else {
            this.sb.append(c.getColumn().getFullQualifiedName());
        }
    }

    @Override
    public void visit(CockroachDBFunctionCall call) {
        this.sb.append(call.getName());
        this.sb.append("(");
        this.visit(call.getArguments());
        this.sb.append(")");
    }

    @Override
    public void visit(CockroachDBInOperation inOp) {
        this.sb.append("(");
        this.visit(inOp.getLeft());
        this.sb.append(") IN (");
        this.visit(inOp.getRight());
        this.sb.append(")");
    }

    @Override
    public void visit(CockroachDBBetweenOperation op) {
        this.sb.append("(");
        this.visit(op.getExpr());
        this.sb.append(")");
        this.sb.append(" ");
        this.sb.append(op.getType().getStringRepresentation());
        this.sb.append(" (");
        this.visit(op.getLeft());
        this.sb.append(") AND (");
        this.visit(op.getRight());
        this.sb.append(")");
    }

    @Override
    public void visit(CockroachDBSelect select) {
        this.sb.append("SELECT ");
        if (select.isDistinct()) {
            this.sb.append("DISTINCT ");
        } else if (Randomly.getBoolean()) {
            this.sb.append("ALL ");
        }
        this.visit(select.getFetchColumns());
        this.sb.append(" FROM ");
        if (!select.getFromList().isEmpty()) {
            this.visit(select.getFromList().stream().map(t -> t).collect(Collectors.toList()));
        }
        if (!select.getFromList().isEmpty() && !select.getJoinList().isEmpty()) {
            this.sb.append(", ");
        }
        List tmp = select.getJoinList().stream().map(j -> j).collect(Collectors.toList());
        this.visit(tmp);
        if (select.getWhereClause() != null) {
            this.sb.append(" WHERE ");
            this.visit((CockroachDBExpression)select.getWhereClause());
        }
        if (select.getGroupByExpressions() != null && !select.getGroupByExpressions().isEmpty()) {
            this.sb.append(" GROUP BY ");
            this.visit(select.getGroupByExpressions());
        }
        if (select.getHavingClause() != null) {
            this.sb.append(" HAVING ");
            this.visit((CockroachDBExpression)select.getHavingClause());
        }
        if (!select.getOrderByClause().isEmpty()) {
            this.sb.append(" ORDER BY ");
            this.visit(select.getOrderByClause());
        }
        if (select.getLimitClause() != null) {
            this.sb.append(" LIMIT ");
            this.visit((CockroachDBExpression)select.getLimitClause());
        }
        if (select.getOffsetClause() != null) {
            this.sb.append(" OFFSET ");
            this.visit((CockroachDBExpression)select.getOffsetClause());
        }
    }

    @Override
    public void visit(CockroachDBCaseOperation cases) {
        this.sb.append("CASE ");
        for (int i = 0; i < cases.getConditions().size(); ++i) {
            CockroachDBExpression predicate = cases.getConditions().get(i);
            CockroachDBExpression then = cases.getThenClauses().get(i);
            this.sb.append(" WHEN ");
            this.visit(predicate);
            this.sb.append(" THEN ");
            this.visit(then);
            this.sb.append(" ");
        }
        if (cases.getElseClause() != null) {
            this.sb.append("ELSE ");
            this.visit(cases.getElseClause());
            this.sb.append(" ");
        }
        this.sb.append("END");
    }

    @Override
    public void visit(CockroachDBJoin join) {
        this.visit(join.getLeftTable());
        switch (join.getJoinType()) {
            case INNER: {
                this.sb.append(" INNER ");
                this.potentiallyAddHint(false);
                this.sb.append("JOIN ");
                this.visit(join.getRightTable());
                this.sb.append(" ON ");
                this.visit(join.getOnCondition());
                break;
            }
            case LEFT: {
                this.sb.append(" LEFT");
                this.sb.append(" OUTER ");
                this.potentiallyAddHint(true);
                this.sb.append("JOIN ");
                this.visit(join.getRightTable());
                this.sb.append(" ON ");
                this.visit(join.getOnCondition());
                break;
            }
            case RIGHT: {
                this.sb.append(" RIGHT");
                this.sb.append(" OUTER ");
                this.potentiallyAddHint(true);
                this.sb.append("JOIN ");
                this.visit(join.getRightTable());
                this.sb.append(" ON ");
                this.visit(join.getOnCondition());
                break;
            }
            case FULL: {
                this.sb.append(" FULL");
                this.sb.append(" OUTER ");
                this.potentiallyAddHint(true);
                this.sb.append("JOIN ");
                this.visit(join.getRightTable());
                this.sb.append(" ON ");
                this.visit(join.getOnCondition());
                break;
            }
            case CROSS: {
                this.sb.append(" CROSS ");
                this.potentiallyAddHint(false);
                this.sb.append("JOIN ");
                this.visit(join.getRightTable());
                break;
            }
            case NATURAL: {
                this.sb.append(" NATURAL ");
                this.sb.append("JOIN ");
                this.visit(join.getRightTable());
                break;
            }
            case ANTI: {
                this.sb.append(" WHERE");
                this.sb.append(" NOT EXISTS");
                this.sb.append(" (SELECT 1 FROM ");
                this.visit(join.getRightTable());
                this.sb.append(" WHERE ");
                this.visit(join.getOnCondition());
                this.sb.append(")");
                break;
            }
            case SEMI: {
                this.sb.append(" WHERE");
                this.sb.append(" EXISTS");
                this.sb.append(" (SELECT 1 FROM ");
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

    private void potentiallyAddHint(boolean isOuter) {
        if (Randomly.getBoolean()) {
            return;
        }
        if (isOuter) {
            this.sb.append(Randomly.fromOptions("HASH", "MERGE", "LOOKUP"));
        } else {
            this.sb.append(Randomly.fromOptions("HASH", "MERGE"));
        }
        this.sb.append(" ");
    }

    @Override
    public void visit(CockroachDBTableReference tableRef) {
        this.sb.append(tableRef.getTable().getName());
    }

    @Override
    public void visit(CockroachDBAggregate aggr) {
        this.sb.append(aggr.getFunc().name());
        this.sb.append("(");
        this.visit(aggr.getExpr());
        this.sb.append(")");
    }

    @Override
    public void visit(CockroachDBMultiValuedComparison comp) {
        this.sb.append("(");
        this.visit(comp.getLeft());
        this.sb.append(" ");
        this.sb.append(comp.getOp().getStringRepr());
        this.sb.append(" ");
        this.sb.append((Object)comp.getType());
        this.sb.append(" (");
        this.visit(comp.getRight());
        this.sb.append(")");
        this.sb.append(")");
    }

    @Override
    public void visit(CockroachDBText text) {
        this.sb.append(text.getString());
    }
}

