/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.ast.newast;

import sqlancer.Randomly;
import sqlancer.common.ast.newast.Node;

public class NewOrderingTerm<T>
implements Node<T> {
    private final Node<T> expr;
    private final Ordering ordering;

    public NewOrderingTerm(Node<T> expr, Ordering ordering) {
        this.expr = expr;
        this.ordering = ordering;
    }

    public Node<T> getExpr() {
        return this.expr;
    }

    public Ordering getOrdering() {
        return this.ordering;
    }

    public static enum Ordering {
        ASC,
        DESC;


        public static Ordering getRandom() {
            return Randomly.fromOptions(Ordering.values());
        }
    }
}

