/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.ast.newast;

import java.util.List;
import sqlancer.common.ast.newast.Node;

public class NewFunctionNode<T, F>
implements Node<T> {
    protected List<Node<T>> args;
    protected F func;

    public NewFunctionNode(List<Node<T>> args, F func) {
        this.args = args;
        this.func = func;
    }

    public List<Node<T>> getArgs() {
        return this.args;
    }

    public F getFunc() {
        return this.func;
    }
}

