/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.ast;

import sqlancer.common.ast.UnaryNode;
import sqlancer.common.visitor.UnaryOperation;
import sqlancer.mysql.ast.MySQLExpression;

public class MySQLCollate
extends UnaryNode<MySQLExpression>
implements MySQLExpression {
    private final String collate;

    public MySQLCollate(MySQLExpression expr, String text) {
        super(expr);
        this.collate = text;
    }

    @Override
    public String getOperatorRepresentation() {
        return String.format("COLLATE '%s'", this.collate);
    }

    @Override
    public UnaryOperation.OperatorKind getOperatorKind() {
        return UnaryOperation.OperatorKind.POSTFIX;
    }
}

