/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.ast;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import sqlancer.Randomly;
import sqlancer.common.gen.UntypedExpressionGenerator;
import sqlancer.mysql.MySQLGlobalState;
import sqlancer.mysql.MySQLSchema;
import sqlancer.mysql.MySQLVisitor;
import sqlancer.mysql.ast.MySQLExpression;
import sqlancer.mysql.ast.MySQLText;
import sqlancer.mysql.gen.MySQLExpressionGenerator;
import sqlancer.mysql.oracle.MySQLPredicateRelations;

public class MySQLJoin
implements MySQLExpression {
    private MySQLSchema.MySQLTable table;
    private MySQLExpression onExpression;
    private JoinType joinType;
    private MySQLExpression leftTable;
    private MySQLExpression rightTable;
    private MySQLExpression condition;

    public MySQLJoin(MySQLJoin other) {
        this.joinType = other.joinType;
        this.table = other.table;
        this.onExpression = other.onExpression;
    }

    public MySQLJoin(JoinType joinType, MySQLSchema.MySQLTable table, MySQLExpression onExpression) {
        this.joinType = joinType;
        this.table = table;
        this.onExpression = onExpression;
    }

    public MySQLSchema.MySQLTable getTable() {
        return this.table;
    }

    public MySQLExpression getOnClause() {
        return this.onExpression;
    }

    public JoinType getType() {
        return this.joinType;
    }

    public void setOnClause(MySQLExpression onExpression) {
        this.onExpression = onExpression;
    }

    public MySQLExpression getCondition() {
        return this.condition;
    }

    public MySQLJoin(MySQLExpression condition) {
        this.condition = condition;
    }

    public void setType(JoinType joinType) {
        this.joinType = joinType;
    }

    public MySQLExpression getLeftTable() {
        return this.leftTable;
    }

    public MySQLExpression getRightTable() {
        return this.rightTable;
    }

    public static List<MySQLJoin> getRandomJoinClauses(List<MySQLSchema.MySQLTable> tables, MySQLGlobalState globalState) {
        ArrayList<MySQLJoin> joinStatements = new ArrayList<MySQLJoin>();
        ArrayList<JoinType> options = new ArrayList<JoinType>(Arrays.asList(JoinType.values()));
        ArrayList columns = new ArrayList();
        if (tables.size() > 1) {
            int numJoinClauses = (int)Randomly.getNotCachedInteger(0, tables.size());
            if (numJoinClauses > 1) {
                options.remove((Object)JoinType.NATURAL);
            }
            for (int i = 0; i < numJoinClauses; ++i) {
                MySQLSchema.MySQLTable table = Randomly.fromList(tables);
                tables.remove(table);
                columns.addAll(table.getColumns());
                MySQLExpressionGenerator joinGen = (MySQLExpressionGenerator)new MySQLExpressionGenerator(globalState).setColumns(columns);
                MySQLExpression onExpression = (MySQLExpression)joinGen.generateExpression();
                JoinType joinType = Randomly.fromList(options);
                if (joinType == JoinType.NATURAL) {
                    onExpression = null;
                }
                MySQLJoin j = new MySQLJoin(joinType, table, onExpression);
                joinStatements.add(j);
            }
        }
        return joinStatements;
    }

    public static List<MySQLJoin> getJoin(List<MySQLSchema.MySQLTable> tableList, MySQLGlobalState globalState, JoinType joinType) {
        ArrayList<MySQLJoin> joinExpressions = new ArrayList<MySQLJoin>();
        if (tableList.size() >= 2) {
            MySQLSchema.MySQLTable leftTable = tableList.get(0);
            MySQLSchema.MySQLTable rightTable = tableList.get(1);
            ArrayList<MySQLSchema.MySQLColumn> leftTableColumns = new ArrayList<MySQLSchema.MySQLColumn>(leftTable.getColumns());
            ArrayList<MySQLSchema.MySQLColumn> rightTableColumns = new ArrayList<MySQLSchema.MySQLColumn>(rightTable.getColumns());
            List<MySQLSchema.MySQLColumn> sameTypeColumns = MySQLJoin.getSameTypeColumns(leftTableColumns, rightTableColumns);
            MySQLText onExpression = null;
            if (joinType == JoinType.NATURAL || joinType == JoinType.CROSS) {
                onExpression = null;
            } else if (sameTypeColumns == null) {
                int choice = (int)Randomly.getNotCachedInteger(1, 3);
                switch (choice) {
                    case 1: {
                        String[] operators = new String[]{"IS NULL", "IS NOT NULL"};
                        String selectedOperator = Randomly.fromOptions(operators);
                        onExpression = new MySQLText(((MySQLSchema.MySQLColumn)rightTableColumns.get(0)).getFullQualifiedName() + " " + selectedOperator);
                        break;
                    }
                    case 2: {
                        String[] operators = new String[]{" TRUE", " FALSE"};
                        String selectedOperator = Randomly.fromOptions(operators);
                        onExpression = new MySQLText(selectedOperator);
                        break;
                    }
                }
            } else {
                int choice = (int)Randomly.getNotCachedInteger(1, 3);
                switch (choice) {
                    case 1: {
                        String[] operators = new String[]{">", ">=", "=", "!=", "<=", "<", "LIKE"};
                        String selectedOperator = Randomly.fromOptions(operators);
                        onExpression = new MySQLText(sameTypeColumns.get(0).getFullQualifiedName() + " " + selectedOperator + " " + sameTypeColumns.get(1).getFullQualifiedName());
                        break;
                    }
                    case 2: {
                        String[] operators = new String[]{"IN", "NOT IN"};
                        String selectedOperator = Randomly.fromOptions(operators);
                        onExpression = new MySQLText(sameTypeColumns.get(0).getFullQualifiedName() + " " + selectedOperator + " (" + sameTypeColumns.get(1).getFullQualifiedName() + " )");
                        break;
                    }
                }
            }
            joinExpressions.add(new MySQLJoin(joinType, rightTable, onExpression));
            joinExpressions.add(new MySQLJoin(joinType, leftTable, onExpression));
        }
        return joinExpressions;
    }

    public static List<MySQLJoin> getOppositeConditions(List<MySQLSchema.MySQLTable> tables, MySQLGlobalState state, JoinType joinType) {
        List<MySQLPredicateRelations.PredicateFragment> predicates = MySQLPredicateRelations.opposite(tables, columns -> MySQLJoin.legacyPredicate(state, columns));
        if (predicates.isEmpty()) {
            return Collections.emptyList();
        }
        ArrayList<MySQLJoin> joins = new ArrayList<MySQLJoin>();
        for (MySQLPredicateRelations.PredicateFragment predicate : predicates) {
            MySQLText expression = new MySQLText(predicate.sql);
            MySQLJoin join = new MySQLJoin(joinType, tables.get(1), expression);
            join.condition = expression;
            joins.add(join);
        }
        return joins;
    }

    public static List<MySQLJoin> getImpossibleConditions(List<MySQLSchema.MySQLTable> tables, MySQLGlobalState state) {
        MySQLPredicateRelations.PredicateFragment predicate = MySQLPredicateRelations.impossible(tables, columns -> MySQLJoin.legacyPredicate(state, columns));
        MySQLText expression = new MySQLText(predicate.sql);
        MySQLJoin join = new MySQLJoin(expression);
        join.onExpression = expression;
        return Collections.singletonList(join);
    }

    private static MySQLPredicateRelations.PredicateFragment legacyPredicate(MySQLGlobalState state, List<MySQLSchema.MySQLColumn> columns) {
        String sql = MySQLVisitor.asString((MySQLExpression)((UntypedExpressionGenerator)new MySQLExpressionGenerator(state).setColumns(columns)).generateExpression());
        return new MySQLPredicateRelations.PredicateFragment(sql, columns);
    }

    private static List<MySQLSchema.MySQLColumn> getSameTypeColumns(List<MySQLSchema.MySQLColumn> leftTableColumns, List<MySQLSchema.MySQLColumn> rightTableColumns) {
        ArrayList<MySQLSchema.MySQLDataType> leftTableColumnsType = new ArrayList<MySQLSchema.MySQLDataType>();
        ArrayList<MySQLSchema.MySQLDataType> rightTableColumnsType = new ArrayList<MySQLSchema.MySQLDataType>();
        for (MySQLSchema.MySQLColumn item : leftTableColumns) {
            leftTableColumnsType.add((MySQLSchema.MySQLDataType)((Object)item.getType()));
        }
        for (MySQLSchema.MySQLColumn item : rightTableColumns) {
            rightTableColumnsType.add((MySQLSchema.MySQLDataType)((Object)item.getType()));
        }
        ArrayList intersection = new ArrayList(leftTableColumnsType);
        intersection.retainAll(rightTableColumnsType);
        ArrayList<MySQLSchema.MySQLColumn> columns = new ArrayList<MySQLSchema.MySQLColumn>();
        Iterator iterator = intersection.iterator();
        if (iterator.hasNext()) {
            MySQLSchema.MySQLDataType value = (MySQLSchema.MySQLDataType)((Object)iterator.next());
            int index1 = leftTableColumnsType.indexOf((Object)value);
            int index2 = rightTableColumnsType.indexOf((Object)value);
            columns.add(leftTableColumns.get(index1));
            columns.add(rightTableColumns.get(index2));
            return columns;
        }
        return null;
    }

    public static enum JoinType {
        NATURAL,
        INNER,
        STRAIGHT,
        LEFT,
        RIGHT,
        CROSS,
        ANTI,
        SEMI;

    }
}

