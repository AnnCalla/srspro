/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.ast.newast;

import java.util.List;
import sqlancer.common.ast.newast.Node;

public class NewCaseOperatorNode<T>
implements Node<T> {
    private final List<Node<T>> conditions;
    private final List<Node<T>> expressions;
    private final Node<T> elseExpr;
    private final Node<T> switchCondition;

    public NewCaseOperatorNode(Node<T> switchCondition, List<Node<T>> conditions, List<Node<T>> expressions, Node<T> elseExpr) {
        this.switchCondition = switchCondition;
        this.conditions = conditions;
        this.expressions = expressions;
        this.elseExpr = elseExpr;
        if (conditions.size() != expressions.size()) {
            throw new IllegalArgumentException();
        }
    }

    public Node<T> getSwitchCondition() {
        return this.switchCondition;
    }

    public List<Node<T>> getConditions() {
        return this.conditions;
    }

    public List<Node<T>> getExpressions() {
        return this.expressions;
    }

    public Node<T> getElseExpr() {
        return this.elseExpr;
    }
}

