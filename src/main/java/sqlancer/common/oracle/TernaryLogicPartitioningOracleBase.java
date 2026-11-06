/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.oracle;

import sqlancer.GlobalState;
import sqlancer.common.gen.ExpressionGenerator;
import sqlancer.common.oracle.TestOracle;
import sqlancer.common.query.ExpectedErrors;

public abstract class TernaryLogicPartitioningOracleBase<E, S extends GlobalState<?, ?, ?>>
implements TestOracle<S> {
    protected E predicate;
    protected E negatedPredicate;
    protected E isNullPredicate;
    protected final S state;
    protected final ExpectedErrors errors = new ExpectedErrors();

    protected TernaryLogicPartitioningOracleBase(S state) {
        this.state = state;
    }

    protected E generatePredicate() {
        return this.getGen().generatePredicate();
    }

    protected void initializeTernaryPredicateVariants() {
        ExpressionGenerator<E> gen = this.getGen();
        if (gen == null) {
            throw new IllegalStateException();
        }
        this.predicate = this.generatePredicate();
        if (this.predicate == null) {
            throw new IllegalStateException();
        }
        this.negatedPredicate = gen.negatePredicate(this.predicate);
        if (this.negatedPredicate == null) {
            throw new IllegalStateException();
        }
        this.isNullPredicate = gen.isNull(this.predicate);
        if (this.isNullPredicate == null) {
            throw new IllegalStateException();
        }
    }

    protected abstract ExpressionGenerator<E> getGen();
}

