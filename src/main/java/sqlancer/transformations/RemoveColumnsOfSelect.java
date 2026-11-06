/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.transformations;

import java.util.List;
import net.sf.jsqlparser.expression.ExpressionVisitor;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.statement.select.Select;
import net.sf.jsqlparser.statement.select.SelectVisitor;
import net.sf.jsqlparser.statement.select.SubSelect;
import net.sf.jsqlparser.statement.select.WithItem;
import net.sf.jsqlparser.util.deparser.ExpressionDeParser;
import net.sf.jsqlparser.util.deparser.SelectDeParser;
import sqlancer.transformations.JSQLParserBasedTransformation;

public class RemoveColumnsOfSelect
extends JSQLParserBasedTransformation {
    private final SelectDeParser remover = new SelectDeParser(){

        public void visit(PlainSelect plainSelect) {
            RemoveColumnsOfSelect.this.tryRemoveElms(plainSelect, plainSelect.getSelectItems(), PlainSelect::setSelectItems);
            super.visit(plainSelect);
        }
    };

    public RemoveColumnsOfSelect() {
        super("remove columns of a select");
    }

    @Override
    public boolean init(String original) {
        boolean baseSucc = super.init(original);
        if (!baseSucc) {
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
}

