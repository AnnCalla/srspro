/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.ast;

import sqlancer.cockroachdb.CockroachDBSchema;
import sqlancer.cockroachdb.ast.CockroachDBExpression;
import sqlancer.common.visitor.UnaryOperation;

public class CockroachDBCast
implements UnaryOperation<CockroachDBExpression>,
CockroachDBExpression {
    private final CockroachDBExpression expr;
    private final CockroachDBSchema.CockroachDBCompositeDataType type;

    public CockroachDBCast(CockroachDBExpression expr, CockroachDBSchema.CockroachDBCompositeDataType type) {
        this.expr = expr;
        this.type = type;
    }

    @Override
    public CockroachDBExpression getExpression() {
        return this.expr;
    }

    @Override
    public String getOperatorRepresentation() {
        return "::" + this.type.toString();
    }

    @Override
    public UnaryOperation.OperatorKind getOperatorKind() {
        return UnaryOperation.OperatorKind.POSTFIX;
    }
}

