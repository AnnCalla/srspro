/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.visitor;

public interface BinaryOperation<T> {
    public T getLeft();

    public T getRight();

    public String getOperatorRepresentation();
}

