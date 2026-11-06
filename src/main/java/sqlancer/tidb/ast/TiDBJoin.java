/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.tidb.ast;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import sqlancer.Randomly;
import sqlancer.tidb.TiDBExpressionGenerator;
import sqlancer.tidb.TiDBProvider;
import sqlancer.tidb.TiDBSchema;
import sqlancer.tidb.ast.TiDBBinaryComparisonOperation;
import sqlancer.tidb.ast.TiDBExpression;
import sqlancer.tidb.ast.TiDBTableReference;
import sqlancer.tidb.ast.TiDBText;

public class TiDBJoin
implements TiDBExpression {
    private TiDBExpression leftTable;
    private TiDBExpression rightTable;
    private JoinType joinType;
    private TiDBExpression onCondition;

    public TiDBJoin(TiDBExpression leftTable, TiDBExpression rightTable, JoinType joinType, TiDBExpression onCondition) {
        this.leftTable = leftTable;
        this.rightTable = rightTable;
        this.joinType = joinType;
        this.onCondition = onCondition;
    }

    public TiDBJoin(JoinType joinType, TiDBExpression rightTable, TiDBExpression onCondition) {
        this.rightTable = rightTable;
        this.joinType = joinType;
        this.onCondition = onCondition;
    }

    public TiDBExpression getLeftTable() {
        return this.leftTable;
    }

    public TiDBExpression getRightTable() {
        return this.rightTable;
    }

    public JoinType getJoinType() {
        return this.joinType;
    }

    public void setJoinType(JoinType joinType) {
        this.joinType = joinType;
    }

    public TiDBExpression getOnCondition() {
        return this.onCondition;
    }

    public static TiDBJoin createCrossJoin(TiDBExpression left, TiDBExpression right, TiDBExpression onClause) {
        return new TiDBJoin(left, right, JoinType.CROSS, onClause);
    }

    public static TiDBJoin createNaturalJoin(TiDBExpression left, TiDBExpression right, TiDBExpression onClause) {
        return new TiDBJoin(left, right, JoinType.NATURAL, onClause);
    }

    public static TiDBJoin createInnerJoin(TiDBExpression left, TiDBExpression right, TiDBExpression onClause) {
        return new TiDBJoin(left, right, JoinType.INNER, onClause);
    }

    public static TiDBJoin createLeftOuterJoin(TiDBExpression left, TiDBExpression right, TiDBExpression onClause) {
        return new TiDBJoin(left, right, JoinType.LEFT, onClause);
    }

    public static TiDBJoin createRightOuterJoin(TiDBExpression left, TiDBExpression right, TiDBExpression onClause) {
        return new TiDBJoin(left, right, JoinType.RIGHT, onClause);
    }

    public static TiDBJoin createStraightJoin(TiDBExpression left, TiDBExpression right, TiDBExpression onClause) {
        return new TiDBJoin(left, right, JoinType.STRAIGHT, onClause);
    }

    public static TiDBJoin createAntiJoin(TiDBExpression left, TiDBExpression right, TiDBExpression onClause) {
        return new TiDBJoin(left, right, JoinType.ANTI, onClause);
    }

    public static TiDBJoin createSemiJoin(TiDBExpression left, TiDBExpression right, TiDBExpression onClause) {
        return new TiDBJoin(left, right, JoinType.SEMI, onClause);
    }

    public static List<TiDBExpression> getJoins(List<TiDBExpression> tableList, TiDBProvider.TiDBGlobalState globalState) {
        ArrayList<TiDBExpression> joinExpressions = new ArrayList<TiDBExpression>();
        block8: while (tableList.size() >= 2 && Randomly.getBoolean()) {
            TiDBTableReference leftTable = (TiDBTableReference)tableList.remove(0);
            TiDBTableReference rightTable = (TiDBTableReference)tableList.remove(0);
            ArrayList columns = new ArrayList(leftTable.getTable().getColumns());
            columns.addAll(rightTable.getTable().getColumns());
            TiDBExpressionGenerator joinGen = (TiDBExpressionGenerator)new TiDBExpressionGenerator(globalState).setColumns(columns);
            switch (Randomly.fromOptions(JoinType.INNER, JoinType.NATURAL, JoinType.STRAIGHT, JoinType.LEFT, JoinType.RIGHT, JoinType.CROSS)) {
                case INNER: {
                    joinExpressions.add(TiDBJoin.createInnerJoin(leftTable, rightTable, (TiDBExpression)joinGen.generateExpression()));
                    continue block8;
                }
                case NATURAL: {
                    joinExpressions.add(TiDBJoin.createNaturalJoin(leftTable, rightTable, null));
                    continue block8;
                }
                case STRAIGHT: {
                    joinExpressions.add(TiDBJoin.createStraightJoin(leftTable, rightTable, (TiDBExpression)joinGen.generateExpression()));
                    continue block8;
                }
                case LEFT: {
                    joinExpressions.add(TiDBJoin.createLeftOuterJoin(leftTable, rightTable, (TiDBExpression)joinGen.generateExpression()));
                    continue block8;
                }
                case RIGHT: {
                    joinExpressions.add(TiDBJoin.createRightOuterJoin(leftTable, rightTable, (TiDBExpression)joinGen.generateExpression()));
                    continue block8;
                }
                case CROSS: {
                    joinExpressions.add(TiDBJoin.createCrossJoin(leftTable, rightTable, null));
                    continue block8;
                }
            }
            throw new AssertionError();
        }
        return joinExpressions;
    }

    public static List<TiDBExpression> getJoinsWithoutNature(List<TiDBExpression> tableList, TiDBProvider.TiDBGlobalState globalState) {
        ArrayList<TiDBExpression> joinExpressions = new ArrayList<TiDBExpression>();
        block7: while (tableList.size() >= 2 && Randomly.getBoolean()) {
            TiDBTableReference leftTable = (TiDBTableReference)tableList.remove(0);
            TiDBTableReference rightTable = (TiDBTableReference)tableList.remove(0);
            ArrayList columns = new ArrayList(leftTable.getTable().getColumns());
            columns.addAll(rightTable.getTable().getColumns());
            TiDBExpressionGenerator joinGen = (TiDBExpressionGenerator)new TiDBExpressionGenerator(globalState).setColumns(columns);
            switch (JoinType.getRandom()) {
                case INNER: {
                    joinExpressions.add(TiDBJoin.createInnerJoin(leftTable, rightTable, (TiDBExpression)joinGen.generateExpression()));
                    continue block7;
                }
                case STRAIGHT: {
                    joinExpressions.add(TiDBJoin.createStraightJoin(leftTable, rightTable, (TiDBExpression)joinGen.generateExpression()));
                    continue block7;
                }
                case LEFT: {
                    joinExpressions.add(TiDBJoin.createLeftOuterJoin(leftTable, rightTable, (TiDBExpression)joinGen.generateExpression()));
                    continue block7;
                }
                case RIGHT: {
                    joinExpressions.add(TiDBJoin.createRightOuterJoin(leftTable, rightTable, (TiDBExpression)joinGen.generateExpression()));
                    continue block7;
                }
                case NATURAL: 
                case CROSS: {
                    joinExpressions.add(TiDBJoin.createCrossJoin(leftTable, rightTable, null));
                    continue block7;
                }
            }
            throw new AssertionError();
        }
        return joinExpressions;
    }

    public static List<TiDBExpression> getJoin(List<TiDBExpression> tableList, TiDBProvider.TiDBGlobalState globalState, JoinType joinType) {
        ArrayList<TiDBExpression> joinExpressions = new ArrayList<TiDBExpression>();
        if (tableList.size() >= 2) {
            TiDBTableReference leftTable = (TiDBTableReference)tableList.get(0);
            TiDBTableReference rightTable = (TiDBTableReference)tableList.get(1);
            ArrayList<TiDBSchema.TiDBColumn> leftTableColumns = new ArrayList<TiDBSchema.TiDBColumn>(leftTable.getTable().getColumns());
            ArrayList<TiDBSchema.TiDBColumn> rightTableColumns = new ArrayList<TiDBSchema.TiDBColumn>(rightTable.getTable().getColumns());
            List<TiDBSchema.TiDBColumn> sameTypeColumns = TiDBJoin.getSameTypeColumns(leftTableColumns, rightTableColumns);
            TiDBText onCondition = null;
            if (joinType == JoinType.NATURAL || joinType == JoinType.CROSS) {
                onCondition = null;
            } else if (sameTypeColumns == null) {
                int choice = (int)Randomly.getNotCachedInteger(2, 2);
                switch (choice) {
                    case 1: {
                        String[] operators = new String[]{"IS NULL", "IS NOT NULL"};
                        String selectedOperator = operators[new Random().nextInt(operators.length)];
                        onCondition = new TiDBText(((TiDBSchema.TiDBColumn)rightTableColumns.get(0)).getFullQualifiedName() + " " + selectedOperator);
                        break;
                    }
                    case 2: {
                        String[] operators = new String[]{"TRUE", "FALSE"};
                        String selectedOperator = operators[new Random().nextInt(operators.length)];
                        onCondition = new TiDBText(selectedOperator);
                        break;
                    }
                }
            } else {
                TiDBBinaryComparisonOperation.TiDBComparisonOperator operator = TiDBBinaryComparisonOperation.TiDBComparisonOperator.getRandom();
                onCondition = new TiDBText(sameTypeColumns.get(0).getFullQualifiedName() + " " + operator.getTextRepresentation() + " " + sameTypeColumns.get(1).getFullQualifiedName());
            }
            joinExpressions.add(new TiDBJoin(joinType, rightTable, onCondition));
            joinExpressions.add(new TiDBJoin(joinType, leftTable, onCondition));
        }
        return joinExpressions;
    }

    public static List<TiDBJoin> getJoinOppositeCon(List<TiDBExpression> tableList, TiDBProvider.TiDBGlobalState globalState, JoinType joinType) {
        ArrayList<TiDBJoin> joinExpressions = new ArrayList<TiDBJoin>();
        if (tableList.size() >= 2) {
            TiDBTableReference leftTable = (TiDBTableReference)tableList.get(0);
            TiDBTableReference rightTable = (TiDBTableReference)tableList.get(1);
            ArrayList<TiDBSchema.TiDBColumn> leftTableColumns = new ArrayList<TiDBSchema.TiDBColumn>(leftTable.getTable().getColumns());
            ArrayList<TiDBSchema.TiDBColumn> rightTableColumns = new ArrayList<TiDBSchema.TiDBColumn>(rightTable.getTable().getColumns());
            List<TiDBSchema.TiDBColumn> sameTypeColumns = TiDBJoin.getSameTypeColumns(leftTableColumns, rightTableColumns);
            TiDBText onCondition1 = null;
            TiDBText onCondition2 = null;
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
                        onCondition1 = new TiDBText(((TiDBSchema.TiDBColumn)leftTableColumns.get(0)).getFullQualifiedName() + " IS NULL");
                        onCondition2 = new TiDBText(((TiDBSchema.TiDBColumn)leftTableColumns.get(0)).getFullQualifiedName() + " IS NOT NULL");
                        break;
                    }
                    case 2: {
                        onCondition1 = new TiDBText(((TiDBSchema.TiDBColumn)rightTableColumns.get(0)).getFullQualifiedName() + " IS NULL");
                        onCondition2 = new TiDBText(((TiDBSchema.TiDBColumn)rightTableColumns.get(0)).getFullQualifiedName() + " IS NOT NULL");
                        break;
                    }
                    case 3: {
                        onCondition1 = new TiDBText(" TRUE");
                        onCondition2 = new TiDBText(" FALSE");
                        break;
                    }
                }
            } else {
                int choice = (int)Randomly.getNotCachedInteger(1, 7);
                switch (choice) {
                    case 1: {
                        onCondition1 = new TiDBText(sameTypeColumns.get(0).getFullQualifiedName() + " > " + sameTypeColumns.get(1).getFullQualifiedName());
                        onCondition2 = new TiDBText(sameTypeColumns.get(0).getFullQualifiedName() + " <= " + sameTypeColumns.get(1).getFullQualifiedName());
                        break;
                    }
                    case 2: {
                        onCondition1 = new TiDBText(sameTypeColumns.get(0).getFullQualifiedName() + " < " + sameTypeColumns.get(1).getFullQualifiedName());
                        onCondition2 = new TiDBText(sameTypeColumns.get(0).getFullQualifiedName() + " >= " + sameTypeColumns.get(1).getFullQualifiedName());
                        break;
                    }
                    case 3: {
                        onCondition1 = new TiDBText(sameTypeColumns.get(0).getFullQualifiedName() + " = " + sameTypeColumns.get(1).getFullQualifiedName());
                        onCondition2 = new TiDBText(sameTypeColumns.get(0).getFullQualifiedName() + " != " + sameTypeColumns.get(1).getFullQualifiedName());
                        break;
                    }
                    case 4: {
                        onCondition1 = new TiDBText(sameTypeColumns.get(0).getFullQualifiedName() + " = " + sameTypeColumns.get(1).getFullQualifiedName());
                        onCondition2 = new TiDBText(sameTypeColumns.get(0).getFullQualifiedName() + " <> " + sameTypeColumns.get(1).getFullQualifiedName());
                        break;
                    }
                    case 5: {
                        onCondition1 = new TiDBText(sameTypeColumns.get(0).getFullQualifiedName() + " LIKE " + sameTypeColumns.get(1).getFullQualifiedName());
                        onCondition2 = new TiDBText(sameTypeColumns.get(0).getFullQualifiedName() + " NOT LIKE " + sameTypeColumns.get(1).getFullQualifiedName());
                        break;
                    }
                    case 6: {
                        String[] operators = new String[]{">", ">=", "=", "!=", "<=", "<", "LIKE"};
                        String selectedOperator = operators[new Random().nextInt(operators.length)];
                        onCondition1 = new TiDBText(sameTypeColumns.get(0).getFullQualifiedName() + " " + selectedOperator + " " + sameTypeColumns.get(1).getFullQualifiedName());
                        onCondition2 = new TiDBText("NOT (" + sameTypeColumns.get(0).getFullQualifiedName() + " " + selectedOperator + " " + sameTypeColumns.get(1).getFullQualifiedName() + ")");
                        break;
                    }
                    case 7: {
                        onCondition1 = new TiDBText(sameTypeColumns.get(0).getFullQualifiedName() + " IN (" + sameTypeColumns.get(1).getFullQualifiedName() + ")");
                        onCondition2 = new TiDBText(sameTypeColumns.get(0).getFullQualifiedName() + " NOT IN (" + sameTypeColumns.get(1).getFullQualifiedName() + ")");
                        break;
                    }
                }
            }
            joinExpressions.add(new TiDBJoin(joinType, rightTable, onCondition1));
            joinExpressions.add(new TiDBJoin(joinType, rightTable, onCondition2));
        }
        return joinExpressions;
    }

    private static List<TiDBSchema.TiDBColumn> getSameTypeColumns(List<TiDBSchema.TiDBColumn> leftTableColumns, List<TiDBSchema.TiDBColumn> rightTableColumns) {
        ArrayList<TiDBSchema.TiDBDataType> leftTableColumnsType = new ArrayList<TiDBSchema.TiDBDataType>();
        ArrayList<TiDBSchema.TiDBDataType> rightTableColumnsType = new ArrayList<TiDBSchema.TiDBDataType>();
        for (TiDBSchema.TiDBColumn item : leftTableColumns) {
            leftTableColumnsType.add(((TiDBSchema.TiDBCompositeDataType)item.getType()).getPrimitiveDataType());
        }
        for (TiDBSchema.TiDBColumn item : rightTableColumns) {
            rightTableColumnsType.add(((TiDBSchema.TiDBCompositeDataType)item.getType()).getPrimitiveDataType());
        }
        ArrayList intersection = new ArrayList(leftTableColumnsType);
        intersection.retainAll(rightTableColumnsType);
        ArrayList<TiDBSchema.TiDBColumn> columns = new ArrayList<TiDBSchema.TiDBColumn>();
        Iterator iterator = intersection.iterator();
        if (iterator.hasNext()) {
            TiDBSchema.TiDBDataType value = (TiDBSchema.TiDBDataType)((Object)iterator.next());
            int index1 = leftTableColumnsType.indexOf((Object)value);
            int index2 = rightTableColumnsType.indexOf((Object)value);
            columns.add(leftTableColumns.get(index1));
            columns.add(rightTableColumns.get(index2));
            return columns;
        }
        return null;
    }

    public void setOnCondition(TiDBExpression generateExpression) {
        this.onCondition = generateExpression;
    }

    public static enum JoinType {
        NATURAL,
        INNER,
        STRAIGHT,
        LEFT,
        RIGHT,
        ANTI,
        SEMI,
        CROSS;


        public static JoinType getRandom() {
            return Randomly.fromOptions(JoinType.values());
        }

        public static JoinType getRandomExcept(JoinType ... exclude) {
            JoinType[] values = (JoinType[])Arrays.stream(JoinType.values()).filter(m -> !Arrays.asList(exclude).contains(m)).toArray(JoinType[]::new);
            return Randomly.fromOptions(values);
        }
    }
}

