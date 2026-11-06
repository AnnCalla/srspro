/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.transformations;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.BiConsumer;
import net.sf.jsqlparser.expression.BinaryExpression;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.ExpressionVisitor;
import net.sf.jsqlparser.expression.Parenthesis;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.statement.select.Select;
import net.sf.jsqlparser.statement.select.SelectVisitor;
import net.sf.jsqlparser.util.deparser.ExpressionDeParser;
import net.sf.jsqlparser.util.deparser.SelectDeParser;
import sqlancer.transformations.JSQLParserBasedTransformation;

public class SimplifyExpressions
extends JSQLParserBasedTransformation {
    private final ExpressionDeParser expressionHandler = new ExpressionDeParser(){

        protected void visitBinaryExpression(BinaryExpression binaryExpression, String operator) {
            Expression lhs = binaryExpression.getLeftExpression();
            Expression rhs = binaryExpression.getRightExpression();
            SimplifyExpressions.this.handleExpression(binaryExpression, lhs, BinaryExpression::setLeftExpression);
            SimplifyExpressions.this.handleExpression(binaryExpression, rhs, BinaryExpression::setRightExpression);
            super.visitBinaryExpression(binaryExpression, operator);
        }
    };
    private final SelectDeParser simplifier = new SelectDeParser(){

        public void visit(PlainSelect plainSelect) {
            SimplifyExpressions.this.handleSelect(plainSelect);
            super.visit(plainSelect);
        }
    };

    public SimplifyExpressions() {
        super("simplify expressions. e.g. a + b -> a");
    }

    @Override
    public boolean init(String sql) {
        boolean baseSuc = super.init(sql);
        if (!baseSuc) {
            return false;
        }
        this.simplifier.setExpressionVisitor((ExpressionVisitor)this.expressionHandler);
        this.expressionHandler.setSelectVisitor((SelectVisitor)this.simplifier);
        return true;
    }

    @Override
    public void apply() {
        super.apply();
        if (this.statement instanceof Select) {
            Select select = (Select)this.statement;
            select.getSelectBody().accept((SelectVisitor)this.simplifier);
        }
    }

    private void handleSelect(PlainSelect plainSelect) {
        Expression having;
        Expression where = plainSelect.getWhere();
        if (where != null) {
            this.handleExpression(plainSelect, where, PlainSelect::setWhere);
        }
        if ((having = plainSelect.getHaving()) != null) {
            this.handleExpression(plainSelect, having, PlainSelect::setHaving);
        }
    }

    private List<Expression> flattenExpression(Expression expression) {
        if (expression instanceof BinaryExpression) {
            BinaryExpression binaryExpression = (BinaryExpression)expression;
            return List.of(binaryExpression.getLeftExpression(), binaryExpression.getRightExpression());
        }
        if (expression instanceof Parenthesis) {
            return List.of(((Parenthesis)expression).getExpression());
        }
        return new ArrayList<Expression>();
    }

    private <P> void handleExpression(P parent, Expression expr, BiConsumer<P, Expression> setter) {
        Expression variant;
        boolean suc;
        List<Expression> expressions = this.flattenExpression(expr);
        Iterator<Expression> iterator = expressions.iterator();
        while (iterator.hasNext() && !(suc = this.tryReplace(parent, expr, variant = iterator.next(), setter))) {
        }
    }
}

