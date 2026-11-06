/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.ast.newast;

import sqlancer.common.ast.newast.Node;

public class NewPostfixTextNode<T>
implements Node<T> {
    private final Node<T> expr;
    private final String text;

    public NewPostfixTextNode(Node<T> expr, String text) {
        this.expr = expr;
        this.text = text;
    }

    public Node<T> getExpr() {
        return this.expr;
    }

    public String getText() {
        return this.text;
    }
}

