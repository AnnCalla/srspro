/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.gen;

public interface ExpressionGenerator<E> {
    public E generatePredicate();

    public E negatePredicate(E var1);

    public E isNull(E var1);
}

