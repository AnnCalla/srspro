/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.transformations;

import java.util.List;
import net.sf.jsqlparser.expression.ExpressionVisitor;
import net.sf.jsqlparser.expression.operators.relational.ExpressionList;
import net.sf.jsqlparser.statement.select.GroupByElement;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.statement.select.Select;
import net.sf.jsqlparser.statement.select.SelectVisitor;
import net.sf.jsqlparser.util.deparser.ExpressionDeParser;
import net.sf.jsqlparser.util.deparser.InsertDeParser;
import net.sf.jsqlparser.util.deparser.SelectDeParser;
import sqlancer.transformations.JSQLParserBasedTransformation;

public class RemoveElementsOfExpressionList
extends JSQLParserBasedTransformation {
    private final ExpressionDeParser expressionHandler = new ExpressionDeParser();
    private final SelectDeParser simplifier = new SelectDeParser(){

        public void visit(PlainSelect plainSelect) {
            RemoveElementsOfExpressionList.this.handleSelect(plainSelect);
            super.visit(plainSelect);
        }

        public void visit(ExpressionList expressionList) {
            List expressions = expressionList.getExpressions();
            RemoveElementsOfExpressionList.this.tryRemoveElms(expressionList, expressions, ExpressionList::setExpressions);
            super.visit(expressionList);
        }
    };
    private final InsertDeParser insertDeParser = new InsertDeParser(){

        public void visit(ExpressionList expressionList) {
            List expressions = expressionList.getExpressions();
            RemoveElementsOfExpressionList.this.tryRemoveElms(expressionList, expressions, ExpressionList::setExpressions);
            super.visit(expressionList);
        }
    };

    public RemoveElementsOfExpressionList() {
        super("remove elements of expression lists");
    }

    @Override
    public boolean init(String sql) {
        boolean baseSuc = super.init(sql);
        if (!baseSuc) {
            return false;
        }
        this.simplifier.setExpressionVisitor((ExpressionVisitor)this.expressionHandler);
        this.expressionHandler.setSelectVisitor((SelectVisitor)this.simplifier);
        this.insertDeParser.setExpressionVisitor((ExpressionVisitor)this.expressionHandler);
        this.insertDeParser.setSelectVisitor((SelectVisitor)this.simplifier);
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
        GroupByElement groupByElement = plainSelect.getGroupBy();
        if (groupByElement != null && groupByElement.getGroupByExpressionList() != null) {
            ExpressionList expressionList = groupByElement.getGroupByExpressionList();
            List list = expressionList.getExpressions();
            this.tryRemoveElms(expressionList, list, ExpressionList::setExpressions);
        }
        List<net.sf.jsqlparser.statement.select.Join> joins = plainSelect.getJoins();
        if (joins != null) {
            this.tryRemoveElms(plainSelect, joins, PlainSelect::setJoins);
        }
    }
}

