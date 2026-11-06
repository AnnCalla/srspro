/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.ast.newast;

import sqlancer.common.ast.newast.Node;

public class NewAliasNode<E>
implements Node<E> {
    private final Node<E> expr;
    private final String alias;

    public NewAliasNode(Node<E> expr, String alias) {
        this.expr = expr;
        this.alias = alias;
    }

    public Node<E> getExpr() {
        return this.expr;
    }

    public String getAlias() {
        return this.alias;
    }
}

