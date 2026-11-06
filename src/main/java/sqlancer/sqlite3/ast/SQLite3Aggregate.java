/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.ast;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.sqlite3.SQLite3Provider;
import sqlancer.sqlite3.ast.SQLite3Cast;
import sqlancer.sqlite3.ast.SQLite3Constant;
import sqlancer.sqlite3.ast.SQLite3Expression;
import sqlancer.sqlite3.schema.SQLite3DataType;
import sqlancer.sqlite3.schema.SQLite3Schema;

public class SQLite3Aggregate
extends SQLite3Expression {
    private final SQLite3AggregateFunction func;
    private final List<SQLite3Expression> expr;

    public SQLite3Aggregate(List<SQLite3Expression> expr, SQLite3AggregateFunction func) {
        this.expr = expr;
        this.func = func;
    }

    public SQLite3AggregateFunction getFunc() {
        return this.func;
    }

    public List<SQLite3Expression> getExpr() {
        return this.expr;
    }

    @Override
    public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
        return null;
    }

    @Override
    public SQLite3Constant getExpectedValue() {
        assert (!SQLite3Provider.mustKnowResult);
        return null;
    }

    public static enum SQLite3AggregateFunction {
        AVG{

            @Override
            public SQLite3Constant apply(SQLite3Constant exprVal) {
                return SQLite3Cast.castToReal(exprVal);
            }
        }
        ,
        COUNT{

            @Override
            public SQLite3Constant apply(SQLite3Constant exprVal) {
                int count = exprVal.isNull() ? 0 : 1;
                return SQLite3Constant.createIntConstant(count);
            }
        }
        ,
        COUNT_ALL{

            @Override
            public SQLite3Constant apply(SQLite3Constant exprVal) {
                return SQLite3Constant.createIntConstant(1L);
            }
        }
        ,
        GROUP_CONCAT{

            @Override
            public SQLite3Constant apply(SQLite3Constant exprVal) {
                SQLite3Constant castToText = SQLite3Cast.castToText(exprVal);
                if (castToText == null && SQLite3Provider.mustKnowResult) {
                    throw new IgnoreMeException();
                }
                return castToText;
            }
        }
        ,
        MAX{

            @Override
            public SQLite3Constant apply(SQLite3Constant exprVal) {
                return exprVal;
            }
        }
        ,
        MIN{

            @Override
            public SQLite3Constant apply(SQLite3Constant exprVal) {
                return exprVal;
            }
        }
        ,
        SUM{

            @Override
            public SQLite3Constant apply(SQLite3Constant exprVal) {
                return SQLite3Cast.castToReal(exprVal);
            }
        }
        ,
        TOTAL{

            @Override
            public SQLite3Constant apply(SQLite3Constant exprVal) {
                if (exprVal.isNull()) {
                    return SQLite3Constant.createRealConstant(0.0);
                }
                return SQLite3Cast.castToReal(exprVal);
            }
        };


        public abstract SQLite3Constant apply(SQLite3Constant var1);

        public static SQLite3AggregateFunction getRandom() {
            ArrayList<SQLite3AggregateFunction> functions = new ArrayList<SQLite3AggregateFunction>(Arrays.asList(SQLite3AggregateFunction.values()));
            if (SQLite3Provider.mustKnowResult) {
                functions.remove((Object)SUM);
                functions.remove((Object)TOTAL);
                functions.remove((Object)GROUP_CONCAT);
            }
            return Randomly.fromOptions(SQLite3AggregateFunction.values());
        }

        public static SQLite3AggregateFunction getRandom(SQLite3DataType type) {
            return Randomly.fromOptions(SQLite3AggregateFunction.values());
        }
    }
}

