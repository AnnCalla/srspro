/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.ast;

import java.util.List;
import sqlancer.cockroachdb.ast.CockroachDBExpression;
import sqlancer.cockroachdb.ast.CockroachDBFunction;

public class CockroachDBFunctionCall
implements CockroachDBExpression {
    private final CockroachDBFunction function;
    private final List<CockroachDBExpression> arguments;

    public CockroachDBFunctionCall(CockroachDBFunction function, List<CockroachDBExpression> arguments) {
        this.function = function;
        this.arguments = arguments;
    }

    public List<CockroachDBExpression> getArguments() {
        return this.arguments;
    }

    public CockroachDBFunction getFunction() {
        return this.function;
    }

    public String getName() {
        return this.function.getFunctionName();
    }
}

