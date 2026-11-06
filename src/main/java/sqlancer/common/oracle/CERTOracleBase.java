/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.oracle;

import java.util.Arrays;
import java.util.List;
import sqlancer.Randomly;
import sqlancer.SQLGlobalState;
import sqlancer.common.oracle.TestOracle;
import sqlancer.common.query.ExpectedErrors;

public abstract class CERTOracleBase<S extends SQLGlobalState<?, ?>>
implements TestOracle<S> {
    protected final S state;
    protected final ExpectedErrors errors;
    protected List<String> queryPlan1Sequences;
    protected List<String> queryPlan2Sequences;

    protected CERTOracleBase(S state) {
        this.state = state;
        this.errors = new ExpectedErrors();
    }

    protected boolean mutate(Mutator ... exclude) {
        Mutator m = Mutator.getRandomExcept(exclude);
        switch (m) {
            case JOIN: {
                return this.mutateJoin();
            }
            case DISTINCT: {
                return this.mutateDistinct();
            }
            case WHERE: {
                return this.mutateWhere();
            }
            case GROUPBY: {
                return this.mutateGroupBy();
            }
            case HAVING: {
                return this.mutateHaving();
            }
            case AND: {
                return this.mutateAnd();
            }
            case OR: {
                return this.mutateOr();
            }
            case LIMIT: {
                return this.mutateLimit();
            }
        }
        throw new AssertionError((Object)m);
    }

    protected boolean mutateJoin() {
        throw new UnsupportedOperationException();
    }

    protected boolean mutateDistinct() {
        throw new UnsupportedOperationException();
    }

    protected boolean mutateWhere() {
        throw new UnsupportedOperationException();
    }

    protected boolean mutateGroupBy() {
        throw new UnsupportedOperationException();
    }

    protected boolean mutateHaving() {
        throw new UnsupportedOperationException();
    }

    protected boolean mutateAnd() {
        throw new UnsupportedOperationException();
    }

    protected boolean mutateOr() {
        throw new UnsupportedOperationException();
    }

    protected boolean mutateLimit() {
        throw new UnsupportedOperationException();
    }

    protected static enum Mutator {
        JOIN,
        DISTINCT,
        WHERE,
        GROUPBY,
        HAVING,
        AND,
        OR,
        LIMIT;


        public static Mutator getRandomExcept(Mutator ... exclude) {
            Mutator[] values = (Mutator[])Arrays.stream(Mutator.values()).filter(m -> !Arrays.asList(exclude).contains(m)).toArray(Mutator[]::new);
            return Randomly.fromOptions(values);
        }
    }
}

