/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.ast;

import sqlancer.Randomly;
import sqlancer.cockroachdb.ast.CockroachDBExpression;
import sqlancer.cockroachdb.ast.CockroachDBTableReference;
import sqlancer.common.schema.TableIndex;
import sqlancer.common.visitor.UnaryOperation;

public class CockroachDBIndexReference
extends CockroachDBTableReference
implements UnaryOperation<CockroachDBExpression> {
    private final CockroachDBTableReference tableReference;
    private final TableIndex index;

    public CockroachDBIndexReference(CockroachDBTableReference tableReference, TableIndex index) {
        super(tableReference.getTable());
        this.tableReference = tableReference;
        this.index = index;
    }

    @Override
    public CockroachDBExpression getExpression() {
        return this.tableReference;
    }

    @Override
    public String getOperatorRepresentation() {
        if (Randomly.getBoolean()) {
            return String.format("@{FORCE_INDEX=%s}", this.index.getIndexName());
        }
        return String.format("@{FORCE_INDEX=%s,%s}", this.index.getIndexName(), Randomly.fromOptions("ASC", "DESC"));
    }

    @Override
    public UnaryOperation.OperatorKind getOperatorKind() {
        return UnaryOperation.OperatorKind.POSTFIX;
    }

    @Override
    public boolean omitBracketsWhenPrinting() {
        return true;
    }
}

