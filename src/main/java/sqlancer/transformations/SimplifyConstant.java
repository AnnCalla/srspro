/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.transformations;

import java.util.ArrayList;
import java.util.List;
import net.sf.jsqlparser.expression.DoubleValue;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.ExpressionVisitor;
import net.sf.jsqlparser.expression.LongValue;
import net.sf.jsqlparser.expression.StringValue;
import net.sf.jsqlparser.statement.StatementVisitor;
import net.sf.jsqlparser.statement.StatementVisitorAdapter;
import net.sf.jsqlparser.statement.insert.Insert;
import net.sf.jsqlparser.statement.select.Select;
import net.sf.jsqlparser.statement.select.SelectVisitor;
import net.sf.jsqlparser.util.deparser.ExpressionDeParser;
import net.sf.jsqlparser.util.deparser.SelectDeParser;
import sqlancer.transformations.JSQLParserBasedTransformation;

public class SimplifyConstant
extends JSQLParserBasedTransformation {
    public SimplifyConstant() {
        super("simplify constant expressions");
    }

    @Override
    public void apply() {
        super.apply();
        ConstantCollector collector = new ConstantCollector();
        StringBuilder buffer = new StringBuilder();
        final SelectDeParser collectorDeParser = new SelectDeParser((ExpressionVisitor)collector, buffer);
        collector.setSelectVisitor((SelectVisitor)collectorDeParser);
        collector.setBuffer(buffer);
        List<Expression> candidates = collector.getCandidates();
        StatementVisitorAdapter statementVisitor = new StatementVisitorAdapter(){

            public void visit(Insert insert) {
                insert.getSelect().getSelectBody().accept((SelectVisitor)collectorDeParser);
                super.visit(insert);
            }

            public void visit(Select select) {
                select.getSelectBody().accept((SelectVisitor)collectorDeParser);
                super.visit(select);
            }
        };
        this.statement.accept((StatementVisitor)statementVisitor);
        for (Expression e : candidates) {
            if (e instanceof LongValue) {
                this.simplify((LongValue)e);
                continue;
            }
            if (!(e instanceof StringValue)) continue;
            this.simplify((StringValue)e);
        }
    }

    private void simplify(LongValue longValue) {
        long variant = 0L;
        if (!longValue.getStringValue().equals(String.valueOf(variant))) {
            this.tryReplace(longValue, longValue.getStringValue(), String.valueOf(variant), LongValue::setStringValue);
        }
    }

    private void simplify(StringValue stringValue) {
        String variant = "_";
        if (!stringValue.getValue().equals(variant)) {
            this.tryReplace(stringValue, stringValue.getValue(), variant, StringValue::setValue);
        }
    }

    static class ConstantCollector
    extends ExpressionDeParser {
        private final List<Expression> candidates = new ArrayList<Expression>();

        ConstantCollector() {
        }

        public void visit(DoubleValue doubleValue) {
            this.candidates.add((Expression)doubleValue);
            super.visit(doubleValue);
        }

        public void visit(LongValue longValue) {
            this.candidates.add((Expression)longValue);
            super.visit(longValue);
        }

        public void visit(StringValue stringValue) {
            this.candidates.add((Expression)stringValue);
            super.visit(stringValue);
        }

        public List<Expression> getCandidates() {
            return this.candidates;
        }
    }
}

