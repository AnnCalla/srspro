/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.ast;

import sqlancer.cockroachdb.ast.CockroachDBExpression;
import sqlancer.common.ast.UnaryNode;
import sqlancer.common.visitor.UnaryOperation;

public class CockroachDBNotOperation
extends UnaryNode<CockroachDBExpression>
implements CockroachDBExpression {
    public CockroachDBNotOperation(CockroachDBExpression expr) {
        super(expr);
    }

    @Override
    public String getOperatorRepresentation() {
        return "NOT";
    }

    @Override
    public UnaryOperation.OperatorKind getOperatorKind() {
        return UnaryOperation.OperatorKind.PREFIX;
    }
}

