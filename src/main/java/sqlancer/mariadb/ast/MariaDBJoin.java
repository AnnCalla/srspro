/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mariadb.ast;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import sqlancer.Randomly;
import sqlancer.mariadb.MariaDBProvider;
import sqlancer.mariadb.MariaDBSchema;
import sqlancer.mariadb.ast.MariaDBBinaryOperator;
import sqlancer.mariadb.ast.MariaDBExpression;
import sqlancer.mariadb.ast.MariaDBText;
import sqlancer.mariadb.gen.MariaDBExpressionGenerator;

public class MariaDBJoin
implements MariaDBExpression {
    private final MariaDBSchema.MariaDBTable table;
    private MariaDBExpression onExpression;
    private JoinType joinType;

    public MariaDBJoin(MariaDBJoin other) {
        this.joinType = other.joinType;
        this.table = other.table;
        this.onExpression = other.onExpression;
    }

    public MariaDBJoin(JoinType joinType, MariaDBSchema.MariaDBTable table, MariaDBExpression onExpression) {
        this.joinType = joinType;
        this.table = table;
        this.onExpression = onExpression;
    }

    public MariaDBSchema.MariaDBTable getTable() {
        return this.table;
    }

    public MariaDBExpression getOnClause() {
        return this.onExpression;
    }

    public JoinType getType() {
        return this.joinType;
    }

    public void setOnClause(MariaDBExpression onExpression) {
        this.onExpression = onExpression;
    }

    public void setType(JoinType joinType) {
        this.joinType = joinType;
    }

    public static List<MariaDBJoin> getRandomJoinClauses(List<MariaDBSchema.MariaDBTable> tables, MariaDBProvider.MariaDBGlobalState globalState) {
        ArrayList<MariaDBJoin> joinStatements = new ArrayList<MariaDBJoin>();
        ArrayList<JoinType> options = new ArrayList<JoinType>(Arrays.asList(JoinType.values()));
        ArrayList<MariaDBSchema.MariaDBColumn> columns = new ArrayList<MariaDBSchema.MariaDBColumn>();
        if (tables.size() > 1) {
            int numJoinClauses = (int)Randomly.getNotCachedInteger(0, tables.size());
            if (numJoinClauses > 1) {
                options.remove((Object)JoinType.NATURAL);
            }
            for (int i = 0; i < numJoinClauses; ++i) {
                MariaDBSchema.MariaDBTable table = Randomly.fromList(tables);
                tables.remove(table);
                columns.addAll(table.getColumns());
                MariaDBExpressionGenerator joinGen = new MariaDBExpressionGenerator(globalState.getRandomly()).setColumns(columns);
                MariaDBExpression onExpression = joinGen.getRandomExpression();
                JoinType joinType = Randomly.fromList(options);
                if (joinType == JoinType.NATURAL) {
                    onExpression = null;
                }
                MariaDBJoin j = new MariaDBJoin(joinType, table, onExpression);
                joinStatements.add(j);
            }
        }
        return joinStatements;
    }

    public static List<MariaDBJoin> getJoin(List<MariaDBSchema.MariaDBTable> tableList, MariaDBProvider.MariaDBGlobalState globalState, JoinType joinType) {
        ArrayList<MariaDBJoin> joinExpressions = new ArrayList<MariaDBJoin>();
        if (tableList.size() >= 2) {
            MariaDBSchema.MariaDBTable leftTable = tableList.get(0);
            MariaDBSchema.MariaDBTable rightTable = tableList.get(1);
            ArrayList<MariaDBSchema.MariaDBColumn> leftTableColumns = new ArrayList<MariaDBSchema.MariaDBColumn>(leftTable.getColumns());
            ArrayList<MariaDBSchema.MariaDBColumn> rightTableColumns = new ArrayList<MariaDBSchema.MariaDBColumn>(rightTable.getColumns());
            List<MariaDBSchema.MariaDBColumn> sameTypeColumns = MariaDBJoin.getSameTypeColumns(leftTableColumns, rightTableColumns);
            MariaDBText onExpression = null;
            if (joinType == JoinType.NATURAL || joinType == JoinType.CROSS) {
                onExpression = null;
            } else if (sameTypeColumns == null) {
                int choice = Randomly.fromOptions(1, 2);
                switch (choice) {
                    case 1: {
                        String[] operators = new String[]{"IS NULL", "IS NOT NULL"};
                        String selectedOperator = Randomly.fromOptions(operators);
                        onExpression = new MariaDBText(null, ((MariaDBSchema.MariaDBColumn)rightTableColumns.get(0)).getFullQualifiedName() + " " + selectedOperator, false);
                        break;
                    }
                    case 2: {
                        String[] operators = new String[]{"TRUE", "FALSE"};
                        String selectedOperator = Randomly.fromOptions(operators);
                        onExpression = new MariaDBText(null, selectedOperator, false);
                        break;
                    }
                }
            } else {
                MariaDBBinaryOperator.MariaDBBinaryComparisonOperator operator = MariaDBBinaryOperator.MariaDBBinaryComparisonOperator.getRandomMy();
                onExpression = new MariaDBText(null, sameTypeColumns.get(0).getFullQualifiedName() + " " + operator.getTextRepresentation() + " " + sameTypeColumns.get(1).getFullQualifiedName(), false);
            }
            joinExpressions.add(new MariaDBJoin(joinType, rightTable, onExpression));
            joinExpressions.add(new MariaDBJoin(joinType, leftTable, onExpression));
        }
        return joinExpressions;
    }

    public static List<MariaDBJoin> getJoinOppositeCon(List<MariaDBSchema.MariaDBTable> tableList, MariaDBProvider.MariaDBGlobalState globalState, JoinType joinType) {
        ArrayList<MariaDBJoin> joinExpressions = new ArrayList<MariaDBJoin>();
        if (tableList.size() >= 2) {
            MariaDBSchema.MariaDBTable leftTable = tableList.get(0);
            MariaDBSchema.MariaDBTable rightTable = tableList.get(1);
            ArrayList<MariaDBSchema.MariaDBColumn> leftTableColumns = new ArrayList<MariaDBSchema.MariaDBColumn>(leftTable.getColumns());
            ArrayList<MariaDBSchema.MariaDBColumn> rightTableColumns = new ArrayList<MariaDBSchema.MariaDBColumn>(rightTable.getColumns());
            List<MariaDBSchema.MariaDBColumn> sameTypeColumns = MariaDBJoin.getSameTypeColumns(leftTableColumns, rightTableColumns);
            MariaDBText onExpression1 = null;
            MariaDBText onExpression2 = null;
            if (sameTypeColumns == null) {
                int choice = (int)Randomly.getNotCachedInteger(1, 3);
                if (joinType == JoinType.LEFT) {
                    choice = 2;
                }
                if (joinType == JoinType.RIGHT) {
                    choice = 1;
                }
                switch (choice) {
                    case 1: {
                        onExpression1 = new MariaDBText(null, ((MariaDBSchema.MariaDBColumn)leftTableColumns.get(0)).getFullQualifiedName() + " IS NULL", false);
                        onExpression2 = new MariaDBText(null, ((MariaDBSchema.MariaDBColumn)leftTableColumns.get(0)).getFullQualifiedName() + " IS NOT NULL", false);
                        break;
                    }
                    case 2: {
                        onExpression1 = new MariaDBText(null, ((MariaDBSchema.MariaDBColumn)rightTableColumns.get(0)).getFullQualifiedName() + " IS NULL", false);
                        onExpression2 = new MariaDBText(null, ((MariaDBSchema.MariaDBColumn)rightTableColumns.get(0)).getFullQualifiedName() + " IS NOT NULL", false);
                        break;
                    }
                    case 3: {
                        onExpression1 = new MariaDBText(null, " TRUE", false);
                        onExpression2 = new MariaDBText(null, " FALSE", false);
                        break;
                    }
                }
            } else {
                int choice = (int)Randomly.getNotCachedInteger(1, 7);
                switch (choice) {
                    case 1: {
                        onExpression1 = new MariaDBText(null, sameTypeColumns.get(0).getFullQualifiedName() + " > " + sameTypeColumns.get(1).getFullQualifiedName(), false);
                        onExpression2 = new MariaDBText(null, sameTypeColumns.get(0).getFullQualifiedName() + " <= " + sameTypeColumns.get(1).getFullQualifiedName(), false);
                        break;
                    }
                    case 2: {
                        onExpression1 = new MariaDBText(null, sameTypeColumns.get(0).getFullQualifiedName() + " < " + sameTypeColumns.get(1).getFullQualifiedName(), false);
                        onExpression2 = new MariaDBText(null, sameTypeColumns.get(0).getFullQualifiedName() + " >= " + sameTypeColumns.get(1).getFullQualifiedName(), false);
                        break;
                    }
                    case 3: {
                        onExpression1 = new MariaDBText(null, sameTypeColumns.get(0).getFullQualifiedName() + " = " + sameTypeColumns.get(1).getFullQualifiedName(), false);
                        onExpression2 = new MariaDBText(null, sameTypeColumns.get(0).getFullQualifiedName() + " != " + sameTypeColumns.get(1).getFullQualifiedName(), false);
                        break;
                    }
                    case 4: {
                        onExpression1 = new MariaDBText(null, sameTypeColumns.get(0).getFullQualifiedName() + " = " + sameTypeColumns.get(1).getFullQualifiedName(), false);
                        onExpression2 = new MariaDBText(null, sameTypeColumns.get(0).getFullQualifiedName() + " <> " + sameTypeColumns.get(1).getFullQualifiedName(), false);
                        break;
                    }
                    case 5: {
                        onExpression1 = new MariaDBText(null, sameTypeColumns.get(0).getFullQualifiedName() + " LIKE " + sameTypeColumns.get(1).getFullQualifiedName(), false);
                        onExpression2 = new MariaDBText(null, sameTypeColumns.get(0).getFullQualifiedName() + " NOT LIKE " + sameTypeColumns.get(1).getFullQualifiedName(), false);
                        break;
                    }
                    case 6: {
                        String[] operators = new String[]{">", ">=", "=", "!=", "<=", "<", "LIKE"};
                        String selectedOperator = Randomly.fromOptions(operators);
                        onExpression1 = new MariaDBText(null, sameTypeColumns.get(0).getFullQualifiedName() + " " + selectedOperator + " " + sameTypeColumns.get(1).getFullQualifiedName(), false);
                        onExpression2 = new MariaDBText(null, "NOT (" + sameTypeColumns.get(0).getFullQualifiedName() + " " + selectedOperator + " " + sameTypeColumns.get(1).getFullQualifiedName() + ")", false);
                        break;
                    }
                    case 7: {
                        onExpression1 = new MariaDBText(null, sameTypeColumns.get(0).getFullQualifiedName() + " IN (" + sameTypeColumns.get(1).getFullQualifiedName() + ")", false);
                        onExpression2 = new MariaDBText(null, sameTypeColumns.get(0).getFullQualifiedName() + " NOT IN (" + sameTypeColumns.get(1).getFullQualifiedName() + ")", false);
                        break;
                    }
                }
            }
            joinExpressions.add(new MariaDBJoin(joinType, rightTable, onExpression1));
            joinExpressions.add(new MariaDBJoin(joinType, rightTable, onExpression2));
        }
        return joinExpressions;
    }

    private static List<MariaDBSchema.MariaDBColumn> getSameTypeColumns(List<MariaDBSchema.MariaDBColumn> leftTableColumns, List<MariaDBSchema.MariaDBColumn> rightTableColumns) {
        ArrayList<MariaDBSchema.MariaDBDataType> leftTableColumnsType = new ArrayList<MariaDBSchema.MariaDBDataType>();
        ArrayList<MariaDBSchema.MariaDBDataType> rightTableColumnsType = new ArrayList<MariaDBSchema.MariaDBDataType>();
        for (MariaDBSchema.MariaDBColumn item : leftTableColumns) {
            leftTableColumnsType.add((MariaDBSchema.MariaDBDataType)((Object)item.getType()));
        }
        for (MariaDBSchema.MariaDBColumn item : rightTableColumns) {
            rightTableColumnsType.add((MariaDBSchema.MariaDBDataType)((Object)item.getType()));
        }
        ArrayList intersection = new ArrayList(leftTableColumnsType);
        intersection.retainAll(rightTableColumnsType);
        ArrayList<MariaDBSchema.MariaDBColumn> columns = new ArrayList<MariaDBSchema.MariaDBColumn>();
        Iterator iterator = intersection.iterator();
        if (iterator.hasNext()) {
            MariaDBSchema.MariaDBDataType value = (MariaDBSchema.MariaDBDataType)((Object)iterator.next());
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

