/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.ast;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import sqlancer.Randomly;
import sqlancer.postgres.PostgresGlobalState;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.ast.PostgresConstant;
import sqlancer.postgres.ast.PostgresExpression;
import sqlancer.postgres.ast.PostgresTableReference;
import sqlancer.postgres.ast.PostgresText;
import sqlancer.postgres.gen.PostgresExpressionGenerator;

public class PostgresJoin
implements PostgresExpression {
    private final PostgresExpression tableReference;
    private PostgresExpression onClause;
    private PostgresJoinType type;
    private final PostgresExpression leftTable;
    private final PostgresExpression rightTable;

    public PostgresJoin(PostgresExpression leftTable, PostgresJoinType type, PostgresExpression rightTable, PostgresExpression onClause) {
        this.tableReference = null;
        this.leftTable = leftTable;
        this.type = type;
        this.rightTable = rightTable;
        this.onClause = onClause;
    }

    public PostgresJoin(PostgresExpression tableReference, PostgresExpression onClause, PostgresJoinType type) {
        this.tableReference = tableReference;
        this.onClause = onClause;
        this.type = type;
        this.leftTable = null;
        this.rightTable = null;
    }

    public PostgresJoin(PostgresExpression leftTable, PostgresExpression rightTable, PostgresJoinType joinType, PostgresExpression whereCondition) {
        this.leftTable = leftTable;
        this.rightTable = rightTable;
        this.type = joinType;
        this.onClause = whereCondition;
        this.tableReference = null;
    }

    public static PostgresJoin createJoin(PostgresExpression left, PostgresExpression right, PostgresJoinType type, PostgresExpression onClause) {
        if (type == PostgresJoinType.CROSS) {
            return new PostgresJoin(left, right, type, null);
        }
        return new PostgresJoin(left, right, type, onClause);
    }

    public static List<PostgresExpression> getJoins(List<PostgresExpression> tableList, PostgresGlobalState globalState) {
        ArrayList<PostgresExpression> tbl = new ArrayList<PostgresExpression>(tableList);
        ArrayList<PostgresExpression> joinExpressions = new ArrayList<PostgresExpression>();
        while (tbl.size() >= 2 && Randomly.getBoolean()) {
            PostgresTableReference left = (PostgresTableReference)tbl.remove(0);
            PostgresTableReference right = (PostgresTableReference)tbl.remove(0);
            ArrayList<PostgresSchema.PostgresColumn> columns = new ArrayList<PostgresSchema.PostgresColumn>();
            columns.addAll(left.getTable().getColumns());
            columns.addAll(right.getTable().getColumns());
            PostgresExpressionGenerator joinGen = new PostgresExpressionGenerator(globalState).setColumns(columns);
            joinExpressions.add(PostgresJoin.createJoin(left, right, PostgresJoinType.getRandom(), joinGen.generateExpression(0, PostgresSchema.PostgresDataType.BOOLEAN)));
        }
        return joinExpressions;
    }

    public static List<PostgresExpression> getJoin(List<PostgresExpression> tableList, PostgresGlobalState globalState, PostgresJoinType joinType) {
        ArrayList<PostgresExpression> joinExpressions = new ArrayList<PostgresExpression>();
        if (tableList.size() >= 2) {
            PostgresTableReference leftTable = (PostgresTableReference)tableList.get(0);
            PostgresTableReference rightTable = (PostgresTableReference)tableList.get(1);
            ArrayList<PostgresSchema.PostgresColumn> leftTableColumns = new ArrayList<PostgresSchema.PostgresColumn>(leftTable.getTable().getColumns());
            ArrayList<PostgresSchema.PostgresColumn> rightTableColumns = new ArrayList<PostgresSchema.PostgresColumn>(rightTable.getTable().getColumns());
            List<PostgresSchema.PostgresColumn> sameTypeColumns = PostgresJoin.getSameTypeColumns(leftTableColumns, rightTableColumns);
            PostgresText onCondition = null;
            if (joinType == PostgresJoinType.NATURAL || joinType == PostgresJoinType.CROSS) {
                onCondition = null;
            } else if (sameTypeColumns == null) {
                int choice = (int)Randomly.getNotCachedInteger(1, 2);
                switch (choice) {
                    case 1: {
                        String[] operators = new String[]{"IS NULL", "IS NOT NULL"};
                        String selectedOperator = operators[new Random().nextInt(operators.length)];
                        onCondition = new PostgresText(((PostgresSchema.PostgresColumn)rightTableColumns.get(0)).getFullQualifiedName() + " " + selectedOperator);
                        break;
                    }
                    case 2: {
                        String[] operators = new String[]{" TRUE", " FALSE"};
                        String selectedOperator = operators[new Random().nextInt(operators.length)];
                        onCondition = new PostgresText(selectedOperator);
                        break;
                    }
                }
            } else {
                int choice = (int)Randomly.getNotCachedInteger(1, 2);
                switch (choice) {
                    case 1: {
                        String[] operators = new String[]{">", ">=", "=", "!=", "<=", "<", "LIKE"};
                        String selectedOperator = operators[new Random().nextInt(operators.length)];
                        onCondition = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " " + selectedOperator + " " + sameTypeColumns.get(1).getFullQualifiedName());
                        break;
                    }
                    case 2: {
                        String[] operators = new String[]{"IN", "NOT IN"};
                        String selectedOperator = operators[new Random().nextInt(operators.length)];
                        onCondition = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " " + selectedOperator + " (" + sameTypeColumns.get(1).getFullQualifiedName() + " )");
                        break;
                    }
                }
            }
            joinExpressions.add(new PostgresJoin((PostgresExpression)leftTable, joinType, rightTable, onCondition));
            joinExpressions.add(new PostgresJoin((PostgresExpression)rightTable, joinType, leftTable, onCondition));
        }
        return joinExpressions;
    }

    public static List<PostgresExpression> getJoinOppositeCon(List<PostgresExpression> tableList, PostgresGlobalState globalState, PostgresJoinType joinType) {
        ArrayList<PostgresExpression> joinExpressions = new ArrayList<PostgresExpression>();
        if (tableList.size() >= 2) {
            PostgresTableReference leftTable = (PostgresTableReference)tableList.get(0);
            PostgresTableReference rightTable = (PostgresTableReference)tableList.get(1);
            ArrayList<PostgresSchema.PostgresColumn> leftTableColumns = new ArrayList<PostgresSchema.PostgresColumn>(leftTable.getTable().getColumns());
            ArrayList<PostgresSchema.PostgresColumn> rightTableColumns = new ArrayList<PostgresSchema.PostgresColumn>(rightTable.getTable().getColumns());
            List<PostgresSchema.PostgresColumn> sameTypeColumns = PostgresJoin.getSameTypeColumns(leftTableColumns, rightTableColumns);
            PostgresText onCondition1 = null;
            PostgresText onCondition2 = null;
            if (sameTypeColumns == null) {
                int choice = (int)Randomly.getNotCachedInteger(1, 2);
                switch (choice) {
                    case 1: {
                        onCondition1 = new PostgresText(((PostgresSchema.PostgresColumn)rightTableColumns.get(0)).getFullQualifiedName() + " IS NULL");
                        onCondition2 = new PostgresText(((PostgresSchema.PostgresColumn)rightTableColumns.get(0)).getFullQualifiedName() + " IS NOT NULL");
                        break;
                    }
                    case 2: {
                        onCondition1 = new PostgresText(" TRUE");
                        onCondition2 = new PostgresText(" FALSE");
                        break;
                    }
                }
            } else {
                int choice = (int)Randomly.getNotCachedInteger(1, 5);
                switch (choice) {
                    case 1: {
                        onCondition1 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " > " + sameTypeColumns.get(1).getFullQualifiedName() + " AND " + sameTypeColumns.get(0).getFullQualifiedName() + " IS NOT NULL AND " + sameTypeColumns.get(1).getFullQualifiedName() + " IS NOT NULL");
                        onCondition2 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " <= " + sameTypeColumns.get(1).getFullQualifiedName() + " AND " + sameTypeColumns.get(0).getFullQualifiedName() + " IS NOT NULL AND " + sameTypeColumns.get(1).getFullQualifiedName() + " IS NOT NULL");
                        break;
                    }
                    case 2: {
                        onCondition1 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " = " + sameTypeColumns.get(1).getFullQualifiedName() + " AND " + sameTypeColumns.get(0).getFullQualifiedName() + " IS NOT NULL AND " + sameTypeColumns.get(1).getFullQualifiedName() + " IS NOT NULL");
                        onCondition2 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " != " + sameTypeColumns.get(1).getFullQualifiedName() + " AND " + sameTypeColumns.get(0).getFullQualifiedName() + " IS NOT NULL AND " + sameTypeColumns.get(1).getFullQualifiedName() + " IS NOT NULL");
                        break;
                    }
                    case 3: {
                        onCondition1 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " = " + sameTypeColumns.get(1).getFullQualifiedName() + " AND " + sameTypeColumns.get(0).getFullQualifiedName() + " IS NOT NULL AND " + sameTypeColumns.get(1).getFullQualifiedName() + " IS NOT NULL");
                        onCondition2 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " <> " + sameTypeColumns.get(1).getFullQualifiedName() + " AND " + sameTypeColumns.get(0).getFullQualifiedName() + " IS NOT NULL AND " + sameTypeColumns.get(1).getFullQualifiedName() + " IS NOT NULL");
                        break;
                    }
                    case 4: {
                        onCondition1 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " LIKE " + sameTypeColumns.get(1).getFullQualifiedName() + " AND " + sameTypeColumns.get(0).getFullQualifiedName() + " IS NOT NULL AND " + sameTypeColumns.get(1).getFullQualifiedName() + " IS NOT NULL");
                        onCondition2 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " NOT LIKE " + sameTypeColumns.get(1).getFullQualifiedName() + " AND " + sameTypeColumns.get(0).getFullQualifiedName() + " IS NOT NULL AND " + sameTypeColumns.get(1).getFullQualifiedName() + " IS NOT NULL");
                        break;
                    }
                    case 5: {
                        onCondition1 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " IN (" + sameTypeColumns.get(1).getFullQualifiedName() + ") AND " + sameTypeColumns.get(0).getFullQualifiedName() + " IS NOT NULL AND " + sameTypeColumns.get(1).getFullQualifiedName() + " IS NOT NULL");
                        onCondition2 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " NOT IN (" + sameTypeColumns.get(1).getFullQualifiedName() + ") AND " + sameTypeColumns.get(0).getFullQualifiedName() + " IS NOT NULL AND " + sameTypeColumns.get(1).getFullQualifiedName() + " IS NOT NULL");
                        break;
                    }
                }
            }
            joinExpressions.add(new PostgresJoin((PostgresExpression)leftTable, joinType, rightTable, (PostgresExpression)onCondition1));
            joinExpressions.add(new PostgresJoin((PostgresExpression)leftTable, joinType, rightTable, (PostgresExpression)onCondition2));
        }
        return joinExpressions;
    }

    public static List<PostgresExpression> getJoinIntersectCon(List<PostgresExpression> tableList, PostgresGlobalState globalState, PostgresJoinType joinType) {
        ArrayList<PostgresExpression> joinExpressions = new ArrayList<PostgresExpression>();
        if (tableList.size() >= 2) {
            PostgresTableReference leftTable = (PostgresTableReference)tableList.get(0);
            PostgresTableReference rightTable = (PostgresTableReference)tableList.get(1);
            ArrayList<PostgresSchema.PostgresColumn> leftTableColumns = new ArrayList<PostgresSchema.PostgresColumn>(leftTable.getTable().getColumns());
            ArrayList<PostgresSchema.PostgresColumn> rightTableColumns = new ArrayList<PostgresSchema.PostgresColumn>(rightTable.getTable().getColumns());
            List<PostgresSchema.PostgresColumn> sameTypeColumns = PostgresJoin.getSameTypeColumns(leftTableColumns, rightTableColumns);
            PostgresText onCondition1 = null;
            PostgresText onCondition2 = null;
            PostgresText onCondition3 = null;
            if (sameTypeColumns != null) {
                int choice = (int)Randomly.getNotCachedInteger(1, 2);
                switch (choice) {
                    case 1: {
                        onCondition1 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " >= " + sameTypeColumns.get(1).getFullQualifiedName());
                        onCondition2 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " <= " + sameTypeColumns.get(1).getFullQualifiedName());
                        onCondition3 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " = " + sameTypeColumns.get(1).getFullQualifiedName());
                        break;
                    }
                    case 2: {
                        String[] operators = new String[]{">", ">=", "=", "!=", "<=", "<", "LIKE"};
                        String selectedOperator = operators[new Random().nextInt(operators.length)];
                        onCondition1 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " " + selectedOperator + " " + sameTypeColumns.get(1).getFullQualifiedName());
                        selectedOperator = operators[new Random().nextInt(operators.length)];
                        onCondition2 = new PostgresText(sameTypeColumns.get(2).getFullQualifiedName() + " " + selectedOperator + " " + sameTypeColumns.get(3).getFullQualifiedName());
                        onCondition3 = new PostgresText(onCondition1.getString() + " AND " + onCondition2.getString());
                        break;
                    }
                }
            } else {
                onCondition1 = new PostgresText(" TRUE");
                onCondition2 = new PostgresText(" FALSE");
                onCondition3 = new PostgresText(" TRUE AND FALSE");
            }
            joinExpressions.add(new PostgresJoin((PostgresExpression)leftTable, joinType, rightTable, (PostgresExpression)onCondition1));
            joinExpressions.add(new PostgresJoin((PostgresExpression)leftTable, joinType, rightTable, (PostgresExpression)onCondition2));
            joinExpressions.add(new PostgresJoin((PostgresExpression)leftTable, joinType, rightTable, (PostgresExpression)onCondition3));
        }
        return joinExpressions;
    }

    public static List<PostgresExpression> getJoinUnionCon(List<PostgresExpression> tableList, PostgresGlobalState globalState, PostgresJoinType joinType) {
        ArrayList<PostgresExpression> joinExpressions = new ArrayList<PostgresExpression>();
        if (tableList.size() >= 2) {
            PostgresTableReference leftTable = (PostgresTableReference)tableList.get(0);
            PostgresTableReference rightTable = (PostgresTableReference)tableList.get(1);
            ArrayList<PostgresSchema.PostgresColumn> leftTableColumns = new ArrayList<PostgresSchema.PostgresColumn>(leftTable.getTable().getColumns());
            ArrayList<PostgresSchema.PostgresColumn> rightTableColumns = new ArrayList<PostgresSchema.PostgresColumn>(rightTable.getTable().getColumns());
            List<PostgresSchema.PostgresColumn> sameTypeColumns = PostgresJoin.getSameTypeColumns(leftTableColumns, rightTableColumns);
            PostgresText onCondition1 = null;
            PostgresText onCondition2 = null;
            PostgresText onCondition3 = null;
            if (sameTypeColumns != null) {
                int choice = (int)Randomly.getNotCachedInteger(1, 8);
                switch (choice) {
                    case 1: {
                        onCondition1 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " > " + sameTypeColumns.get(1).getFullQualifiedName());
                        onCondition2 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " = " + sameTypeColumns.get(1).getFullQualifiedName());
                        onCondition3 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " >= " + sameTypeColumns.get(1).getFullQualifiedName());
                        break;
                    }
                    case 2: {
                        onCondition1 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " < " + sameTypeColumns.get(1).getFullQualifiedName());
                        onCondition2 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " = " + sameTypeColumns.get(1).getFullQualifiedName());
                        onCondition3 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " <= " + sameTypeColumns.get(1).getFullQualifiedName());
                        break;
                    }
                    case 3: {
                        onCondition1 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " < " + sameTypeColumns.get(1).getFullQualifiedName());
                        onCondition2 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " >= " + sameTypeColumns.get(1).getFullQualifiedName());
                        onCondition3 = new PostgresText(onCondition1.getString() + " OR " + onCondition2.getString());
                        break;
                    }
                    case 4: {
                        onCondition1 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " = " + sameTypeColumns.get(1).getFullQualifiedName());
                        onCondition2 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " != " + sameTypeColumns.get(1).getFullQualifiedName());
                        onCondition3 = new PostgresText(onCondition1.getString() + " OR " + onCondition2.getString());
                        break;
                    }
                    case 5: {
                        onCondition1 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " = " + sameTypeColumns.get(1).getFullQualifiedName());
                        onCondition2 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " <> " + sameTypeColumns.get(1).getFullQualifiedName());
                        onCondition3 = new PostgresText(onCondition1.getString() + " OR " + onCondition2.getString());
                        break;
                    }
                    case 6: {
                        onCondition1 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " LIKE " + sameTypeColumns.get(1).getFullQualifiedName());
                        onCondition2 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " NOT LIKE " + sameTypeColumns.get(1).getFullQualifiedName());
                        onCondition3 = new PostgresText(onCondition1.getString() + " OR " + onCondition2.getString());
                        break;
                    }
                    case 7: {
                        onCondition1 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " IN (" + sameTypeColumns.get(1).getFullQualifiedName() + ")");
                        onCondition2 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " NOT IN (" + sameTypeColumns.get(1).getFullQualifiedName() + ")");
                        onCondition3 = new PostgresText(onCondition1.getString() + " OR " + onCondition2.getString());
                        break;
                    }
                    case 8: {
                        String[] operators = new String[]{">", ">=", "=", "!=", "<=", "<", "LIKE"};
                        String selectedOperator = operators[new Random().nextInt(operators.length)];
                        onCondition1 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " " + selectedOperator + " " + sameTypeColumns.get(1).getFullQualifiedName());
                        selectedOperator = operators[new Random().nextInt(operators.length)];
                        onCondition2 = new PostgresText(sameTypeColumns.get(0).getFullQualifiedName() + " " + selectedOperator + " " + sameTypeColumns.get(1).getFullQualifiedName());
                        onCondition3 = new PostgresText(onCondition1.getString() + " OR " + onCondition2.getString());
                        break;
                    }
                }
            } else {
                onCondition1 = new PostgresText(" TRUE");
                onCondition2 = new PostgresText(" FALSE");
                onCondition3 = new PostgresText(" TRUE OR FALSE");
            }
            joinExpressions.add(new PostgresJoin((PostgresExpression)leftTable, joinType, rightTable, (PostgresExpression)onCondition1));
            joinExpressions.add(new PostgresJoin((PostgresExpression)leftTable, joinType, rightTable, (PostgresExpression)onCondition2));
            joinExpressions.add(new PostgresJoin((PostgresExpression)leftTable, joinType, rightTable, (PostgresExpression)onCondition3));
        }
        return joinExpressions;
    }

    private static List<PostgresSchema.PostgresColumn> getSameTypeColumns(List<PostgresSchema.PostgresColumn> leftTableColumns, List<PostgresSchema.PostgresColumn> rightTableColumns) {
        ArrayList<PostgresSchema.PostgresDataType> leftTableColumnsType = new ArrayList<PostgresSchema.PostgresDataType>();
        ArrayList<PostgresSchema.PostgresDataType> rightTableColumnsType = new ArrayList<PostgresSchema.PostgresDataType>();
        for (PostgresSchema.PostgresColumn item : leftTableColumns) {
            leftTableColumnsType.add((PostgresSchema.PostgresDataType)((Object)item.getType()));
        }
        for (PostgresSchema.PostgresColumn item : rightTableColumns) {
            rightTableColumnsType.add((PostgresSchema.PostgresDataType)((Object)item.getType()));
        }
        ArrayList intersection = new ArrayList(leftTableColumnsType);
        intersection.retainAll(rightTableColumnsType);
        ArrayList<PostgresSchema.PostgresColumn> columns = new ArrayList<PostgresSchema.PostgresColumn>();
        Iterator iterator = intersection.iterator();
        if (iterator.hasNext()) {
            PostgresSchema.PostgresDataType value = (PostgresSchema.PostgresDataType)((Object)iterator.next());
            int index1 = leftTableColumnsType.indexOf((Object)value);
            int index2 = rightTableColumnsType.indexOf((Object)value);
            columns.add(leftTableColumns.get(index1));
            columns.add(rightTableColumns.get(index2));
            return columns;
        }
        return null;
    }

    public void setOnClause(PostgresExpression clause) {
        this.onClause = clause;
    }

    public void setType(PostgresJoinType type) {
        this.type = type;
    }

    public PostgresExpression getTableReference() {
        return this.tableReference;
    }

    public PostgresExpression getLeftTable() {
        return this.leftTable;
    }

    public PostgresExpression getRightTable() {
        return this.rightTable;
    }

    public PostgresExpression getOnClause() {
        return this.onClause;
    }

    public PostgresJoinType getType() {
        return this.type;
    }

    @Override
    public PostgresSchema.PostgresDataType getExpressionType() {
        throw new AssertionError();
    }

    @Override
    public PostgresConstant getExpectedValue() {
        throw new AssertionError();
    }

    public static enum PostgresJoinType {
        NATURAL,
        INNER,
        LEFT,
        RIGHT,
        CROSS,
        ANTI,
        SEMI;


        public static PostgresJoinType getRandom() {
            return Randomly.fromOptions(PostgresJoinType.values());
        }

        public static PostgresJoinType getRandomExcept(PostgresJoinType ... exclude) {
            PostgresJoinType[] values = (PostgresJoinType[])Arrays.stream(PostgresJoinType.values()).filter(m -> !Arrays.asList(exclude).contains(m)).toArray(PostgresJoinType[]::new);
            return Randomly.fromOptions(values);
        }
    }
}

