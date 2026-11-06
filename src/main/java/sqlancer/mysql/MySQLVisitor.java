/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql;

import sqlancer.mysql.MySQLExpectedValueVisitor;
import sqlancer.mysql.MySQLToStringVisitor;
import sqlancer.mysql.ast.MySQLBetweenOperation;
import sqlancer.mysql.ast.MySQLBinaryComparisonOperation;
import sqlancer.mysql.ast.MySQLBinaryLogicalOperation;
import sqlancer.mysql.ast.MySQLBinaryOperation;
import sqlancer.mysql.ast.MySQLCastOperation;
import sqlancer.mysql.ast.MySQLCollate;
import sqlancer.mysql.ast.MySQLColumnReference;
import sqlancer.mysql.ast.MySQLComputableFunction;
import sqlancer.mysql.ast.MySQLConstant;
import sqlancer.mysql.ast.MySQLExists;
import sqlancer.mysql.ast.MySQLExpression;
import sqlancer.mysql.ast.MySQLInOperation;
import sqlancer.mysql.ast.MySQLJoin;
import sqlancer.mysql.ast.MySQLOrderByTerm;
import sqlancer.mysql.ast.MySQLSelect;
import sqlancer.mysql.ast.MySQLStringExpression;
import sqlancer.mysql.ast.MySQLTableReference;
import sqlancer.mysql.ast.MySQLText;
import sqlancer.mysql.ast.MySQLUnaryPostfixOperation;

public interface MySQLVisitor {
    public void visit(MySQLTableReference var1);

    public void visit(MySQLConstant var1);

    public void visit(MySQLColumnReference var1);

    public void visit(MySQLUnaryPostfixOperation var1);

    public void visit(MySQLComputableFunction var1);

    public void visit(MySQLBinaryLogicalOperation var1);

    public void visit(MySQLSelect var1);

    public void visit(MySQLBinaryComparisonOperation var1);

    public void visit(MySQLCastOperation var1);

    public void visit(MySQLInOperation var1);

    public void visit(MySQLBinaryOperation var1);

    public void visit(MySQLOrderByTerm var1);

    public void visit(MySQLExists var1);

    public void visit(MySQLStringExpression var1);

    public void visit(MySQLBetweenOperation var1);

    public void visit(MySQLCollate var1);

    public void visit(MySQLJoin var1);

    public void visit(MySQLText var1);

    default public void visit(MySQLExpression expr) {
        if (expr instanceof MySQLConstant) {
            this.visit((MySQLConstant)expr);
        } else if (expr instanceof MySQLColumnReference) {
            this.visit((MySQLColumnReference)expr);
        } else if (expr instanceof MySQLUnaryPostfixOperation) {
            this.visit((MySQLUnaryPostfixOperation)expr);
        } else if (expr instanceof MySQLComputableFunction) {
            this.visit((MySQLComputableFunction)expr);
        } else if (expr instanceof MySQLBinaryLogicalOperation) {
            this.visit((MySQLBinaryLogicalOperation)expr);
        } else if (expr instanceof MySQLSelect) {
            this.visit((MySQLSelect)expr);
        } else if (expr instanceof MySQLBinaryComparisonOperation) {
            this.visit((MySQLBinaryComparisonOperation)expr);
        } else if (expr instanceof MySQLCastOperation) {
            this.visit((MySQLCastOperation)expr);
        } else if (expr instanceof MySQLInOperation) {
            this.visit((MySQLInOperation)expr);
        } else if (expr instanceof MySQLBinaryOperation) {
            this.visit((MySQLBinaryOperation)expr);
        } else if (expr instanceof MySQLOrderByTerm) {
            this.visit((MySQLOrderByTerm)expr);
        } else if (expr instanceof MySQLExists) {
            this.visit((MySQLExists)expr);
        } else if (expr instanceof MySQLJoin) {
            this.visit((MySQLJoin)expr);
        } else if (expr instanceof MySQLStringExpression) {
            this.visit((MySQLStringExpression)expr);
        } else if (expr instanceof MySQLBetweenOperation) {
            this.visit((MySQLBetweenOperation)expr);
        } else if (expr instanceof MySQLTableReference) {
            this.visit((MySQLTableReference)expr);
        } else if (expr instanceof MySQLCollate) {
            this.visit((MySQLCollate)expr);
        } else if (expr instanceof MySQLText) {
            this.visit((MySQLText)expr);
        } else {
            throw new AssertionError(expr);
        }
    }

    public static String asString(MySQLExpression expr) {
        MySQLToStringVisitor visitor = new MySQLToStringVisitor();
        visitor.visit(expr);
        return visitor.get();
    }

    public static String asExpectedValues(MySQLExpression expr) {
        MySQLExpectedValueVisitor visitor = new MySQLExpectedValueVisitor();
        visitor.visit(expr);
        return visitor.get();
    }
}

