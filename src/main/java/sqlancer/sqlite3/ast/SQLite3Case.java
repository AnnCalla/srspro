/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.ast;

import java.util.Optional;
import sqlancer.sqlite3.ast.SQLite3Cast;
import sqlancer.sqlite3.ast.SQLite3Constant;
import sqlancer.sqlite3.ast.SQLite3Expression;
import sqlancer.sqlite3.schema.SQLite3Schema;

public abstract class SQLite3Case
extends SQLite3Expression {
    protected final CasePair[] pairs;
    protected final SQLite3Expression elseExpr;

    public SQLite3Case(CasePair[] pairs, SQLite3Expression elseExpr) {
        this.pairs = (CasePair[])pairs.clone();
        this.elseExpr = elseExpr;
    }

    public CasePair[] getPairs() {
        return (CasePair[])this.pairs.clone();
    }

    public SQLite3Expression getElseExpr() {
        return this.elseExpr;
    }

    protected SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCasePairAndElseCollate() {
        for (CasePair c : this.pairs) {
            if (c.getCond().getExplicitCollateSequence() != null) {
                return c.getCond().getExplicitCollateSequence();
            }
            if (c.getThen().getExplicitCollateSequence() == null) continue;
            return c.getThen().getExplicitCollateSequence();
        }
        if (this.elseExpr == null) {
            return null;
        }
        return this.elseExpr.getExplicitCollateSequence();
    }

    public static class SQLite3CaseWithBaseExpression
    extends SQLite3Case {
        private final SQLite3Expression baseExpr;

        public SQLite3CaseWithBaseExpression(SQLite3Expression baseExpr, CasePair[] pairs, SQLite3Expression elseExpr) {
            super(pairs, elseExpr);
            this.baseExpr = baseExpr;
        }

        @Override
        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
            if (this.baseExpr.getExplicitCollateSequence() != null) {
                return this.baseExpr.getExplicitCollateSequence();
            }
            return this.getExplicitCasePairAndElseCollate();
        }

        public SQLite3Expression getBaseExpr() {
            return this.baseExpr;
        }

        @Override
        public SQLite3Constant getExpectedValue() {
            SQLite3Constant baseExprValue = this.baseExpr.getExpectedValue();
            if (baseExprValue == null) {
                return null;
            }
            for (CasePair c : this.pairs) {
                SQLite3Constant whenComparisonValue = c.getCond().getExpectedValue();
                if (whenComparisonValue == null) {
                    return null;
                }
                SQLite3Schema.SQLite3Column.SQLite3CollateSequence seq = this.baseExpr.getExplicitCollateSequence() != null ? this.baseExpr.getExplicitCollateSequence() : (c.getCond().getExplicitCollateSequence() != null ? c.getCond().getExplicitCollateSequence() : (c.getCond().getImplicitCollateSequence() != null ? c.getCond().getImplicitCollateSequence() : (c.getCond().getImplicitCollateSequence() != null ? c.getCond().getImplicitCollateSequence() : SQLite3Schema.SQLite3Column.SQLite3CollateSequence.BINARY)));
                SQLite3Expression.ConstantTuple newVals = SQLite3CaseWithBaseExpression.applyAffinities(this.baseExpr.getAffinity(), c.getCond().getAffinity(), this.baseExpr.getExpectedValue(), c.getCond().getExpectedValue());
                SQLite3Constant equals = newVals.left.applyEquals(newVals.right, seq);
                if (equals.isNull() || equals.asInt() != 1L) continue;
                return c.getThen().getExpectedValue();
            }
            if (this.elseExpr == null) {
                return SQLite3Constant.createNullConstant();
            }
            return this.elseExpr.getExpectedValue();
        }
    }

    public static class SQLite3CaseWithoutBaseExpression
    extends SQLite3Case {
        public SQLite3CaseWithoutBaseExpression(CasePair[] pairs, SQLite3Expression elseExpr) {
            super(pairs, elseExpr);
        }

        @Override
        public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
            return this.getExplicitCasePairAndElseCollate();
        }

        @Override
        public SQLite3Constant getExpectedValue() {
            for (CasePair c : this.pairs) {
                SQLite3Constant expectedValue = c.getCond().getExpectedValue();
                if (expectedValue == null) {
                    return null;
                }
                Optional<Boolean> isTrue = SQLite3Cast.isTrue(expectedValue);
                if (!isTrue.isPresent() || !isTrue.get().booleanValue()) continue;
                return c.getThen().getExpectedValue();
            }
            if (this.elseExpr == null) {
                return SQLite3Constant.createNullConstant();
            }
            return this.elseExpr.getExpectedValue();
        }
    }

    public static class CasePair {
        private final SQLite3Expression cond;
        private final SQLite3Expression then;

        public CasePair(SQLite3Expression cond, SQLite3Expression then) {
            this.cond = cond;
            this.then = then;
        }

        public SQLite3Expression getCond() {
            return this.cond;
        }

        public SQLite3Expression getThen() {
            return this.then;
        }
    }
}

