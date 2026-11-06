/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb;

import sqlancer.cockroachdb.CockroachDBToStringVisitor;
import sqlancer.cockroachdb.ast.CockroachDBAggregate;
import sqlancer.cockroachdb.ast.CockroachDBBetweenOperation;
import sqlancer.cockroachdb.ast.CockroachDBCaseOperation;
import sqlancer.cockroachdb.ast.CockroachDBColumnReference;
import sqlancer.cockroachdb.ast.CockroachDBConstant;
import sqlancer.cockroachdb.ast.CockroachDBExpression;
import sqlancer.cockroachdb.ast.CockroachDBFunctionCall;
import sqlancer.cockroachdb.ast.CockroachDBInOperation;
import sqlancer.cockroachdb.ast.CockroachDBJoin;
import sqlancer.cockroachdb.ast.CockroachDBMultiValuedComparison;
import sqlancer.cockroachdb.ast.CockroachDBSelect;
import sqlancer.cockroachdb.ast.CockroachDBTableReference;
import sqlancer.cockroachdb.ast.CockroachDBText;

public interface CockroachDBVisitor {
    public void visit(CockroachDBConstant var1);

    public void visit(CockroachDBColumnReference var1);

    public void visit(CockroachDBFunctionCall var1);

    public void visit(CockroachDBInOperation var1);

    public void visit(CockroachDBBetweenOperation var1);

    public void visit(CockroachDBSelect var1);

    public void visit(CockroachDBCaseOperation var1);

    public void visit(CockroachDBJoin var1);

    public void visit(CockroachDBTableReference var1);

    public void visit(CockroachDBAggregate var1);

    public void visit(CockroachDBMultiValuedComparison var1);

    public void visit(CockroachDBText var1);

    default public void visit(CockroachDBExpression expr) {
        if (expr instanceof CockroachDBConstant) {
            this.visit((CockroachDBConstant)expr);
        } else if (expr instanceof CockroachDBColumnReference) {
            this.visit((CockroachDBColumnReference)expr);
        } else if (expr instanceof CockroachDBFunctionCall) {
            this.visit((CockroachDBFunctionCall)expr);
        } else if (expr instanceof CockroachDBInOperation) {
            this.visit((CockroachDBInOperation)expr);
        } else if (expr instanceof CockroachDBBetweenOperation) {
            this.visit((CockroachDBBetweenOperation)expr);
        } else if (expr instanceof CockroachDBSelect) {
            this.visit((CockroachDBSelect)expr);
        } else if (expr instanceof CockroachDBCaseOperation) {
            this.visit((CockroachDBCaseOperation)expr);
        } else if (expr instanceof CockroachDBJoin) {
            this.visit((CockroachDBJoin)expr);
        } else if (expr instanceof CockroachDBTableReference) {
            this.visit((CockroachDBTableReference)expr);
        } else if (expr instanceof CockroachDBAggregate) {
            this.visit((CockroachDBAggregate)expr);
        } else if (expr instanceof CockroachDBMultiValuedComparison) {
            this.visit((CockroachDBMultiValuedComparison)expr);
        } else if (expr instanceof CockroachDBText) {
            this.visit((CockroachDBText)expr);
        } else {
            throw new AssertionError(expr.getClass());
        }
    }

    public static String asString(CockroachDBExpression expr) {
        CockroachDBToStringVisitor v = new CockroachDBToStringVisitor();
        v.visit(expr);
        return v.getString();
    }
}

