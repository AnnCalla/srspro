/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.common.ast.newast;

import java.util.List;
import sqlancer.common.ast.newast.ColumnReferenceNode;
import sqlancer.common.ast.newast.NewAliasNode;
import sqlancer.common.ast.newast.NewBetweenOperatorNode;
import sqlancer.common.ast.newast.NewBinaryOperatorNode;
import sqlancer.common.ast.newast.NewCaseOperatorNode;
import sqlancer.common.ast.newast.NewFunctionNode;
import sqlancer.common.ast.newast.NewInOperatorNode;
import sqlancer.common.ast.newast.NewOrderingTerm;
import sqlancer.common.ast.newast.NewPostfixTextNode;
import sqlancer.common.ast.newast.NewTernaryNode;
import sqlancer.common.ast.newast.NewUnaryPostfixOperatorNode;
import sqlancer.common.ast.newast.NewUnaryPrefixOperatorNode;
import sqlancer.common.ast.newast.Node;
import sqlancer.common.ast.newast.TableReferenceNode;
import sqlancer.common.schema.AbstractTable;
import sqlancer.common.schema.AbstractTableColumn;

public abstract class NewToStringVisitor<E> {
    protected final StringBuilder sb = new StringBuilder();

    public void visit(Node<E> expr) {
        assert (expr != null);
        if (expr instanceof ColumnReferenceNode) {
            this.sb.append(((AbstractTableColumn)((ColumnReferenceNode)expr).getColumn()).getFullQualifiedName());
        } else if (expr instanceof NewUnaryPostfixOperatorNode) {
            this.visit((NewUnaryPostfixOperatorNode)expr);
        } else if (expr instanceof NewUnaryPrefixOperatorNode) {
            this.visit((NewUnaryPrefixOperatorNode)expr);
        } else if (expr instanceof NewBinaryOperatorNode) {
            this.visit((NewBinaryOperatorNode)expr);
        } else if (expr instanceof TableReferenceNode) {
            this.visit((TableReferenceNode)expr);
        } else if (expr instanceof NewFunctionNode) {
            this.visit((NewFunctionNode)expr);
        } else if (expr instanceof NewBetweenOperatorNode) {
            this.visit((NewBetweenOperatorNode)expr);
        } else if (expr instanceof NewInOperatorNode) {
            this.visit((NewInOperatorNode)expr);
        } else if (expr instanceof NewCaseOperatorNode) {
            this.visit((NewCaseOperatorNode)expr);
        } else if (expr instanceof NewOrderingTerm) {
            this.visit((NewOrderingTerm)expr);
        } else if (expr instanceof NewAliasNode) {
            this.visit((NewAliasNode)expr);
        } else if (expr instanceof NewPostfixTextNode) {
            this.visit((NewPostfixTextNode)expr);
        } else if (expr instanceof NewTernaryNode) {
            this.visit((NewTernaryNode)expr);
        } else {
            this.visitSpecific(expr);
        }
    }

    public void visit(List<Node<E>> expressions) {
        for (int i = 0; i < expressions.size(); ++i) {
            if (i != 0) {
                this.sb.append(", ");
            }
            this.visit(expressions.get(i));
        }
    }

    public void visit(NewPostfixTextNode<E> postFixText) {
        this.visit(postFixText.getExpr());
        this.sb.append(postFixText.getText());
    }

    public void visit(TableReferenceNode<E, ?> tableRef) {
        this.sb.append(((AbstractTable)tableRef.getTable()).getName());
    }

    public void visit(NewAliasNode<E> alias) {
        this.visit(alias.getExpr());
        this.sb.append(" AS ");
        this.sb.append(alias.getAlias());
    }

    public void visit(NewOrderingTerm<E> ordering) {
        this.visit(ordering.getExpr());
        this.sb.append(" ");
        this.sb.append((Object)ordering.getOrdering());
    }

    public void visit(NewCaseOperatorNode<E> op) {
        this.sb.append("(CASE ");
        this.visit(op.getSwitchCondition());
        for (int i = 0; i < op.getConditions().size(); ++i) {
            this.sb.append(" WHEN ");
            this.visit(op.getConditions().get(i));
            this.sb.append(" THEN ");
            this.visit(op.getExpressions().get(i));
        }
        if (op.getElseExpr() != null) {
            this.sb.append(" ELSE ");
            this.visit(op.getElseExpr());
        }
        this.sb.append(" END )");
    }

    public void visit(NewBetweenOperatorNode<E> opNode) {
        this.sb.append("(");
        this.visit(opNode.getLeft());
        if (!opNode.isTrue()) {
            this.sb.append(" NOT");
        }
        this.sb.append(" BETWEEN ");
        this.visit(opNode.getMiddle());
        this.sb.append(" AND ");
        this.visit(opNode.getRight());
        this.sb.append(")");
    }

    public void visit(NewUnaryPostfixOperatorNode<E> opNode) {
        this.sb.append("((");
        this.visit(opNode.getExpr());
        this.sb.append(") ");
        this.sb.append(opNode.getOperatorRepresentation());
        this.sb.append(")");
    }

    public void visit(NewFunctionNode<E, ?> funcCall) {
        this.sb.append(funcCall.getFunc().toString());
        this.sb.append("(");
        this.visit(funcCall.getArgs());
        this.sb.append(")");
    }

    public void visit(NewInOperatorNode<E> in) {
        this.sb.append("(");
        this.visit(in.getLeft());
        if (in.isNegated()) {
            this.sb.append(" NOT");
        }
        this.sb.append(" IN (");
        this.visit(in.getRight());
        this.sb.append("))");
    }

    public void visit(NewUnaryPrefixOperatorNode<E> opNode) {
        this.sb.append("(");
        this.sb.append(opNode.getOperatorRepresentation());
        this.sb.append(" ");
        this.visit(opNode.getExpr());
        this.sb.append(")");
    }

    public void visit(NewBinaryOperatorNode<E> opNode) {
        this.sb.append("(");
        this.sb.append("(");
        this.visit(opNode.getLeft());
        this.sb.append(")");
        this.sb.append(opNode.getOperatorRepresentation());
        this.sb.append("(");
        this.visit(opNode.getRight());
        this.sb.append(")");
        this.sb.append(")");
    }

    public void visit(NewTernaryNode<E> ternaryNode) {
        this.sb.append("(");
        this.visit(ternaryNode.getLeft());
        this.sb.append(" ");
        this.sb.append(ternaryNode.getLeftStr());
        this.sb.append(" ");
        this.visit(ternaryNode.getMiddle());
        this.sb.append(" ");
        this.sb.append(ternaryNode.getRightStr());
        this.sb.append(" ");
        this.visit(ternaryNode.getRight());
        this.sb.append(")");
    }

    public String get() {
        return this.sb.toString();
    }

    public abstract void visitSpecific(Node<E> var1);
}

