/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.gen;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import sqlancer.Randomly;
import sqlancer.common.gen.ExpressionGenerator;

public abstract class TypedExpressionGenerator<E, C, T>
implements ExpressionGenerator<E> {
    protected List<C> columns = Collections.emptyList();
    protected boolean allowAggregates;

    public E generateExpression(T type) {
        return this.generateExpression(type, 0);
    }

    public abstract E generateConstant(T var1);

    protected abstract E generateExpression(T var1, int var2);

    protected abstract E generateColumn(T var1);

    protected abstract T getRandomType();

    protected abstract boolean canGenerateColumnOfType(T var1);

    public <U extends TypedExpressionGenerator<E, C, T>> U setColumns(List<C> columns) {
        this.columns = columns;
        return (U)this;
    }

    public E generateLeafNode(T type) {
        if (Randomly.getBooleanWithRatherLowProbability() || !this.canGenerateColumnOfType(type)) {
            return this.generateConstant(type);
        }
        return this.generateColumn(type);
    }

    public List<E> generateExpressions(T type, int nr) {
        ArrayList<E> expressions = new ArrayList<E>();
        for (int i = 0; i < nr; ++i) {
            expressions.add(this.generateExpression(type));
        }
        return expressions;
    }

    public List<E> generateExpressions(T type, int nr, int depth) {
        ArrayList<E> expressions = new ArrayList<E>();
        for (int i = 0; i < nr; ++i) {
            expressions.add(this.generateExpression(type, depth));
        }
        return expressions;
    }

    public List<E> generateExpressions(int nr) {
        ArrayList<E> expressions = new ArrayList<E>();
        for (int i = 0; i < nr; ++i) {
            expressions.add(this.generateExpression(this.getRandomType()));
        }
        return expressions;
    }

    public List<E> generateOrderBys() {
        return this.generateExpressions(Randomly.smallNumber() + 1);
    }
}

