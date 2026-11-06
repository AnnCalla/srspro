/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3;

import sqlancer.sqlite3.SQLite3ToStringVisitor;
import sqlancer.sqlite3.SQLite3Visitor;
import sqlancer.sqlite3.ast.SQLite3Aggregate;
import sqlancer.sqlite3.ast.SQLite3Case;
import sqlancer.sqlite3.ast.SQLite3Constant;
import sqlancer.sqlite3.ast.SQLite3Expression;
import sqlancer.sqlite3.ast.SQLite3Function;
import sqlancer.sqlite3.ast.SQLite3RowValueExpression;
import sqlancer.sqlite3.ast.SQLite3Select;
import sqlancer.sqlite3.ast.SQLite3SetClause;
import sqlancer.sqlite3.ast.SQLite3UnaryOperation;
import sqlancer.sqlite3.ast.SQLite3WindowFunction;
import sqlancer.sqlite3.ast.SQLite3WindowFunctionExpression;

public class SQLite3ExpectedValueVisitor
implements SQLite3Visitor {
    private final StringBuilder sb = new StringBuilder();
    private int nrTabs;

    private void print(SQLite3Expression expr) {
        SQLite3ToStringVisitor v = new SQLite3ToStringVisitor();
        v.visit(expr);
        for (int i = 0; i < this.nrTabs; ++i) {
            this.sb.append("\t");
        }
        this.sb.append(v.get());
        this.sb.append(" -- ");
        this.sb.append(expr.getExpectedValue());
        this.sb.append(" explicit collate: ");
        this.sb.append((Object)expr.getExplicitCollateSequence());
        this.sb.append(" implicit collate: ");
        this.sb.append((Object)expr.getImplicitCollateSequence());
        this.sb.append("\n");
    }

    @Override
    public void visit(SQLite3Expression expr) {
        ++this.nrTabs;
        SQLite3Visitor.super.visit(expr);
        --this.nrTabs;
    }

    @Override
    public void visit(SQLite3Expression.Sqlite3BinaryOperation op) {
        this.print(op);
        this.visit(op.getLeft());
        this.visit(op.getRight());
    }

    @Override
    public void visit(SQLite3Expression.BetweenOperation op) {
        this.print(op);
        this.visit(op.getTopNode());
    }

    @Override
    public void visit(SQLite3Expression.SQLite3ColumnName c) {
        this.print(c);
    }

    @Override
    public void visit(SQLite3Constant c) {
        this.print(c);
    }

    @Override
    public void visit(SQLite3Expression.Function f) {
        this.print(f);
        for (SQLite3Expression expr : f.getArguments()) {
            this.visit(expr);
        }
    }

    @Override
    public void visit(SQLite3Select s, boolean inner) {
        for (SQLite3Expression sQLite3Expression : s.getFetchColumns()) {
            if (!(sQLite3Expression instanceof SQLite3Aggregate)) continue;
            this.visit(sQLite3Expression);
        }
        for (SQLite3Expression sQLite3Expression : s.getJoinClauses()) {
            this.visit(sQLite3Expression);
        }
        this.visit(s.getWhereClause());
        if (s.getHavingClause() != null) {
            this.visit(s.getHavingClause());
        }
    }

    @Override
    public void visit(SQLite3Expression.SQLite3OrderingTerm term) {
        this.sb.append("(");
        this.print(term);
        this.visit(term.getExpression());
        this.sb.append(")");
    }

    @Override
    public void visit(SQLite3UnaryOperation exp) {
        this.print(exp);
        this.visit(exp.getExpression());
    }

    @Override
    public void visit(SQLite3Expression.SQLite3PostfixUnaryOperation exp) {
        this.print(exp);
        this.visit(exp.getExpression());
    }

    @Override
    public void visit(SQLite3Expression.CollateOperation op) {
        this.print(op);
        this.visit(op.getExpression());
    }

    @Override
    public void visit(SQLite3Expression.Cast cast) {
        this.print(cast);
        this.visit(cast.getExpression());
    }

    @Override
    public void visit(SQLite3Expression.TypeLiteral literal) {
    }

    @Override
    public void visit(SQLite3Expression.InOperation op) {
        this.print(op);
        this.visit(op.getLeft());
        if (op.getRightExpressionList() != null) {
            for (SQLite3Expression expr : op.getRightExpressionList()) {
                this.visit(expr);
            }
        } else {
            this.visit(op.getRightSelect());
        }
    }

    @Override
    public void visit(SQLite3Expression.Subquery query) {
        this.print(query);
        if (query.getExpectedValue() != null) {
            this.visit(query.getExpectedValue());
        }
    }

    @Override
    public void visit(SQLite3Expression.SQLite3Exist exist) {
        this.print(exist);
        this.visit(exist.getExpression());
    }

    @Override
    public void visit(SQLite3Expression.Join join) {
        this.print(join);
        this.visit(join.getOnClause());
    }

    @Override
    public void visit(SQLite3Expression.BinaryComparisonOperation op) {
        this.print(op);
        this.visit(op.getLeft());
        this.visit(op.getRight());
    }

    public String get() {
        return this.sb.toString();
    }

    @Override
    public void visit(SQLite3Function func) {
        this.print(func);
        for (SQLite3Expression expr : func.getArgs()) {
            this.visit(expr);
        }
    }

    @Override
    public void visit(SQLite3Expression.SQLite3Distinct distinct) {
        this.print(distinct);
        this.visit(distinct.getExpression());
    }

    @Override
    public void visit(SQLite3Case.SQLite3CaseWithoutBaseExpression caseExpr) {
        for (SQLite3Case.CasePair cExpr : caseExpr.getPairs()) {
            this.print(cExpr.getCond());
            this.visit(cExpr.getCond());
            this.print(cExpr.getThen());
            this.visit(cExpr.getThen());
        }
        if (caseExpr.getElseExpr() != null) {
            this.print(caseExpr.getElseExpr());
            this.visit(caseExpr.getElseExpr());
        }
    }

    @Override
    public void visit(SQLite3Case.SQLite3CaseWithBaseExpression caseExpr) {
        this.print(caseExpr);
        this.visit(caseExpr.getBaseExpr());
        for (SQLite3Case.CasePair cExpr : caseExpr.getPairs()) {
            this.print(cExpr.getCond());
            this.visit(cExpr.getCond());
            this.print(cExpr.getThen());
            this.visit(cExpr.getThen());
        }
        if (caseExpr.getElseExpr() != null) {
            this.print(caseExpr.getElseExpr());
            this.visit(caseExpr.getElseExpr());
        }
    }

    @Override
    public void visit(SQLite3Aggregate aggr) {
        this.print(aggr);
        this.visit(aggr.getExpectedValue());
    }

    @Override
    public void visit(SQLite3Expression.SQLite3PostfixText op) {
        this.print(op);
        if (op.getExpression() != null) {
            this.visit(op.getExpression());
        }
    }

    @Override
    public void visit(SQLite3WindowFunction func) {
        this.print(func);
        for (SQLite3Expression expr : func.getArgs()) {
            this.visit(expr);
        }
    }

    @Override
    public void visit(SQLite3Expression.MatchOperation match) {
        this.print(match);
        this.visit(match.getLeft());
        this.visit(match.getRight());
    }

    @Override
    public void visit(SQLite3RowValueExpression rw) {
        this.print(rw);
        for (SQLite3Expression expr : rw.getExpressions()) {
            this.visit(expr);
        }
    }

    @Override
    public void visit(SQLite3Expression.SQLite3Text func) {
        this.print(func);
    }

    @Override
    public void visit(SQLite3WindowFunctionExpression windowFunction) {
    }

    @Override
    public void visit(SQLite3WindowFunctionExpression.SQLite3WindowFunctionFrameSpecTerm term) {
    }

    @Override
    public void visit(SQLite3WindowFunctionExpression.SQLite3WindowFunctionFrameSpecBetween between) {
    }

    @Override
    public void visit(SQLite3Expression.SQLite3TableReference tableReference) {
    }

    @Override
    public void visit(SQLite3SetClause set) {
        this.print(set);
        this.visit(set.getLeft());
        this.visit(set.getRight());
    }

    @Override
    public void visit(SQLite3Expression.SQLite3Alias alias) {
        this.print(alias);
        this.print(alias.getOriginalExpression());
        this.print(alias.getAliasExpression());
    }

    @Override
    public void visit(SQLite3Expression.SQLite3WithClause withClause) {
        this.print(withClause);
        this.print(withClause.getLeft());
        this.print(withClause.getRight());
    }

    @Override
    public void visit(SQLite3Expression.SQLite3TableAndColumnRef tableAndColumnRef) {
        this.print(tableAndColumnRef);
    }

    @Override
    public void visit(SQLite3Expression.SQLite3Values values) {
        this.print(values);
    }

    @Override
    public void visit(SQLite3Expression.SQLite3ExpressionBag expr) {
        this.print(expr);
        this.print(expr.getInnerExpr());
    }

    @Override
    public void visit(SQLite3Expression.SQLite3Typeof expr) {
        this.print(expr);
        this.print(expr.getInnerExpr());
    }

    @Override
    public void visit(SQLite3Expression.SQLite3ResultMap tableSummary) {
    }
}

