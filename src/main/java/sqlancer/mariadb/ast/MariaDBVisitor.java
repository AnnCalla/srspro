/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mariadb.ast;

import sqlancer.mariadb.ast.MariaDBAggregate;
import sqlancer.mariadb.ast.MariaDBBinaryOperator;
import sqlancer.mariadb.ast.MariaDBColumnName;
import sqlancer.mariadb.ast.MariaDBConstant;
import sqlancer.mariadb.ast.MariaDBExpression;
import sqlancer.mariadb.ast.MariaDBFunction;
import sqlancer.mariadb.ast.MariaDBInOperation;
import sqlancer.mariadb.ast.MariaDBJoin;
import sqlancer.mariadb.ast.MariaDBPostfixUnaryOperation;
import sqlancer.mariadb.ast.MariaDBSelect;
import sqlancer.mariadb.ast.MariaDBStringVisitor;
import sqlancer.mariadb.ast.MariaDBTableReference;
import sqlancer.mariadb.ast.MariaDBText;
import sqlancer.mariadb.ast.MariaDBUnaryPrefixOperation;

public abstract class MariaDBVisitor {
    public abstract void visit(MariaDBConstant var1);

    public abstract void visit(MariaDBPostfixUnaryOperation var1);

    public abstract void visit(MariaDBColumnName var1);

    public abstract void visit(MariaDBSelect var1);

    public abstract void visit(MariaDBText var1);

    public abstract void visit(MariaDBAggregate var1);

    public abstract void visit(MariaDBBinaryOperator var1);

    public abstract void visit(MariaDBUnaryPrefixOperation var1);

    public abstract void visit(MariaDBFunction var1);

    public abstract void visit(MariaDBInOperation var1);

    public abstract void visit(MariaDBJoin var1);

    public abstract void visit(MariaDBTableReference var1);

    public void visit(MariaDBExpression expr) {
        if (expr instanceof MariaDBConstant) {
            this.visit((MariaDBConstant)expr);
        } else if (expr instanceof MariaDBColumnName) {
            this.visit((MariaDBColumnName)expr);
        } else if (expr instanceof MariaDBSelect) {
            this.visit((MariaDBSelect)expr);
        } else if (expr instanceof MariaDBPostfixUnaryOperation) {
            this.visit((MariaDBPostfixUnaryOperation)expr);
        } else if (expr instanceof MariaDBText) {
            this.visit((MariaDBText)expr);
        } else if (expr instanceof MariaDBAggregate) {
            this.visit((MariaDBAggregate)expr);
        } else if (expr instanceof MariaDBBinaryOperator) {
            this.visit((MariaDBBinaryOperator)expr);
        } else if (expr instanceof MariaDBUnaryPrefixOperation) {
            this.visit((MariaDBUnaryPrefixOperation)expr);
        } else if (expr instanceof MariaDBFunction) {
            this.visit((MariaDBFunction)expr);
        } else if (expr instanceof MariaDBInOperation) {
            this.visit((MariaDBInOperation)expr);
        } else if (expr instanceof MariaDBJoin) {
            this.visit((MariaDBJoin)expr);
        } else if (expr instanceof MariaDBTableReference) {
            this.visit((MariaDBTableReference)expr);
        } else {
            throw new AssertionError(expr.getClass());
        }
    }

    public static String asString(MariaDBExpression expr) {
        MariaDBStringVisitor v = new MariaDBStringVisitor();
        v.visit(expr);
        return v.getString();
    }
}

