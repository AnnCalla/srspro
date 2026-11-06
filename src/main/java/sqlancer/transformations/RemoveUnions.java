/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.transformations;

import java.util.List;
import net.sf.jsqlparser.expression.ExpressionVisitor;
import net.sf.jsqlparser.statement.select.Select;
import net.sf.jsqlparser.statement.select.SelectVisitor;
import net.sf.jsqlparser.statement.select.SetOperationList;
import net.sf.jsqlparser.util.deparser.ExpressionDeParser;
import net.sf.jsqlparser.util.deparser.SelectDeParser;
import sqlancer.transformations.JSQLParserBasedTransformation;

public class RemoveUnions
extends JSQLParserBasedTransformation {
    private final SelectDeParser remover = new SelectDeParser(){

        public void visit(SetOperationList list) {
            List selectBodyList = list.getSelects();
            RemoveUnions.this.tryRemoveElms(list, selectBodyList, SetOperationList::setSelects);
            super.visit(list);
        }
    };

    public RemoveUnions() {
        super("remove union selects");
    }

    @Override
    public boolean init(String sql) {
        boolean baseSuc = super.init(sql);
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
        }
    }
}

