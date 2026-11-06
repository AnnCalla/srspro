/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.oracle;

import sqlancer.GlobalState;
import sqlancer.common.gen.ExpressionGenerator;
import sqlancer.common.oracle.TestOracle;

public abstract class DocumentRemovalOracleBase<E, S extends GlobalState<?, ?, ?>>
implements TestOracle<S> {
    protected E predicate;
    protected final S state;

    protected DocumentRemovalOracleBase(S state) {
        this.state = state;
    }

    protected void initializeDocumentRemovalOracle() {
        ExpressionGenerator<E> gen = this.getGen();
        if (gen == null) {
            throw new IllegalStateException();
        }
        this.predicate = gen.generatePredicate();
        if (this.predicate == null) {
            throw new IllegalStateException();
        }
    }

    protected abstract ExpressionGenerator<E> getGen();
}

