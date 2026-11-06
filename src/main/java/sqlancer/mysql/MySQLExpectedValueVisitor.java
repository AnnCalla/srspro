/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql;

import sqlancer.IgnoreMeException;
import sqlancer.mysql.MySQLToStringVisitor;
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

public class MySQLExpectedValueVisitor
implements MySQLVisitor {
    private final StringBuilder sb = new StringBuilder();
    private int nrTabs;

    private void print(MySQLExpression expr) {
        MySQLToStringVisitor v = new MySQLToStringVisitor();
        v.visit(expr);
        for (int i = 0; i < this.nrTabs; ++i) {
            this.sb.append("\t");
        }
        this.sb.append(v.get());
        this.sb.append(" -- ");
        this.sb.append(expr.getExpectedValue());
        this.sb.append("\n");
    }

    @Override
    public void visit(MySQLExpression expr) {
        ++this.nrTabs;
        try {
            MySQLVisitor.super.visit(expr);
        }
        catch (IgnoreMeException ignoreMeException) {
            // empty catch block
        }
        --this.nrTabs;
    }

    @Override
    public void visit(MySQLConstant constant) {
        this.print(constant);
    }

    @Override
    public void visit(MySQLColumnReference column) {
        this.print(column);
    }

    @Override
    public void visit(MySQLUnaryPostfixOperation op) {
        this.print(op);
        this.visit(op.getExpression());
    }

    @Override
    public void visit(MySQLComputableFunction f) {
        this.print(f);
        for (MySQLExpression expr : f.getArguments()) {
            this.visit(expr);
        }
    }

    @Override
    public void visit(MySQLBinaryLogicalOperation op) {
        this.print(op);
        this.visit(op.getLeft());
        this.visit(op.getRight());
    }

    public String get() {
        return this.sb.toString();
    }

    @Override
    public void visit(MySQLSelect select) {
        for (MySQLExpression j : select.getJoinList()) {
            this.visit(j);
        }
        if (select.getWhereClause() != null) {
            this.visit((MySQLExpression)select.getWhereClause());
        }
    }

    @Override
    public void visit(MySQLBinaryComparisonOperation op) {
        this.print(op);
        this.visit(op.getLeft());
        this.visit(op.getRight());
    }

    @Override
    public void visit(MySQLCastOperation op) {
        this.print(op);
        this.visit(op.getExpr());
    }

    @Override
    public void visit(MySQLInOperation op) {
        this.print(op);
        for (MySQLExpression right : op.getListElements()) {
            this.visit(right);
        }
    }

    @Override
    public void visit(MySQLBinaryOperation op) {
        this.print(op);
        this.visit(op.getLeft());
        this.visit(op.getRight());
    }

    @Override
    public void visit(MySQLOrderByTerm op) {
    }

    @Override
    public void visit(MySQLExists op) {
        this.print(op);
        this.visit(op.getExpr());
    }

    @Override
    public void visit(MySQLStringExpression op) {
        this.print(op);
    }

    @Override
    public void visit(MySQLBetweenOperation op) {
        this.print(op);
        this.visit(op.getExpr());
        this.visit(op.getLeft());
        this.visit(op.getRight());
    }

    @Override
    public void visit(MySQLTableReference ref) {
    }

    @Override
    public void visit(MySQLCollate collate) {
        this.print(collate);
        this.visit(collate.getExpectedValue());
    }

    @Override
    public void visit(MySQLJoin join) {
        this.print(join);
        this.visit(join.getOnClause());
    }

    @Override
    public void visit(MySQLText text) {
        this.print(text);
    }
}

