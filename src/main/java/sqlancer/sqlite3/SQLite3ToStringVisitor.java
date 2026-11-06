/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.common.visitor.ToStringVisitor;
import sqlancer.sqlite3.SQLite3Visitor;
import sqlancer.sqlite3.ast.SQLite3Aggregate;
import sqlancer.sqlite3.ast.SQLite3Case;
import sqlancer.sqlite3.ast.SQLite3Cast;
import sqlancer.sqlite3.ast.SQLite3Constant;
import sqlancer.sqlite3.ast.SQLite3Expression;
import sqlancer.sqlite3.ast.SQLite3Function;
import sqlancer.sqlite3.ast.SQLite3RowValueExpression;
import sqlancer.sqlite3.ast.SQLite3Select;
import sqlancer.sqlite3.ast.SQLite3SetClause;
import sqlancer.sqlite3.ast.SQLite3WindowFunction;
import sqlancer.sqlite3.ast.SQLite3WindowFunctionExpression;
import sqlancer.sqlite3.schema.SQLite3DataType;
import sqlancer.sqlite3.schema.SQLite3Schema;

public class SQLite3ToStringVisitor
extends ToStringVisitor<SQLite3Expression>
implements SQLite3Visitor {
    public boolean fullyQualifiedNames = true;

    @Override
    public void visitSpecific(SQLite3Expression expr) {
        SQLite3Visitor.super.visit(expr);
    }

    protected void asHexString(long intVal) {
        String hexVal = Long.toHexString(intVal);
        String prefix = Randomly.getBoolean() ? "0x" : "0X";
        this.sb.append(prefix);
        this.sb.append(hexVal);
    }

    @Override
    public void visit(SQLite3Expression.BetweenOperation op) {
        this.sb.append("(");
        this.sb.append("(");
        this.visit(op.getExpression());
        this.sb.append(")");
        if (op.isNegated()) {
            this.sb.append(" NOT");
        }
        this.sb.append(" BETWEEN ");
        this.sb.append("(");
        this.visit(op.getLeft());
        this.sb.append(")");
        this.sb.append(" AND ");
        this.sb.append("(");
        this.visit(op.getRight());
        this.sb.append(")");
        this.sb.append(")");
    }

    @Override
    public void visit(SQLite3Expression.SQLite3ColumnName c) {
        if (this.fullyQualifiedNames && c.getColumn().getTable() != null) {
            this.sb.append(((SQLite3Schema.SQLite3Table)c.getColumn().getTable()).getName());
            this.sb.append('.');
        }
        this.sb.append(c.getColumn().getName());
    }

    @Override
    public void visit(SQLite3Expression.Function f) {
        this.sb.append(f.getName());
        this.sb.append("(");
        this.visit(f.getArguments());
        this.sb.append(")");
    }

    @Override
    public void visit(SQLite3Select s, boolean inner) {
        if (s.getWithClause() != null) {
            this.visit(s.getWithClause());
            this.sb.append(" ");
        }
        this.sb.append("SELECT ");
        switch (s.getFromOptions()) {
            case DISTINCT: {
                this.sb.append("DISTINCT ");
                break;
            }
            case ALL: {
                this.sb.append(Randomly.fromOptions("ALL ", ""));
                break;
            }
            default: {
                throw new AssertionError((Object)s.getFromOptions());
            }
        }
        if (s.getFetchColumns() == null) {
            this.sb.append("*");
        } else {
            this.visit(s.getFetchColumns());
        }
        this.sb.append(" FROM ");
        for (int i = 0; i < s.getFromList().size(); ++i) {
            if (i != 0) {
                this.sb.append(", ");
            }
            if (s.getFromList().get(i) instanceof SQLite3Select) {
                this.sb.append("(");
                this.visit(s.getFromList().get(i));
                this.sb.append(")");
                continue;
            }
            this.visit(s.getFromList().get(i));
        }
        for (SQLite3Expression.Join j : s.getJoinClauses()) {
            this.visit(j);
        }
        if (s.getWhereClause() != null) {
            SQLite3Expression whereClause = s.getWhereClause();
            this.sb.append(" WHERE (");
            this.visit(whereClause);
            this.sb.append(")");
        }
        if (!s.getGroupByClause().isEmpty()) {
            this.sb.append(" ");
            this.sb.append("GROUP BY ");
            this.visit(s.getGroupByClause());
        }
        if (s.getHavingClause() != null) {
            this.sb.append(" HAVING ");
            this.visit(s.getHavingClause());
        }
        if (!s.getOrderByClause().isEmpty()) {
            this.sb.append(" ORDER BY ");
            this.visit(s.getOrderByClause());
        }
        if (s.getLimitClause() != null) {
            this.sb.append(" LIMIT ");
            this.visit(s.getLimitClause());
        }
        if (s.getOffsetClause() != null) {
            this.sb.append(" OFFSET ");
            this.visit(s.getOffsetClause());
        }
    }

    @Override
    public void visit(SQLite3Constant c) {
        if (c.isNull()) {
            this.sb.append("NULL");
        } else {
            switch (c.getDataType()) {
                case INT: {
                    if (!c.isHex() || c.asInt() == Long.MIN_VALUE) {
                        this.sb.append(c.asInt());
                        break;
                    }
                    long intVal = c.asInt();
                    this.asHexString(intVal);
                    break;
                }
                case REAL: {
                    double asDouble = c.asDouble();
                    if (Double.POSITIVE_INFINITY == asDouble) {
                        this.sb.append("1e500");
                        break;
                    }
                    if (Double.NEGATIVE_INFINITY == asDouble) {
                        this.sb.append("-1e500");
                        break;
                    }
                    if (Double.isNaN(asDouble)) {
                        this.sb.append("1e500 / 1e500");
                        break;
                    }
                    this.sb.append(asDouble);
                    break;
                }
                case TEXT: {
                    this.sb.append("'");
                    this.sb.append(c.asString().replace("'", "''"));
                    this.sb.append("'");
                    break;
                }
                case BINARY: {
                    this.sb.append('x');
                    this.sb.append("'");
                    byte[] arr = c.getValue() instanceof byte[] ? c.asBinary() : c.asString().getBytes(SQLite3Cast.DEFAULT_ENCODING);
                    this.sb.append(SQLite3Visitor.byteArrayToHex(arr));
                    this.sb.append("'");
                    break;
                }
                default: {
                    throw new AssertionError((Object)c.getDataType());
                }
            }
        }
    }

    @Override
    public void visit(SQLite3Expression.Join join) {
        this.sb.append(" ");
        switch (join.getType()) {
            case CROSS: {
                this.sb.append("CROSS JOIN ");
                this.sb.append(join.getTable().getName());
                break;
            }
            case INNER: {
                this.sb.append("INNER JOIN ");
                this.sb.append(join.getTable().getName());
                if (join.getOnClause() == null) break;
                this.sb.append(" ON ");
                this.visit(join.getOnClause());
                break;
            }
            case NATURAL: {
                this.sb.append("NATURAL JOIN ");
                this.sb.append(join.getTable().getName());
                break;
            }
            case OUTER: {
                this.sb.append("LEFT JOIN ");
                this.sb.append(join.getTable().getName());
                if (join.getOnClause() == null) break;
                this.sb.append(" ON ");
                this.visit(join.getOnClause());
                break;
            }
            case RIGHT: {
                this.sb.append("RIGHT JOIN ");
                this.sb.append(join.getTable().getName());
                if (join.getOnClause() == null) break;
                this.sb.append(" ON ");
                this.visit(join.getOnClause());
                break;
            }
            case FULL: {
                this.sb.append("FULL JOIN ");
                this.sb.append(join.getTable().getName());
                if (join.getOnClause() == null) break;
                this.sb.append(" ON ");
                this.visit(join.getOnClause());
                break;
            }
            case SEMI: {
                this.sb.append(" WHERE EXISTS (SELECT 1 FROM ");
                this.sb.append(join.getTable().getName());
                this.sb.append(" WHERE ");
                if (join.getOnClause() != null) {
                    this.visit(join.getOnClause());
                }
                this.sb.append(")");
                break;
            }
            case ANTI: {
                this.sb.append(" WHERE NOT EXISTS (SELECT 1 FROM ");
                this.sb.append(join.getTable().getName());
                this.sb.append(" WHERE ");
                if (join.getOnClause() != null) {
                    this.visit(join.getOnClause());
                }
                this.sb.append(")");
                break;
            }
            default: {
                throw new AssertionError((Object)join.getType());
            }
        }
    }

    @Override
    public void visit(SQLite3Expression.SQLite3OrderingTerm term) {
        this.visit(term.getExpression());
        this.sb.append(" ");
        this.sb.append(term.getOrdering().toString());
    }

    @Override
    public void visit(SQLite3Expression.CollateOperation op) {
        this.visit(op.getExpression());
        this.sb.append(" COLLATE ");
        this.sb.append((Object)op.getCollate());
    }

    @Override
    public void visit(SQLite3Expression.Cast cast) {
        this.sb.append("CAST(");
        this.visit(cast.getExpression());
        this.sb.append(" AS ");
        this.visit(cast.getType());
        this.sb.append(")");
    }

    @Override
    public void visit(SQLite3Expression.TypeLiteral literal) {
        this.sb.append((Object)literal.getType());
    }

    @Override
    public void visit(SQLite3Expression.InOperation op) {
        this.sb.append("(");
        this.visit(op.getLeft());
        this.sb.append(" IN ");
        if (op.getRightExpressionList() != null) {
            this.sb.append("(");
            this.visit(op.getRightExpressionList());
            this.sb.append(")");
        } else if (op.getRightSelect() instanceof SQLite3Expression.SQLite3TableReference) {
            this.visit(op.getRightSelect());
        } else {
            this.sb.append("(");
            this.visit(op.getRightSelect());
            this.sb.append(")");
        }
        this.sb.append(")");
    }

    @Override
    public void visit(SQLite3Expression.Subquery query) {
        this.sb.append(query.getQuery());
    }

    @Override
    public void visit(SQLite3Expression.SQLite3Exist exist) {
        if (exist.getNegated()) {
            this.sb.append(" NOT");
        }
        this.sb.append(" EXISTS ");
        if (exist.getExpression() instanceof SQLite3SetClause) {
            this.sb.append("(");
        }
        this.visit(exist.getExpression());
        if (exist.getExpression() instanceof SQLite3SetClause) {
            this.sb.append(")");
        }
        this.sb.append("");
    }

    @Override
    public void visit(SQLite3Aggregate aggr) {
        if (aggr.getFunc() == SQLite3Aggregate.SQLite3AggregateFunction.COUNT_ALL) {
            this.sb.append("COUNT(*)");
        } else {
            this.sb.append((Object)aggr.getFunc());
            this.sb.append("(");
            this.visit(aggr.getExpr());
            this.sb.append(")");
        }
    }

    @Override
    public String get() {
        return this.sb.toString();
    }

    @Override
    public void visit(SQLite3Function func) {
        this.sb.append((Object)func.getFunc());
        this.sb.append("(");
        this.visit(func.getArgs());
        this.sb.append(")");
    }

    @Override
    public void visit(SQLite3Expression.SQLite3Distinct distinct) {
        this.sb.append("DISTINCT ");
        this.visit(distinct.getExpression());
    }

    @Override
    public void visit(SQLite3Case.SQLite3CaseWithoutBaseExpression casExpr) {
        this.sb.append("CASE");
        for (SQLite3Case.CasePair pair : casExpr.getPairs()) {
            this.sb.append(" WHEN ");
            this.visit(pair.getCond());
            this.sb.append(" THEN ");
            this.visit(pair.getThen());
        }
        if (casExpr.getElseExpr() != null) {
            this.sb.append(" ELSE ");
            this.visit(casExpr.getElseExpr());
        }
        this.sb.append(" END");
    }

    @Override
    public void visit(SQLite3Case.SQLite3CaseWithBaseExpression casExpr) {
        this.sb.append("CASE ");
        this.visit(casExpr.getBaseExpr());
        this.sb.append(" ");
        for (SQLite3Case.CasePair pair : casExpr.getPairs()) {
            this.sb.append(" WHEN ");
            this.visit(pair.getCond());
            this.sb.append(" THEN ");
            this.visit(pair.getThen());
        }
        if (casExpr.getElseExpr() != null) {
            this.sb.append(" ELSE ");
            this.visit(casExpr.getElseExpr());
        }
        this.sb.append(" END");
    }

    @Override
    public void visit(SQLite3WindowFunction func) {
        this.sb.append((Object)func.getFunc());
        this.sb.append("(");
        this.visit(func.getArgs());
        this.sb.append(")");
    }

    @Override
    public void visit(SQLite3Expression.MatchOperation match) {
        this.visit(match.getLeft());
        this.sb.append(" MATCH ");
        this.visit(match.getRight());
    }

    @Override
    public void visit(SQLite3RowValueExpression rw) {
        this.sb.append("(");
        this.visit(rw.getExpressions());
        this.sb.append(")");
    }

    @Override
    public void visit(SQLite3Expression.SQLite3Text func) {
        this.sb.append(func.getText());
    }

    @Override
    public void visit(SQLite3WindowFunctionExpression windowFunction) {
        this.visit(windowFunction.getBaseWindowFunction());
        if (windowFunction.getFilterClause() != null) {
            this.sb.append(" FILTER(WHERE ");
            this.visit(windowFunction.getFilterClause());
            this.sb.append(")");
        }
        this.sb.append(" OVER (");
        if (!windowFunction.getPartitionBy().isEmpty()) {
            this.sb.append(" PARTITION BY ");
            this.visit(windowFunction.getPartitionBy());
        }
        if (!windowFunction.getOrderBy().isEmpty()) {
            this.sb.append(" ORDER BY ");
            this.visit(windowFunction.getOrderBy());
        }
        if (windowFunction.getFrameSpec() != null) {
            this.sb.append(" ");
            this.sb.append((Object)windowFunction.getFrameSpecKind());
            this.sb.append(" ");
            this.visit(windowFunction.getFrameSpec());
            if (windowFunction.getExclude() != null) {
                this.sb.append(" ");
                this.sb.append(windowFunction.getExclude().getString());
            }
        }
        this.sb.append(")");
    }

    @Override
    public void visit(SQLite3WindowFunctionExpression.SQLite3WindowFunctionFrameSpecTerm term) {
        if (term.getExpression() != null) {
            this.visit(term.getExpression());
        }
        this.sb.append(" ");
        this.sb.append(term.getKind().getString());
    }

    @Override
    public void visit(SQLite3WindowFunctionExpression.SQLite3WindowFunctionFrameSpecBetween between) {
        this.sb.append("BETWEEN ");
        this.visit(between.getLeft());
        this.sb.append(" AND ");
        this.visit(between.getRight());
    }

    @Override
    public void visit(SQLite3Expression.SQLite3TableReference tableReference) {
        this.sb.append(tableReference.getTable().getName());
        if (tableReference.getIndexedBy() == null) {
            if (Randomly.getBooleanWithSmallProbability()) {
                this.sb.append(" NOT INDEXED");
            }
        } else {
            this.sb.append(" INDEXED BY ");
            this.sb.append(tableReference.getIndexedBy());
        }
    }

    private void visit(SQLite3Expression ... expressions) {
        this.visit(Arrays.asList(expressions));
    }

    @Override
    public void visit(SQLite3SetClause set) {
        this.sb.append(SQLite3Visitor.asString(set.getLeft()));
        this.sb.append(" ");
        this.sb.append(set.getType().getTextRepresentation());
        this.sb.append(" ");
        this.sb.append(SQLite3Visitor.asString(set.getRight()));
    }

    @Override
    public void visit(SQLite3Expression.SQLite3Alias alias) {
        this.sb.append("(");
        this.visit(alias.getOriginalExpression());
        this.sb.append(")");
        this.sb.append(" AS ");
        this.visit(alias.getAliasExpression());
    }

    @Override
    public void visit(SQLite3Expression.SQLite3WithClause withClause) {
        this.sb.append("WITH ");
        this.visit(withClause.getLeft());
        this.sb.append(" AS ");
        this.visit(withClause.getRight());
    }

    @Override
    public void visit(SQLite3Expression.SQLite3TableAndColumnRef tableAndColumnRef) {
        this.sb.append(tableAndColumnRef.getString());
    }

    @Override
    public void visit(SQLite3Expression.SQLite3Values values) {
        Map<String, List<SQLite3Constant>> vs = values.getValues();
        int size = vs.get(vs.keySet().iterator().next()).size();
        List<String> columnNames = values.getColumns().stream().map(c -> c.getName()).collect(Collectors.toList());
        this.sb.append("(VALUES ");
        for (int i = 0; i < size; ++i) {
            this.sb.append("(");
            Boolean isFirstColumn = true;
            for (String name : columnNames) {
                if (!isFirstColumn.booleanValue()) {
                    this.sb.append(", ");
                }
                if (vs.get(name).get(i).getDataType() == SQLite3DataType.NULL) {
                    this.visit(vs.get(name).get(i));
                } else {
                    this.sb.append("(CAST(");
                    this.visit(vs.get(name).get(i));
                    this.sb.append(" AS ");
                    this.sb.append(vs.get(name).get(i).getDataType().toString());
                    this.sb.append("))");
                }
                isFirstColumn = false;
            }
            this.sb.append(")");
            if (i >= size - 1) continue;
            this.sb.append(", ");
        }
        this.sb.append(")");
    }

    @Override
    public void visit(SQLite3Expression.SQLite3ExpressionBag expr) {
        this.visit(expr.getInnerExpr());
    }

    @Override
    public void visit(SQLite3Expression.SQLite3Typeof expr) {
        this.sb.append("typeof(");
        this.visit(expr.getInnerExpr());
        this.sb.append(")");
    }

    @Override
    public void visit(SQLite3Expression.SQLite3ResultMap tableSummary) {
        SQLite3Expression.SQLite3Values values = tableSummary.getValues();
        List<SQLite3Expression.SQLite3ColumnName> columnRefs = tableSummary.getColumns();
        List<SQLite3Constant> summary = tableSummary.getSummary();
        Map<String, List<SQLite3Constant>> vs = values.getValues();
        int size = vs.get(vs.keySet().iterator().next()).size();
        if (size == 0) {
            throw new AssertionError((Object)"The result of the expression must not be empty.");
        }
        List<String> columnNames = values.getColumns().stream().map(c -> c.getName()).collect(Collectors.toList());
        this.sb.append(" CASE ");
        for (int i = 0; i < size; ++i) {
            this.sb.append("WHEN ");
            for (int j = 0; j < columnNames.size(); ++j) {
                this.visit(columnRefs.get(j));
                if (vs.get(columnNames.get(j)).get(i) instanceof SQLite3Constant.SQLite3NullConstant) {
                    this.sb.append(" IS NULL");
                } else {
                    this.sb.append(" = ");
                    this.sb.append(vs.get(columnNames.get(j)).get(i).toString());
                }
                if (j >= columnNames.size() - 1) continue;
                this.sb.append(" AND ");
            }
            this.sb.append(" THEN ");
            this.visit(summary.get(i));
            this.sb.append(" ");
        }
        this.sb.append("END ");
    }

    public static String asString(SQLite3Expression expr) {
        SQLite3ToStringVisitor visitor = new SQLite3ToStringVisitor();
        visitor.visit(expr);
        return visitor.get();
    }
}

