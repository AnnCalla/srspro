/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres;

import java.util.List;
import sqlancer.postgres.PostgresExpectedValueVisitor;
import sqlancer.postgres.PostgresGlobalState;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.PostgresToStringVisitor;
import sqlancer.postgres.ast.PostgresAggregate;
import sqlancer.postgres.ast.PostgresBetweenOperation;
import sqlancer.postgres.ast.PostgresBinaryLogicalOperation;
import sqlancer.postgres.ast.PostgresCastOperation;
import sqlancer.postgres.ast.PostgresCollate;
import sqlancer.postgres.ast.PostgresColumnReference;
import sqlancer.postgres.ast.PostgresColumnValue;
import sqlancer.postgres.ast.PostgresConstant;
import sqlancer.postgres.ast.PostgresExpression;
import sqlancer.postgres.ast.PostgresFunction;
import sqlancer.postgres.ast.PostgresInOperation;
import sqlancer.postgres.ast.PostgresJoin;
import sqlancer.postgres.ast.PostgresLikeOperation;
import sqlancer.postgres.ast.PostgresOrderByTerm;
import sqlancer.postgres.ast.PostgresPOSIXRegularExpression;
import sqlancer.postgres.ast.PostgresPostfixOperation;
import sqlancer.postgres.ast.PostgresPostfixText;
import sqlancer.postgres.ast.PostgresPrefixOperation;
import sqlancer.postgres.ast.PostgresSelect;
import sqlancer.postgres.ast.PostgresSimilarTo;
import sqlancer.postgres.ast.PostgresTableReference;
import sqlancer.postgres.ast.PostgresText;
import sqlancer.postgres.gen.PostgresExpressionGenerator;

public interface PostgresVisitor {
    public void visit(PostgresConstant var1);

    public void visit(PostgresPostfixOperation var1);

    public void visit(PostgresColumnValue var1);

    public void visit(PostgresColumnReference var1);

    public void visit(PostgresTableReference var1);

    public void visit(PostgresPrefixOperation var1);

    public void visit(PostgresSelect var1);

    public void visit(PostgresOrderByTerm var1);

    public void visit(PostgresFunction var1);

    public void visit(PostgresCastOperation var1);

    public void visit(PostgresBetweenOperation var1);

    public void visit(PostgresInOperation var1);

    public void visit(PostgresPostfixText var1);

    public void visit(PostgresAggregate var1);

    public void visit(PostgresSimilarTo var1);

    public void visit(PostgresCollate var1);

    public void visit(PostgresPOSIXRegularExpression var1);

    public void visit(PostgresSelect.PostgresFromTable var1);

    public void visit(PostgresSelect.PostgresSubquery var1);

    public void visit(PostgresBinaryLogicalOperation var1);

    public void visit(PostgresLikeOperation var1);

    public void visit(PostgresText var1);

    public void visit(PostgresJoin var1);

    default public void visit(PostgresExpression expression) {
        if (expression instanceof PostgresConstant) {
            this.visit((PostgresConstant)expression);
        } else if (expression instanceof PostgresPostfixOperation) {
            this.visit((PostgresPostfixOperation)expression);
        } else if (expression instanceof PostgresColumnValue) {
            this.visit((PostgresColumnValue)expression);
        } else if (expression instanceof PostgresPrefixOperation) {
            this.visit((PostgresPrefixOperation)expression);
        } else if (expression instanceof PostgresSelect) {
            this.visit((PostgresSelect)expression);
        } else if (expression instanceof PostgresOrderByTerm) {
            this.visit((PostgresOrderByTerm)expression);
        } else if (expression instanceof PostgresFunction) {
            this.visit((PostgresFunction)expression);
        } else if (expression instanceof PostgresCastOperation) {
            this.visit((PostgresCastOperation)expression);
        } else if (expression instanceof PostgresBetweenOperation) {
            this.visit((PostgresBetweenOperation)expression);
        } else if (expression instanceof PostgresInOperation) {
            this.visit((PostgresInOperation)expression);
        } else if (expression instanceof PostgresAggregate) {
            this.visit((PostgresAggregate)expression);
        } else if (expression instanceof PostgresPostfixText) {
            this.visit((PostgresPostfixText)expression);
        } else if (expression instanceof PostgresSimilarTo) {
            this.visit((PostgresSimilarTo)expression);
        } else if (expression instanceof PostgresPOSIXRegularExpression) {
            this.visit((PostgresPOSIXRegularExpression)expression);
        } else if (expression instanceof PostgresCollate) {
            this.visit((PostgresCollate)expression);
        } else if (expression instanceof PostgresSelect.PostgresFromTable) {
            this.visit((PostgresSelect.PostgresFromTable)expression);
        } else if (expression instanceof PostgresSelect.PostgresSubquery) {
            this.visit((PostgresSelect.PostgresSubquery)expression);
        } else if (expression instanceof PostgresLikeOperation) {
            this.visit((PostgresLikeOperation)expression);
        } else if (expression instanceof PostgresColumnReference) {
            this.visit((PostgresColumnReference)expression);
        } else if (expression instanceof PostgresTableReference) {
            this.visit((PostgresTableReference)expression);
        } else if (expression instanceof PostgresText) {
            this.visit((PostgresText)expression);
        } else if (expression instanceof PostgresJoin) {
            this.visit((PostgresJoin)expression);
        } else {
            throw new AssertionError(expression);
        }
    }

    public static String asString(PostgresExpression expr) {
        PostgresToStringVisitor visitor = new PostgresToStringVisitor();
        visitor.visit(expr);
        return visitor.get();
    }

    public static String asExpectedValues(PostgresExpression expr) {
        PostgresExpectedValueVisitor v = new PostgresExpectedValueVisitor();
        v.visit(expr);
        return v.get();
    }

    public static String getExpressionAsString(PostgresGlobalState globalState, PostgresSchema.PostgresDataType type, List<PostgresSchema.PostgresColumn> columns) {
        PostgresExpression expression = PostgresExpressionGenerator.generateExpression(globalState, columns, type);
        PostgresToStringVisitor visitor = new PostgresToStringVisitor();
        visitor.visit(expression);
        return visitor.get();
    }
}

