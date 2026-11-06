/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.gen;

import java.util.ArrayList;
import java.util.List;
import sqlancer.Randomly;
import sqlancer.common.gen.ExpressionGenerator;

public abstract class UntypedExpressionGenerator<E, C>
implements ExpressionGenerator<E> {
    protected List<C> columns;
    protected boolean allowAggregates;

    public E generateExpression() {
        return this.generateExpression(0);
    }

    public abstract E generateConstant();

    protected abstract E generateExpression(int var1);

    protected abstract E generateColumn();

    public <U extends UntypedExpressionGenerator<E, C>> U setColumns(List<C> columns) {
        this.columns = columns;
        return (U)this;
    }

    public E generateLeafNode() {
        if (Randomly.getBoolean() && !this.columns.isEmpty()) {
            return this.generateColumn();
        }
        return this.generateConstant();
    }

    public List<E> generateExpressions(int nr) {
        ArrayList<E> expressions = new ArrayList<E>();
        for (int i = 0; i < nr; ++i) {
            expressions.add(this.generateExpression());
        }
        return expressions;
    }

    public List<E> generateExpressions(int nr, int depth) {
        ArrayList<E> expressions = new ArrayList<E>();
        for (int i = 0; i < nr; ++i) {
            expressions.add(this.generateExpression(depth));
        }
        return expressions;
    }

    public List<E> generateOrderBys() {
        return this.generateExpressions(Randomly.smallNumber() + 1);
    }

    public E generateHavingClause() {
        this.allowAggregates = true;
        E expr = this.generateExpression();
        this.allowAggregates = false;
        return expr;
    }

    @Override
    public E generatePredicate() {
        return this.generateExpression();
    }
}

