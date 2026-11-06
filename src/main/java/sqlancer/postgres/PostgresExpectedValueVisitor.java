/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres;

import sqlancer.postgres.PostgresToStringVisitor;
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

public final class PostgresExpectedValueVisitor
implements PostgresVisitor {
    private final StringBuilder sb = new StringBuilder();
    private static final int NR_TABS = 0;

    private void print(PostgresExpression expr) {
        PostgresToStringVisitor v = new PostgresToStringVisitor();
        v.visit(expr);
        for (int i = 0; i < 0; ++i) {
            this.sb.append("\t");
        }
        this.sb.append(v.get());
        this.sb.append(" -- ");
        this.sb.append(expr.getExpectedValue());
        this.sb.append("\n");
    }

    @Override
    public void visit(PostgresConstant constant) {
        this.print(constant);
    }

    @Override
    public void visit(PostgresPostfixOperation op) {
        this.print(op);
        this.visit(op.getExpression());
    }

    public String get() {
        return this.sb.toString();
    }

    @Override
    public void visit(PostgresColumnValue c) {
        this.print(c);
    }

    @Override
    public void visit(PostgresPrefixOperation op) {
        this.print(op);
        this.visit(op.getExpression());
    }

    @Override
    public void visit(PostgresColumnReference column) {
        this.print(column);
    }

    @Override
    public void visit(PostgresTableReference tb) {
    }

    @Override
    public void visit(PostgresSelect op) {
        this.visit((PostgresExpression)op.getWhereClause());
    }

    @Override
    public void visit(PostgresOrderByTerm op) {
    }

    @Override
    public void visit(PostgresFunction f) {
        this.print(f);
        for (int i = 0; i < f.getArguments().length; ++i) {
            this.visit(f.getArguments()[i]);
        }
    }

    @Override
    public void visit(PostgresCastOperation cast) {
        this.print(cast);
        this.visit(cast.getExpression());
    }

    @Override
    public void visit(PostgresBetweenOperation op) {
        this.print(op);
        this.visit(op.getExpr());
        this.visit(op.getLeft());
        this.visit(op.getRight());
    }

    @Override
    public void visit(PostgresInOperation op) {
        this.print(op);
        this.visit(op.getExpr());
        for (PostgresExpression right : op.getListElements()) {
            this.visit(right);
        }
    }

    @Override
    public void visit(PostgresPostfixText op) {
        this.print(op);
        this.visit(op.getExpr());
    }

    @Override
    public void visit(PostgresAggregate op) {
        this.print(op);
        for (PostgresExpression expr : op.getArgs()) {
            this.visit(expr);
        }
    }

    @Override
    public void visit(PostgresSimilarTo op) {
        this.print(op);
        this.visit(op.getString());
        this.visit(op.getSimilarTo());
        if (op.getEscapeCharacter() != null) {
            this.visit(op.getEscapeCharacter());
        }
    }

    @Override
    public void visit(PostgresPOSIXRegularExpression op) {
        this.print(op);
        this.visit(op.getString());
        this.visit(op.getRegex());
    }

    @Override
    public void visit(PostgresCollate op) {
        this.print(op);
        this.visit(op.getExpr());
    }

    @Override
    public void visit(PostgresSelect.PostgresFromTable from) {
        this.print(from);
    }

    @Override
    public void visit(PostgresSelect.PostgresSubquery subquery) {
        this.print(subquery);
    }

    @Override
    public void visit(PostgresBinaryLogicalOperation op) {
        this.print(op);
        this.visit((PostgresExpression)op.getLeft());
        this.visit((PostgresExpression)op.getRight());
    }

    @Override
    public void visit(PostgresLikeOperation op) {
        this.print(op);
        this.visit((PostgresExpression)op.getLeft());
        this.visit((PostgresExpression)op.getRight());
    }

    @Override
    public void visit(PostgresText text) {
        this.print(text);
    }

    @Override
    public void visit(PostgresJoin op) {
        this.print(op);
    }
}

