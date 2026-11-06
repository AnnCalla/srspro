/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.visitor;

import java.util.List;
import sqlancer.common.visitor.BinaryOperation;
import sqlancer.common.visitor.NodeVisitor;
import sqlancer.common.visitor.UnaryOperation;

public abstract class ToStringVisitor<T>
extends NodeVisitor<T> {
    protected final StringBuilder sb = new StringBuilder();

    public void visit(BinaryOperation<T> op) {
        this.sb.append('(');
        this.sb.append('(');
        this.visit(op.getLeft());
        this.sb.append(')');
        this.sb.append(op.getOperatorRepresentation());
        this.sb.append('(');
        this.visit(op.getRight());
        this.sb.append(')');
        this.sb.append(')');
    }

    public void visit(UnaryOperation<T> op) {
        if (!op.omitBracketsWhenPrinting()) {
            this.sb.append('(');
        }
        if (op.getOperatorKind() == UnaryOperation.OperatorKind.PREFIX) {
            this.sb.append(op.getOperatorRepresentation());
            this.sb.append(' ');
        }
        if (!op.omitBracketsWhenPrinting()) {
            this.sb.append('(');
        }
        this.visit(op.getExpression());
        if (!op.omitBracketsWhenPrinting()) {
            this.sb.append(')');
        }
        if (op.getOperatorKind() == UnaryOperation.OperatorKind.POSTFIX) {
            this.sb.append(' ');
            this.sb.append(op.getOperatorRepresentation());
        }
        if (!op.omitBracketsWhenPrinting()) {
            this.sb.append(')');
        }
    }

    public void visit(T expr) {
        assert (expr != null);
        if (expr instanceof BinaryOperation) {
            this.visit((BinaryOperation<T>)expr);
        } else if (expr instanceof UnaryOperation) {
            this.visit((UnaryOperation<T>)expr);
        } else {
            this.visitSpecific(expr);
        }
    }

    public abstract void visitSpecific(T var1);

    public void visit(List<T> expressions) {
        for (int i = 0; i < expressions.size(); ++i) {
            if (i != 0) {
                this.sb.append(", ");
            }
            this.visit(expressions.get(i));
        }
    }

    public String get() {
        return this.sb.toString();
    }
}

