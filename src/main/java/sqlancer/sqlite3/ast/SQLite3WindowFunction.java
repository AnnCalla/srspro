/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.ast;

import java.util.List;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.sqlite3.SQLite3GlobalState;
import sqlancer.sqlite3.SQLite3Provider;
import sqlancer.sqlite3.ast.SQLite3Cast;
import sqlancer.sqlite3.ast.SQLite3Constant;
import sqlancer.sqlite3.ast.SQLite3Expression;
import sqlancer.sqlite3.gen.SQLite3ExpressionGenerator;
import sqlancer.sqlite3.schema.SQLite3Schema;

public class SQLite3WindowFunction
extends SQLite3Expression {
    private WindowFunction func;
    private SQLite3Expression[] args;

    public static SQLite3WindowFunction getRandom(List<SQLite3Schema.SQLite3Column> columns, SQLite3GlobalState globalState) {
        WindowFunction func = Randomly.fromOptions(WindowFunction.values());
        SQLite3Expression[] args = new SQLite3Expression[func.nrArgs];
        for (int i = 0; i < args.length; ++i) {
            args[i] = new SQLite3ExpressionGenerator(globalState).setColumns(columns).generateExpression();
        }
        return new SQLite3WindowFunction(func, args);
    }

    public SQLite3WindowFunction(WindowFunction func, SQLite3Expression ... args) {
        this.func = func;
        this.args = (SQLite3Expression[])args.clone();
    }

    public WindowFunction getFunc() {
        return this.func;
    }

    public SQLite3Expression[] getArgs() {
        return (SQLite3Expression[])this.args.clone();
    }

    @Override
    public SQLite3Schema.SQLite3Column.SQLite3CollateSequence getExplicitCollateSequence() {
        return null;
    }

    @Override
    public SQLite3Constant getExpectedValue() {
        if (!SQLite3Provider.mustKnowResult) {
            return null;
        }
        SQLite3Constant[] evaluatedConst = new SQLite3Constant[this.args.length];
        for (int i = 0; i < evaluatedConst.length; ++i) {
            evaluatedConst[i] = this.args[i].getExpectedValue();
            if (evaluatedConst[i] != null) continue;
            throw new IgnoreMeException();
        }
        return this.func.apply(evaluatedConst);
    }

    public static enum WindowFunction {
        ROW_NUMBER{

            @Override
            public SQLite3Constant apply(SQLite3Constant ... args) {
                return SQLite3Constant.createIntConstant(1L);
            }
        }
        ,
        RANK{

            @Override
            public SQLite3Constant apply(SQLite3Constant ... args) {
                return SQLite3Constant.createIntConstant(1L);
            }
        }
        ,
        DENSE_RANK{

            @Override
            public SQLite3Constant apply(SQLite3Constant ... args) {
                return SQLite3Constant.createIntConstant(1L);
            }
        }
        ,
        PERCENT_RANK{

            @Override
            public SQLite3Constant apply(SQLite3Constant ... args) {
                return SQLite3Constant.createRealConstant(0.0);
            }
        }
        ,
        CUME_DIST{

            @Override
            public SQLite3Constant apply(SQLite3Constant ... args) {
                return SQLite3Constant.createRealConstant(1.0);
            }
        }
        ,
        NTILE(1),
        LAG(3),
        LEAD(3),
        FIRST_VALUE(1){

            @Override
            public SQLite3Constant apply(SQLite3Constant ... args) {
                return args[0];
            }
        }
        ,
        LAST_VALUE(1){

            @Override
            public SQLite3Constant apply(SQLite3Constant ... args) {
                return args[0];
            }
        }
        ,
        NTH_VALUE(2){

            @Override
            public SQLite3Constant apply(SQLite3Constant ... args) {
                SQLite3Constant n = SQLite3Cast.castToInt(args[1]);
                if (!n.isNull() && n.asInt() == 1L) {
                    return args[0];
                }
                return SQLite3Constant.createNullConstant();
            }
        };

        int nrArgs;

        private WindowFunction(int nrArgs) {
            this.nrArgs = nrArgs;
        }

        private WindowFunction() {
            this(0);
        }

        public SQLite3Constant apply(SQLite3Constant ... args) {
            if (SQLite3Provider.mustKnowResult) {
                throw new AssertionError();
            }
            return null;
        }

        public int getNrArgs() {
            return this.nrArgs;
        }
    }
}

