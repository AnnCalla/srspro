/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.ast;

import java.util.List;
import sqlancer.cockroachdb.ast.CockroachDBExpression;

public class CockroachDBInOperation
implements CockroachDBExpression {
    private final CockroachDBExpression left;
    private final List<CockroachDBExpression> right;

    public CockroachDBInOperation(CockroachDBExpression left, List<CockroachDBExpression> right) {
        this.left = left;
        this.right = right;
    }

    public CockroachDBExpression getLeft() {
        return this.left;
    }

    public List<CockroachDBExpression> getRight() {
        return this.right;
    }
}

