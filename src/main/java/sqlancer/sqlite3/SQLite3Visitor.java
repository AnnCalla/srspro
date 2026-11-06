/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3;

import sqlancer.sqlite3.SQLite3ExpectedValueVisitor;
import sqlancer.sqlite3.SQLite3ToStringVisitor;
import sqlancer.sqlite3.ast.SQLite3Aggregate;
import sqlancer.sqlite3.ast.SQLite3Case;
import sqlancer.sqlite3.ast.SQLite3Constant;
import sqlancer.sqlite3.ast.SQLite3Expression;
import sqlancer.sqlite3.ast.SQLite3Function;
import sqlancer.sqlite3.ast.SQLite3RowValueExpression;
import sqlancer.sqlite3.ast.SQLite3Select;
import sqlancer.sqlite3.ast.SQLite3SetClause;
import sqlancer.sqlite3.ast.SQLite3UnaryOperation;
import sqlancer.sqlite3.ast.SQLite3WindowFunction;
import sqlancer.sqlite3.ast.SQLite3WindowFunctionExpression;

public interface SQLite3Visitor {
    public static byte[] hexStringToByteArray(String s) {
        byte[] b = new byte[s.length() / 2];
        for (int i = 0; i < b.length; ++i) {
            int index = i * 2;
            int v = Integer.parseInt(s.substring(index, index + 2), 16);
            b[i] = (byte)v;
        }
        return b;
    }

    public static String byteArrayToHex(byte[] a) {
        StringBuilder sb = new StringBuilder(a.length * 2);
        for (byte b : a) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    default public void visit(SQLite3Expression.BinaryComparisonOperation op) {
    }

    default public void visit(SQLite3Expression.Sqlite3BinaryOperation op) {
    }

    default public void visit(SQLite3UnaryOperation exp) {
    }

    default public void visit(SQLite3Expression.SQLite3PostfixText op) {
    }

    default public void visit(SQLite3Expression.SQLite3PostfixUnaryOperation exp) {
    }

    public void visit(SQLite3Expression.BetweenOperation var1);

    public void visit(SQLite3Expression.SQLite3ColumnName var1);

    public void visit(SQLite3Constant var1);

    public void visit(SQLite3Expression.Function var1);

    public void visit(SQLite3Select var1, boolean var2);

    public void visit(SQLite3Expression.SQLite3OrderingTerm var1);

    public void visit(SQLite3Expression.SQLite3TableReference var1);

    public void visit(SQLite3SetClause var1);

    public void visit(SQLite3Expression.CollateOperation var1);

    public void visit(SQLite3Expression.Cast var1);

    public void visit(SQLite3Expression.TypeLiteral var1);

    public void visit(SQLite3Expression.InOperation var1);

    public void visit(SQLite3Expression.Subquery var1);

    public void visit(SQLite3Expression.SQLite3Exist var1);

    public void visit(SQLite3Expression.Join var1);

    public void visit(SQLite3Expression.MatchOperation var1);

    public void visit(SQLite3Function var1);

    public void visit(SQLite3Expression.SQLite3Text var1);

    public void visit(SQLite3Expression.SQLite3Distinct var1);

    public void visit(SQLite3Case.SQLite3CaseWithoutBaseExpression var1);

    public void visit(SQLite3Case.SQLite3CaseWithBaseExpression var1);

    public void visit(SQLite3Aggregate var1);

    public void visit(SQLite3WindowFunction var1);

    public void visit(SQLite3RowValueExpression var1);

    public void visit(SQLite3WindowFunctionExpression var1);

    public void visit(SQLite3WindowFunctionExpression.SQLite3WindowFunctionFrameSpecTerm var1);

    public void visit(SQLite3WindowFunctionExpression.SQLite3WindowFunctionFrameSpecBetween var1);

    public void visit(SQLite3Expression.SQLite3Alias var1);

    public void visit(SQLite3Expression.SQLite3WithClause var1);

    public void visit(SQLite3Expression.SQLite3TableAndColumnRef var1);

    public void visit(SQLite3Expression.SQLite3Values var1);

    public void visit(SQLite3Expression.SQLite3ExpressionBag var1);

    public void visit(SQLite3Expression.SQLite3Typeof var1);

    public void visit(SQLite3Expression.SQLite3ResultMap var1);

    default public void visit(SQLite3Expression expr) {
        if (expr instanceof SQLite3Expression.Sqlite3BinaryOperation) {
            this.visit((SQLite3Expression.Sqlite3BinaryOperation)expr);
        } else if (expr instanceof SQLite3Expression.SQLite3ColumnName) {
            this.visit((SQLite3Expression.SQLite3ColumnName)expr);
        } else if (expr instanceof SQLite3Constant) {
            this.visit((SQLite3Constant)expr);
        } else if (expr instanceof SQLite3UnaryOperation) {
            this.visit((SQLite3UnaryOperation)expr);
        } else if (expr instanceof SQLite3Expression.SQLite3PostfixUnaryOperation) {
            this.visit((SQLite3Expression.SQLite3PostfixUnaryOperation)expr);
        } else if (expr instanceof SQLite3Expression.Function) {
            this.visit((SQLite3Expression.Function)expr);
        } else if (expr instanceof SQLite3Expression.BetweenOperation) {
            this.visit((SQLite3Expression.BetweenOperation)expr);
        } else if (expr instanceof SQLite3Expression.CollateOperation) {
            this.visit((SQLite3Expression.CollateOperation)expr);
        } else if (expr instanceof SQLite3Expression.SQLite3OrderingTerm) {
            this.visit((SQLite3Expression.SQLite3OrderingTerm)expr);
        } else if (expr instanceof SQLite3Expression.InOperation) {
            this.visit((SQLite3Expression.InOperation)expr);
        } else if (expr instanceof SQLite3Expression.Cast) {
            this.visit((SQLite3Expression.Cast)expr);
        } else if (expr instanceof SQLite3Expression.Subquery) {
            this.visit((SQLite3Expression.Subquery)expr);
        } else if (expr instanceof SQLite3Expression.Join) {
            this.visit((SQLite3Expression.Join)expr);
        } else if (expr instanceof SQLite3Select) {
            this.visit((SQLite3Select)expr, true);
        } else if (expr instanceof SQLite3Expression.SQLite3Exist) {
            this.visit((SQLite3Expression.SQLite3Exist)expr);
        } else if (expr instanceof SQLite3Expression.BinaryComparisonOperation) {
            this.visit((SQLite3Expression.BinaryComparisonOperation)expr);
        } else if (expr instanceof SQLite3Function) {
            this.visit((SQLite3Function)expr);
        } else if (expr instanceof SQLite3Expression.SQLite3Distinct) {
            this.visit((SQLite3Expression.SQLite3Distinct)expr);
        } else if (expr instanceof SQLite3Case.SQLite3CaseWithoutBaseExpression) {
            this.visit((SQLite3Case.SQLite3CaseWithoutBaseExpression)expr);
        } else if (expr instanceof SQLite3Case.SQLite3CaseWithBaseExpression) {
            this.visit((SQLite3Case.SQLite3CaseWithBaseExpression)expr);
        } else if (expr instanceof SQLite3Aggregate) {
            this.visit((SQLite3Aggregate)expr);
        } else if (expr instanceof SQLite3Expression.SQLite3PostfixText) {
            this.visit((SQLite3Expression.SQLite3PostfixText)expr);
        } else if (expr instanceof SQLite3WindowFunction) {
            this.visit((SQLite3WindowFunction)expr);
        } else if (expr instanceof SQLite3Expression.MatchOperation) {
            this.visit((SQLite3Expression.MatchOperation)expr);
        } else if (expr instanceof SQLite3RowValueExpression) {
            this.visit((SQLite3RowValueExpression)expr);
        } else if (expr instanceof SQLite3Expression.SQLite3Text) {
            this.visit((SQLite3Expression.SQLite3Text)expr);
        } else if (expr instanceof SQLite3WindowFunctionExpression) {
            this.visit((SQLite3WindowFunctionExpression)expr);
        } else if (expr instanceof SQLite3WindowFunctionExpression.SQLite3WindowFunctionFrameSpecTerm) {
            this.visit((SQLite3WindowFunctionExpression.SQLite3WindowFunctionFrameSpecTerm)expr);
        } else if (expr instanceof SQLite3WindowFunctionExpression.SQLite3WindowFunctionFrameSpecBetween) {
            this.visit((SQLite3WindowFunctionExpression.SQLite3WindowFunctionFrameSpecBetween)expr);
        } else if (expr instanceof SQLite3Expression.SQLite3TableReference) {
            this.visit((SQLite3Expression.SQLite3TableReference)expr);
        } else if (expr instanceof SQLite3SetClause) {
            this.visit((SQLite3SetClause)expr);
        } else if (expr instanceof SQLite3Expression.SQLite3Alias) {
            this.visit((SQLite3Expression.SQLite3Alias)expr);
        } else if (expr instanceof SQLite3Expression.SQLite3WithClause) {
            this.visit((SQLite3Expression.SQLite3WithClause)expr);
        } else if (expr instanceof SQLite3Expression.SQLite3TableAndColumnRef) {
            this.visit((SQLite3Expression.SQLite3TableAndColumnRef)expr);
        } else if (expr instanceof SQLite3Expression.SQLite3Values) {
            this.visit((SQLite3Expression.SQLite3Values)expr);
        } else if (expr instanceof SQLite3Expression.SQLite3ExpressionBag) {
            this.visit((SQLite3Expression.SQLite3ExpressionBag)expr);
        } else if (expr instanceof SQLite3Expression.SQLite3Typeof) {
            this.visit((SQLite3Expression.SQLite3Typeof)expr);
        } else if (expr instanceof SQLite3Expression.SQLite3ResultMap) {
            this.visit((SQLite3Expression.SQLite3ResultMap)expr);
        } else {
            throw new AssertionError(expr);
        }
    }

    public static String asString(SQLite3Expression expr) {
        if (expr == null) {
            throw new AssertionError();
        }
        SQLite3ToStringVisitor visitor = new SQLite3ToStringVisitor();
        if (expr instanceof SQLite3Select) {
            visitor.visit((SQLite3Select)expr, false);
        } else {
            visitor.visit(expr);
        }
        return visitor.get();
    }

    public static String asExpectedValues(SQLite3Expression expr) {
        SQLite3ExpectedValueVisitor visitor = new SQLite3ExpectedValueVisitor();
        visitor.visit(expr);
        return visitor.get();
    }
}

