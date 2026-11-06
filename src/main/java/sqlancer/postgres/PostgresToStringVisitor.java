/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres;

import java.util.Optional;
import sqlancer.Randomly;
import sqlancer.common.visitor.ToStringVisitor;
import sqlancer.postgres.PostgresCompoundDataType;
import sqlancer.postgres.PostgresProvider;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.PostgresVisitor;
import sqlancer.postgres.ast.PostgresAggregate;
import sqlancer.postgres.ast.PostgresBetweenOperation;
import sqlancer.postgres.ast.PostgresBinaryLogicalOperation;
import sqlancer.postgres.ast.PostgresCastOperation;
import sqlancer.postgres.ast.PostgresCollate;
import sqlancer.postgres.ast.PostgresColumnReference;
import sqlancer.postgres.ast.PostgresColumnValue;
import sqlancer.postgres.ast.PostgresConstant;
import sqlancer.postgres.ast.PostgresExpression;
import sqlancer.postgres.ast.PostgresFunction;
import sqlancer.postgres.ast.PostgresInOperation;
import sqlancer.postgres.ast.PostgresJoin;
import sqlancer.postgres.ast.PostgresLikeOperation;
import sqlancer.postgres.ast.PostgresOrderByTerm;
import sqlancer.postgres.ast.PostgresPOSIXRegularExpression;
import sqlancer.postgres.ast.PostgresPostfixOperation;
import sqlancer.postgres.ast.PostgresPostfixText;
import sqlancer.postgres.ast.PostgresPrefixOperation;
import sqlancer.postgres.ast.PostgresSelect;
import sqlancer.postgres.ast.PostgresSimilarTo;
import sqlancer.postgres.ast.PostgresTableReference;
import sqlancer.postgres.ast.PostgresText;

public final class PostgresToStringVisitor
extends ToStringVisitor<PostgresExpression>
implements PostgresVisitor {
    @Override
    public void visitSpecific(PostgresExpression expr) {
        PostgresVisitor.super.visit(expr);
    }

    @Override
    public void visit(PostgresConstant constant) {
        this.sb.append(constant.getTextRepresentation());
    }

    @Override
    public String get() {
        return this.sb.toString();
    }

    @Override
    public void visit(PostgresColumnReference column) {
        this.sb.append(column.getColumn().getFullQualifiedName());
    }

    @Override
    public void visit(PostgresPostfixOperation op) {
        this.sb.append("(");
        this.visit(op.getExpression());
        this.sb.append(")");
        this.sb.append(" ");
        this.sb.append(op.getOperatorTextRepresentation());
    }

    @Override
    public void visit(PostgresColumnValue c) {
        this.sb.append(c.getColumn().getFullQualifiedName());
    }

    @Override
    public void visit(PostgresPrefixOperation op) {
        this.sb.append(op.getTextRepresentation());
        this.sb.append(" (");
        this.visit(op.getExpression());
        this.sb.append(")");
    }

    @Override
    public void visit(PostgresSelect.PostgresFromTable from) {
        if (from.isOnly()) {
            this.sb.append("ONLY ");
        }
        this.sb.append(from.getTable().getName());
        if (!from.isOnly() && Randomly.getBoolean()) {
            this.sb.append("*");
        }
    }

    @Override
    public void visit(PostgresSelect.PostgresSubquery subquery) {
        this.sb.append("(");
        this.visit(subquery.getSelect());
        this.sb.append(") AS ");
        this.sb.append(subquery.getName());
    }

    @Override
    public void visit(PostgresTableReference ref) {
        this.sb.append(ref.getTable().getName());
    }

    @Override
    public void visit(PostgresSelect s) {
        this.sb.append("SELECT ");
        switch (s.getSelectOption()) {
            case DISTINCT: {
                this.sb.append("DISTINCT ");
                break;
            }
            case ALL: {
                this.sb.append(Randomly.fromOptions("ALL ", ""));
                break;
            }
            default: {
                throw new AssertionError();
            }
        }
        if (s.getFetchColumns() == null) {
            this.sb.append("*");
        } else {
            this.visit(s.getFetchColumns());
        }
        this.sb.append(" FROM ");
        if (!s.getFromList().isEmpty()) {
            this.visit(s.getFromList());
        }
        for (PostgresExpression j : s.getJoinList()) {
            this.visit(j);
        }
        if (s.getWhereClause() != null) {
            this.sb.append(" WHERE ");
            this.visit((PostgresExpression)s.getWhereClause());
        }
        if (s.getGroupByExpressions().size() > 0) {
            this.sb.append(" GROUP BY ");
            this.visit(s.getGroupByExpressions());
        }
        if (s.getHavingClause() != null) {
            this.sb.append(" HAVING ");
            this.visit((PostgresExpression)s.getHavingClause());
        }
        if (!s.getOrderByClause().isEmpty()) {
            this.sb.append(" ORDER BY ");
            this.visit(s.getOrderByClause());
        }
        if (s.getLimitClause() != null) {
            this.sb.append(" LIMIT ");
            this.visit((PostgresExpression)s.getLimitClause());
        }
        if (s.getOffsetClause() != null) {
            this.sb.append(" OFFSET ");
            this.visit((PostgresExpression)s.getOffsetClause());
        }
    }

    @Override
    public void visit(PostgresJoin join) {
        this.sb.append(" ");
        switch (join.getType()) {
            case NATURAL: {
                this.sb.append("NATURAL ");
                this.sb.append("JOIN ");
                this.visit(join.getRightTable());
                if (join.getOnClause() == null) break;
                this.sb.append(" ON ");
                this.visit(join.getOnClause());
                break;
            }
            case INNER: {
                this.sb.append("INNER ");
                this.sb.append("JOIN ");
                this.visit(join.getRightTable());
                if (join.getOnClause() == null) break;
                this.sb.append(" ON ");
                this.visit(join.getOnClause());
                break;
            }
            case LEFT: {
                this.sb.append("LEFT ");
                this.sb.append("JOIN ");
                this.visit(join.getRightTable());
                if (join.getOnClause() == null) break;
                this.sb.append(" ON ");
                this.visit(join.getOnClause());
                break;
            }
            case RIGHT: {
                this.sb.append("RIGHT ");
                this.sb.append("JOIN ");
                this.visit(join.getRightTable());
                if (join.getOnClause() == null) break;
                this.sb.append(" ON ");
                this.visit(join.getOnClause());
                break;
            }
            case CROSS: {
                this.sb.append("CROSS ");
                this.sb.append("JOIN ");
                this.visit(join.getRightTable());
                if (join.getOnClause() == null) break;
                this.sb.append(" ON ");
                this.visit(join.getOnClause());
                break;
            }
            case ANTI: {
                this.sb.append(" WHERE");
                this.sb.append(" NOT EXISTS");
                this.sb.append(" (SELECT 1 FROM ");
                this.visit(join.getRightTable());
                this.sb.append(" WHERE ");
                if (join.getOnClause() != null) {
                    this.visit(join.getOnClause());
                }
                this.sb.append(")");
                break;
            }
            case SEMI: {
                this.sb.append(" WHERE");
                this.sb.append(" EXISTS");
                this.sb.append(" (SELECT 1 FROM ");
                this.visit(join.getRightTable());
                this.sb.append(" WHERE ");
                if (join.getOnClause() != null) {
                    this.visit(join.getOnClause());
                }
                this.sb.append(")");
                break;
            }
            default: {
                throw new AssertionError((Object)join.getType());
            }
        }
    }

    @Override
    public void visit(PostgresText text) {
        this.sb.append(text.getString());
    }

    @Override
    public void visit(PostgresOrderByTerm op) {
        this.visit(op.getExpr());
        this.sb.append(" ");
        this.sb.append((Object)op.getOrder());
    }

    @Override
    public void visit(PostgresFunction f) {
        this.sb.append(f.getFunctionName());
        this.sb.append("(");
        int i = 0;
        for (PostgresExpression arg : f.getArguments()) {
            if (i++ != 0) {
                this.sb.append(", ");
            }
            this.visit(arg);
        }
        this.sb.append(")");
    }

    @Override
    public void visit(PostgresCastOperation cast) {
        if (Randomly.getBoolean()) {
            this.sb.append("CAST(");
            this.visit(cast.getExpression());
            this.sb.append(" AS ");
            this.appendType(cast);
            this.sb.append(")");
        } else {
            this.sb.append("(");
            this.visit(cast.getExpression());
            this.sb.append(")::");
            this.appendType(cast);
        }
    }

    private void appendType(PostgresCastOperation cast) {
        PostgresCompoundDataType compoundType = cast.getCompoundType();
        switch (compoundType.getDataType()) {
            case BOOLEAN: {
                this.sb.append("BOOLEAN");
                break;
            }
            case INT: {
                this.sb.append("INT");
                break;
            }
            case TEXT: {
                this.sb.append(Randomly.fromOptions("VARCHAR"));
                break;
            }
            case REAL: {
                this.sb.append("FLOAT");
                break;
            }
            case DECIMAL: {
                this.sb.append("DECIMAL");
                break;
            }
            case FLOAT: {
                this.sb.append("REAL");
                break;
            }
            case RANGE: {
                this.sb.append("int4range");
                break;
            }
            case MONEY: {
                this.sb.append("MONEY");
                break;
            }
            case INET: {
                this.sb.append("INET");
                break;
            }
            case BIT: {
                this.sb.append("BIT");
                break;
            }
            default: {
                throw new AssertionError((Object)cast.getType());
            }
        }
        Optional<Integer> size = compoundType.getSize();
        if (size.isPresent()) {
            this.sb.append("(");
            this.sb.append(size.get());
            this.sb.append(")");
        }
    }

    @Override
    public void visit(PostgresBetweenOperation op) {
        this.sb.append("(");
        this.visit(op.getExpr());
        if (PostgresProvider.generateOnlyKnown && op.getExpr().getExpressionType() == PostgresSchema.PostgresDataType.TEXT && op.getLeft().getExpressionType() == PostgresSchema.PostgresDataType.TEXT) {
            this.sb.append(" COLLATE \"C\"");
        }
        this.sb.append(") BETWEEN ");
        if (op.isSymmetric()) {
            this.sb.append("SYMMETRIC ");
        }
        this.sb.append("(");
        this.visit(op.getLeft());
        this.sb.append(") AND (");
        this.visit(op.getRight());
        if (PostgresProvider.generateOnlyKnown && op.getExpr().getExpressionType() == PostgresSchema.PostgresDataType.TEXT && op.getRight().getExpressionType() == PostgresSchema.PostgresDataType.TEXT) {
            this.sb.append(" COLLATE \"C\"");
        }
        this.sb.append(")");
    }

    @Override
    public void visit(PostgresInOperation op) {
        this.sb.append("(");
        this.visit(op.getExpr());
        this.sb.append(")");
        if (!op.isTrue()) {
            this.sb.append(" NOT");
        }
        this.sb.append(" IN (");
        this.visit(op.getListElements());
        this.sb.append(")");
    }

    @Override
    public void visit(PostgresPostfixText op) {
        this.visit(op.getExpr());
        this.sb.append(op.getText());
    }

    @Override
    public void visit(PostgresAggregate op) {
        this.sb.append(op.getFunction());
        this.sb.append("(");
        this.visit(op.getArgs());
        this.sb.append(")");
    }

    @Override
    public void visit(PostgresSimilarTo op) {
        this.sb.append("(");
        this.visit(op.getString());
        this.sb.append(" SIMILAR TO ");
        this.visit(op.getSimilarTo());
        if (op.getEscapeCharacter() != null) {
            this.visit(op.getEscapeCharacter());
        }
        this.sb.append(")");
    }

    @Override
    public void visit(PostgresPOSIXRegularExpression op) {
        this.visit(op.getString());
        this.sb.append(op.getOp().getStringRepresentation());
        this.visit(op.getRegex());
    }

    @Override
    public void visit(PostgresCollate op) {
        this.sb.append("(");
        this.visit(op.getExpr());
        this.sb.append(" COLLATE ");
        this.sb.append('\"');
        this.sb.append(op.getCollate());
        this.sb.append('\"');
        this.sb.append(")");
    }

    @Override
    public void visit(PostgresBinaryLogicalOperation op) {
        super.visit((sqlancer.common.visitor.BinaryOperation<PostgresExpression>)op);
    }

    @Override
    public void visit(PostgresLikeOperation op) {
        super.visit((sqlancer.common.visitor.BinaryOperation<PostgresExpression>)op);
    }
}

