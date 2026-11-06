/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.ast;

import sqlancer.cockroachdb.ast.CockroachDBExpression;
import sqlancer.common.ast.UnaryNode;
import sqlancer.common.visitor.UnaryOperation;

public class CockroachDBCollate
extends UnaryNode<CockroachDBExpression>
implements CockroachDBExpression {
    private final String collate;

    public CockroachDBCollate(CockroachDBExpression expr, String collate) {
        super(expr);
        this.collate = collate;
    }

    public String getCollate() {
        return this.collate;
    }

    @Override
    public String getOperatorRepresentation() {
        return "COLLATE " + this.collate;
    }

    @Override
    public UnaryOperation.OperatorKind getOperatorKind() {
        return UnaryOperation.OperatorKind.POSTFIX;
    }
}

