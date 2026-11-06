/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.visitor;

import sqlancer.tidb.ast.TiDBAggregate;
import sqlancer.tidb.ast.TiDBCase;
import sqlancer.tidb.ast.TiDBCastOperation;
import sqlancer.tidb.ast.TiDBColumnReference;
import sqlancer.tidb.ast.TiDBConstant;
import sqlancer.tidb.ast.TiDBExpression;
import sqlancer.tidb.ast.TiDBFunctionCall;
import sqlancer.tidb.ast.TiDBJoin;
import sqlancer.tidb.ast.TiDBSelect;
import sqlancer.tidb.ast.TiDBTableReference;
import sqlancer.tidb.ast.TiDBText;
import sqlancer.tidb.visitor.TiDBToStringVisitor;

public interface TiDBVisitor {
    default public void visit(TiDBExpression expr) {
        if (expr instanceof TiDBConstant) {
            this.visit((TiDBConstant)expr);
        } else if (expr instanceof TiDBColumnReference) {
            this.visit((TiDBColumnReference)expr);
        } else if (expr instanceof TiDBSelect) {
            this.visit((TiDBSelect)expr);
        } else if (expr instanceof TiDBTableReference) {
            this.visit((TiDBTableReference)expr);
        } else if (expr instanceof TiDBFunctionCall) {
            this.visit((TiDBFunctionCall)expr);
        } else if (expr instanceof TiDBJoin) {
            this.visit((TiDBJoin)expr);
        } else if (expr instanceof TiDBText) {
            this.visit((TiDBText)expr);
        } else if (expr instanceof TiDBAggregate) {
            this.visit((TiDBAggregate)expr);
        } else if (expr instanceof TiDBCastOperation) {
            this.visit((TiDBCastOperation)expr);
        } else if (expr instanceof TiDBCase) {
            this.visit((TiDBCase)expr);
        } else {
            throw new AssertionError(expr.getClass());
        }
    }

    public void visit(TiDBCase var1);

    public void visit(TiDBCastOperation var1);

    public void visit(TiDBAggregate var1);

    public void visit(TiDBFunctionCall var1);

    public void visit(TiDBConstant var1);

    public void visit(TiDBColumnReference var1);

    public void visit(TiDBTableReference var1);

    public void visit(TiDBSelect var1);

    public void visit(TiDBJoin var1);

    public void visit(TiDBText var1);

    public static String asString(TiDBExpression expr) {
        TiDBToStringVisitor v = new TiDBToStringVisitor();
        v.visit(expr);
        return v.getString();
    }
}

