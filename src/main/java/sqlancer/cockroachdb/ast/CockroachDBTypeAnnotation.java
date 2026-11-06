/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.ast;

import sqlancer.cockroachdb.CockroachDBSchema;
import sqlancer.cockroachdb.ast.CockroachDBExpression;
import sqlancer.common.ast.UnaryNode;
import sqlancer.common.visitor.UnaryOperation;

public class CockroachDBTypeAnnotation
extends UnaryNode<CockroachDBExpression>
implements CockroachDBExpression {
    private final CockroachDBSchema.CockroachDBCompositeDataType type;

    public CockroachDBTypeAnnotation(CockroachDBExpression expr, CockroachDBSchema.CockroachDBCompositeDataType type) {
        super(expr);
        this.type = type;
    }

    @Override
    public String getOperatorRepresentation() {
        return ":::" + this.type.toString();
    }

    @Override
    public UnaryOperation.OperatorKind getOperatorKind() {
        return UnaryOperation.OperatorKind.POSTFIX;
    }
}

