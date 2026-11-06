/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.visitor;

public interface UnaryOperation<T> {
    public T getExpression();

    public String getOperatorRepresentation();

    default public boolean omitBracketsWhenPrinting() {
        return false;
    }

    public OperatorKind getOperatorKind();

    public static enum OperatorKind {
        PREFIX,
        POSTFIX;

    }
}

