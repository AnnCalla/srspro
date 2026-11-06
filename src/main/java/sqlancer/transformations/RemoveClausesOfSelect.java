/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.transformations;

import java.util.List;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.ExpressionVisitor;
import net.sf.jsqlparser.statement.select.Distinct;
import net.sf.jsqlparser.statement.select.GroupByElement;
import net.sf.jsqlparser.statement.select.Limit;
import net.sf.jsqlparser.statement.select.Offset;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.statement.select.Select;
import net.sf.jsqlparser.statement.select.SelectVisitor;
import net.sf.jsqlparser.statement.select.SubSelect;
import net.sf.jsqlparser.statement.select.WithItem;
import net.sf.jsqlparser.util.deparser.ExpressionDeParser;
import net.sf.jsqlparser.util.deparser.SelectDeParser;
import sqlancer.transformations.JSQLParserBasedTransformation;

public class RemoveClausesOfSelect
extends JSQLParserBasedTransformation {
    private final SelectDeParser remover = new SelectDeParser(){

        public void visit(PlainSelect plainSelect) {
            RemoveClausesOfSelect.this.handleSelect(plainSelect);
            super.visit(plainSelect);
        }
    };

    public RemoveClausesOfSelect() {
        super("remove clauses of select");
    }

    @Override
    public boolean init(String original) {
        boolean baseSuc = super.init(original);
        if (!baseSuc) {
            return false;
        }
        this.remover.setExpressionVisitor((ExpressionVisitor)new ExpressionDeParser((SelectVisitor)this.remover, new StringBuilder()));
        return true;
    }

    @Override
    public void apply() {
        super.apply();
        if (this.statement instanceof Select) {
            Select select = (Select)this.statement;
            select.getSelectBody().accept((SelectVisitor)this.remover);
            List<WithItem> withItemsList = select.getWithItemsList();
            if (withItemsList == null) {
                return;
            }
            this.tryRemoveElms(select, withItemsList, Select::setWithItemsList);
            for (WithItem withItem : withItemsList) {
                SubSelect subSelect = withItem.getSubSelect();
                if (subSelect == null) {
                    return;
                }
                if (subSelect.getSelectBody() == null) continue;
                subSelect.getSelectBody().accept((SelectVisitor)this.remover);
            }
        }
    }

    private void handleSelect(PlainSelect plainSelect) {
        Offset offset;
        Distinct distinct;
        GroupByElement groupByElement;
        Expression where = plainSelect.getWhere();
        if (where != null) {
            this.tryRemove(plainSelect, where, PlainSelect::setWhere);
        }
        if ((groupByElement = plainSelect.getGroupBy()) != null) {
            this.tryRemove(plainSelect, groupByElement, PlainSelect::setGroupByElement);
        }
        if ((distinct = plainSelect.getDistinct()) != null) {
            this.tryRemove(plainSelect, distinct, PlainSelect::setDistinct);
        }
        if ((offset = plainSelect.getOffset()) != null) {
            this.tryRemove(plainSelect, offset, PlainSelect::setOffset);
        }
        Limit limit = plainSelect.getLimit();
        if (offset != null) {
            this.tryRemove(plainSelect, limit, PlainSelect::setLimit);
        }
    }
}

