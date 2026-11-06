/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.ast;

import java.util.List;
import sqlancer.Randomly;
import sqlancer.common.ast.FunctionNode;
import sqlancer.tidb.ast.TiDBExpression;

public class TiDBAggregate
extends FunctionNode<TiDBAggregate.TiDBAggregateFunction, TiDBExpression>
implements TiDBExpression {
    public TiDBAggregate(List<TiDBExpression> args, TiDBAggregateFunction func) {
        super(func, args);
    }

    public static enum TiDBAggregateFunction {
        AVG(1),
        BIT_AND(1),
        BIT_OR(1),
        COUNT(1),
        SUM(1),
        MIN(1),
        MAX(1);

        private int nrArgs;

        private TiDBAggregateFunction(int nrArgs) {
            this.nrArgs = nrArgs;
        }

        public static TiDBAggregateFunction getRandom() {
            return Randomly.fromOptions(TiDBAggregateFunction.values());
        }

        public int getNrArgs() {
            return this.nrArgs;
        }
    }
}

