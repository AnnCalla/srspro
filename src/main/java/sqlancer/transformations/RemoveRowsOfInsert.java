/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.transformations;

import net.sf.jsqlparser.expression.operators.relational.ExpressionList;
import net.sf.jsqlparser.expression.operators.relational.ItemsList;
import net.sf.jsqlparser.statement.insert.Insert;
import net.sf.jsqlparser.statement.select.SelectBody;
import net.sf.jsqlparser.statement.select.SetOperationList;
import net.sf.jsqlparser.statement.values.ValuesStatement;
import sqlancer.transformations.JSQLParserBasedTransformation;

public class RemoveRowsOfInsert
extends JSQLParserBasedTransformation {
    public RemoveRowsOfInsert() {
        super("remove rows of an insert statement");
    }

    @Override
    public void apply() {
        super.apply();
        if (!(this.statement instanceof Insert)) {
            return;
        }
        SelectBody selectBody = ((Insert)this.statement).getSelect().getSelectBody();
        if (!(selectBody instanceof SetOperationList)) {
            return;
        }
        SetOperationList insertingList = (SetOperationList)selectBody;
        for (SelectBody selBody : insertingList.getSelects()) {
            ValuesStatement valuesStatement;
            ItemsList itemsList;
            if (!(selBody instanceof ValuesStatement) || !((itemsList = (valuesStatement = (ValuesStatement)selBody).getExpressions()) instanceof ExpressionList)) continue;
            this.tryRemoveElms((ExpressionList)itemsList, ((ExpressionList)itemsList).getExpressions(), ExpressionList::setExpressions);
        }
    }
}

