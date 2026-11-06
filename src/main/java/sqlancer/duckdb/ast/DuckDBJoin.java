/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.duckdb.ast;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.common.ast.BinaryOperatorNode;
import sqlancer.common.ast.newast.Node;
import sqlancer.common.ast.newast.TableReferenceNode;
import sqlancer.duckdb.DuckDBProvider;
import sqlancer.duckdb.DuckDBSchema;
import sqlancer.duckdb.ast.DuckDBExpression;
import sqlancer.duckdb.ast.DuckDBText;
import sqlancer.duckdb.gen.DuckDBExpressionGenerator;

public class DuckDBJoin
implements Node<DuckDBExpression> {
    private TableReferenceNode<DuckDBExpression, DuckDBSchema.DuckDBTable> leftTable;
    private TableReferenceNode<DuckDBExpression, DuckDBSchema.DuckDBTable> rightTable;
    private JoinType joinType;
    private final Node<DuckDBExpression> onExpression;

    public DuckDBJoin(TableReferenceNode<DuckDBExpression, DuckDBSchema.DuckDBTable> leftTable, TableReferenceNode<DuckDBExpression, DuckDBSchema.DuckDBTable> rightTable, JoinType joinType, Node<DuckDBExpression> onExpression) {
        this.leftTable = leftTable;
        this.rightTable = rightTable;
        this.joinType = joinType;
        this.onExpression = onExpression;
    }

    public DuckDBJoin(JoinType joinType, TableReferenceNode<DuckDBExpression, DuckDBSchema.DuckDBTable> rightTable, Node<DuckDBExpression> onExpression) {
        this.joinType = joinType;
        this.rightTable = rightTable;
        this.onExpression = onExpression;
    }

    public TableReferenceNode<DuckDBExpression, DuckDBSchema.DuckDBTable> getLeftTable() {
        return this.leftTable;
    }

    public TableReferenceNode<DuckDBExpression, DuckDBSchema.DuckDBTable> getRightTable() {
        return this.rightTable;
    }

    public JoinType getJoinType() {
        return this.joinType;
    }

    public Node<DuckDBExpression> getOnClause() {
        return this.onExpression;
    }

    public void setJoinType(JoinType type) {
        this.joinType = type;
    }

    public void swapTableOrder() {
        TableReferenceNode<DuckDBExpression, DuckDBSchema.DuckDBTable> tmpTable = this.leftTable;
        this.leftTable = this.rightTable;
        this.rightTable = tmpTable;
    }

    public static List<Node<DuckDBExpression>> getJoinOrigin(List<TableReferenceNode<DuckDBExpression, DuckDBSchema.DuckDBTable>> tableList, DuckDBProvider.DuckDBGlobalState globalState) {
        ArrayList<Node<DuckDBExpression>> joinExpressions = new ArrayList<Node<DuckDBExpression>>();
        block10: while (tableList.size() >= 2 && Randomly.getBooleanWithRatherLowProbability()) {
            TableReferenceNode<DuckDBExpression, DuckDBSchema.DuckDBTable> leftTable = tableList.remove(0);
            TableReferenceNode<DuckDBExpression, DuckDBSchema.DuckDBTable> rightTable = tableList.remove(0);
            ArrayList columns = new ArrayList(leftTable.getTable().getColumns());
            columns.addAll(rightTable.getTable().getColumns());
            DuckDBExpressionGenerator joinGen = (DuckDBExpressionGenerator)new DuckDBExpressionGenerator(globalState).setColumns(columns);
            switch (JoinType.getRandom()) {
                case INNER: {
                    joinExpressions.add(new DuckDBJoin(leftTable, rightTable, JoinType.INNER, (Node)joinGen.generateExpression()));
                    continue block10;
                }
                case NATURAL: {
                    joinExpressions.add(new DuckDBJoin(leftTable, rightTable, JoinType.NATURAL, null));
                    continue block10;
                }
                case LEFT: {
                    joinExpressions.add(new DuckDBJoin(leftTable, rightTable, JoinType.LEFT, (Node)joinGen.generateExpression()));
                    continue block10;
                }
                case RIGHT: {
                    joinExpressions.add(new DuckDBJoin(leftTable, rightTable, JoinType.RIGHT, (Node)joinGen.generateExpression()));
                    continue block10;
                }
                case FULL: {
                    joinExpressions.add(new DuckDBJoin(leftTable, rightTable, JoinType.FULL, (Node)joinGen.generateExpression()));
                    continue block10;
                }
                case ANTI: {
                    joinExpressions.add(new DuckDBJoin(leftTable, rightTable, JoinType.ANTI, (Node)joinGen.generateExpression()));
                    continue block10;
                }
                case SEMI: {
                    joinExpressions.add(new DuckDBJoin(leftTable, rightTable, JoinType.SEMI, (Node)joinGen.generateExpression()));
                    continue block10;
                }
                case CROSS: {
                    joinExpressions.add(new DuckDBJoin(leftTable, rightTable, JoinType.CROSS, null));
                    continue block10;
                }
            }
            throw new AssertionError();
        }
        return joinExpressions;
    }

    public static List<Node<DuckDBExpression>> getJoin(List<TableReferenceNode<DuckDBExpression, DuckDBSchema.DuckDBTable>> tableList, DuckDBProvider.DuckDBGlobalState globalState, JoinType joinType) {
        ArrayList<Node<DuckDBExpression>> joinExpressions = new ArrayList<Node<DuckDBExpression>>();
        if (tableList.size() >= 2) {
            TableReferenceNode<DuckDBExpression, DuckDBSchema.DuckDBTable> leftTable = tableList.get(0);
            TableReferenceNode<DuckDBExpression, DuckDBSchema.DuckDBTable> rightTable = tableList.get(1);
            ArrayList<DuckDBSchema.DuckDBColumn> leftTableColumns = new ArrayList<DuckDBSchema.DuckDBColumn>(leftTable.getTable().getColumns());
            ArrayList<DuckDBSchema.DuckDBColumn> rightTableColumns = new ArrayList<DuckDBSchema.DuckDBColumn>(rightTable.getTable().getColumns());
            List<DuckDBSchema.DuckDBColumn> sameTypeColumns = DuckDBJoin.getSameTypeColumns(leftTableColumns, rightTableColumns);
            DuckDBText onExpression = null;
            if (joinType == JoinType.NATURAL || joinType == JoinType.CROSS) {
                onExpression = null;
            } else if (sameTypeColumns == null) {
                int choice = (int)Randomly.getNotCachedInteger(1, 2);
                switch (choice) {
                    case 1: {
                        String[] operators = new String[]{"IS NULL", "IS NOT NULL"};
                        String selectedOperator = operators[new Random().nextInt(operators.length)];
                        onExpression = new DuckDBText(((DuckDBSchema.DuckDBColumn)rightTableColumns.get(0)).getFullQualifiedName() + " " + selectedOperator);
                        break;
                    }
                    case 2: {
                        String[] operators = new String[]{" TRUE", " FALSE"};
                        String selectedOperator = operators[new Random().nextInt(operators.length)];
                        onExpression = new DuckDBText(((DuckDBSchema.DuckDBColumn)rightTableColumns.get(0)).getFullQualifiedName() + " " + selectedOperator);
                        break;
                    }
                }
            } else {
                BinaryOperatorNode.Operator op = DuckDBExpressionGenerator.DuckDBBinaryComparisonOperator.getRandom();
                onExpression = new DuckDBText(sameTypeColumns.get(0).getFullQualifiedName() + " " + op.getTextRepresentation() + " " + sameTypeColumns.get(1).getFullQualifiedName());
            }
            joinExpressions.add(new DuckDBJoin(joinType, rightTable, onExpression));
        }
        return joinExpressions;
    }

    public static List<Node<DuckDBExpression>> getJoinOppositeCon(List<TableReferenceNode<DuckDBExpression, DuckDBSchema.DuckDBTable>> tableList, DuckDBProvider.DuckDBGlobalState globalState, JoinType joinType) {
        ArrayList<Node<DuckDBExpression>> joinExpressions = new ArrayList<Node<DuckDBExpression>>();
        if (tableList.size() >= 2) {
            TableReferenceNode<DuckDBExpression, DuckDBSchema.DuckDBTable> leftTable = tableList.get(0);
            TableReferenceNode<DuckDBExpression, DuckDBSchema.DuckDBTable> rightTable = tableList.get(1);
            ArrayList<DuckDBSchema.DuckDBColumn> leftTableColumns = new ArrayList<DuckDBSchema.DuckDBColumn>(leftTable.getTable().getColumns());
            ArrayList<DuckDBSchema.DuckDBColumn> rightTableColumns = new ArrayList<DuckDBSchema.DuckDBColumn>(rightTable.getTable().getColumns());
            List<DuckDBSchema.DuckDBColumn> sameTypeColumns = DuckDBJoin.getSameTypeColumns(leftTableColumns, rightTableColumns);
            DuckDBText onExpression1 = null;
            DuckDBText onExpression2 = null;
            if (joinType == JoinType.NATURAL || joinType == JoinType.CROSS) {
                onExpression1 = null;
            } else if (sameTypeColumns == null) {
                int choice = (int)Randomly.getNotCachedInteger(1, 3);
                if (joinType == JoinType.LEFT) {
                    choice = 2;
                }
                if (joinType == JoinType.RIGHT) {
                    choice = 1;
                }
                switch (choice) {
                    case 1: {
                        onExpression1 = new DuckDBText(((DuckDBSchema.DuckDBColumn)leftTableColumns.get(0)).getFullQualifiedName() + " IS NOT NULL");
                        onExpression2 = new DuckDBText(((DuckDBSchema.DuckDBColumn)leftTableColumns.get(0)).getFullQualifiedName() + " IS NULL");
                        break;
                    }
                    case 2: {
                        onExpression1 = new DuckDBText(((DuckDBSchema.DuckDBColumn)rightTableColumns.get(0)).getFullQualifiedName() + " IS NOT NULL");
                        onExpression2 = new DuckDBText(((DuckDBSchema.DuckDBColumn)rightTableColumns.get(0)).getFullQualifiedName() + " IS NULL");
                        break;
                    }
                    case 3: {
                        onExpression1 = new DuckDBText(((DuckDBSchema.DuckDBColumn)rightTableColumns.get(0)).getFullQualifiedName() + " TRUE");
                        onExpression2 = new DuckDBText(((DuckDBSchema.DuckDBColumn)rightTableColumns.get(0)).getFullQualifiedName() + " FALSE");
                        break;
                    }
                }
            } else {
                int choice = (int)Randomly.getNotCachedInteger(1, 7);
                switch (choice) {
                    case 1: {
                        onExpression1 = new DuckDBText(sameTypeColumns.get(0).getFullQualifiedName() + " > " + sameTypeColumns.get(1).getFullQualifiedName());
                        onExpression2 = new DuckDBText(sameTypeColumns.get(0).getFullQualifiedName() + " <= " + sameTypeColumns.get(1).getFullQualifiedName());
                        break;
                    }
                    case 2: {
                        onExpression1 = new DuckDBText(sameTypeColumns.get(0).getFullQualifiedName() + " < " + sameTypeColumns.get(1).getFullQualifiedName());
                        onExpression2 = new DuckDBText(sameTypeColumns.get(0).getFullQualifiedName() + " >= " + sameTypeColumns.get(1).getFullQualifiedName());
                        break;
                    }
                    case 3: {
                        onExpression1 = new DuckDBText(sameTypeColumns.get(0).getFullQualifiedName() + " = " + sameTypeColumns.get(1).getFullQualifiedName());
                        onExpression2 = new DuckDBText(sameTypeColumns.get(0).getFullQualifiedName() + " != " + sameTypeColumns.get(1).getFullQualifiedName());
                        break;
                    }
                    case 4: {
                        onExpression1 = new DuckDBText(sameTypeColumns.get(0).getFullQualifiedName() + " LIKE " + sameTypeColumns.get(1).getFullQualifiedName());
                        onExpression2 = new DuckDBText(sameTypeColumns.get(0).getFullQualifiedName() + " NOT LIKE " + sameTypeColumns.get(1).getFullQualifiedName());
                        break;
                    }
                    case 5: {
                        onExpression1 = new DuckDBText(sameTypeColumns.get(0).getFullQualifiedName() + " IN (" + sameTypeColumns.get(1).getFullQualifiedName() + ")");
                        onExpression2 = new DuckDBText(sameTypeColumns.get(0).getFullQualifiedName() + " NOT IN (" + sameTypeColumns.get(1).getFullQualifiedName() + ")");
                        break;
                    }
                    case 6: {
                        BinaryOperatorNode.Operator op = DuckDBExpressionGenerator.DuckDBBinaryComparisonOperator.getRandom();
                        onExpression1 = new DuckDBText(sameTypeColumns.get(0).getFullQualifiedName() + " " + op.getTextRepresentation() + " " + sameTypeColumns.get(1).getFullQualifiedName());
                        onExpression2 = new DuckDBText("NOT (" + sameTypeColumns.get(0).getFullQualifiedName() + " " + op.getTextRepresentation() + " " + sameTypeColumns.get(1).getFullQualifiedName() + ")");
                        break;
                    }
                }
            }
            joinExpressions.add(new DuckDBJoin(joinType, rightTable, onExpression1));
            joinExpressions.add(new DuckDBJoin(joinType, rightTable, onExpression2));
        }
        return joinExpressions;
    }

    private static List<DuckDBSchema.DuckDBColumn> getSameTypeColumns(List<DuckDBSchema.DuckDBColumn> leftTableColumns, List<DuckDBSchema.DuckDBColumn> rightTableColumns) {
        List<DuckDBSchema.DuckDBColumn> filteredLeftColumns = leftTableColumns.stream().filter(column -> !"rowid".equalsIgnoreCase(column.getName())).collect(Collectors.toList());
        List<DuckDBSchema.DuckDBColumn> filteredRightColumns = rightTableColumns.stream().filter(column -> !"rowid".equalsIgnoreCase(column.getName())).collect(Collectors.toList());
        ArrayList<DuckDBSchema.DuckDBDataType> leftTableColumnsType = new ArrayList<DuckDBSchema.DuckDBDataType>();
        ArrayList<DuckDBSchema.DuckDBDataType> rightTableColumnsType = new ArrayList<DuckDBSchema.DuckDBDataType>();
        for (DuckDBSchema.DuckDBColumn item : filteredLeftColumns) {
            leftTableColumnsType.add(((DuckDBSchema.DuckDBCompositeDataType)item.getType()).getPrimitiveDataType());
        }
        for (DuckDBSchema.DuckDBColumn item : filteredRightColumns) {
            rightTableColumnsType.add(((DuckDBSchema.DuckDBCompositeDataType)item.getType()).getPrimitiveDataType());
        }
        ArrayList intersection = new ArrayList(leftTableColumnsType);
        intersection.retainAll(rightTableColumnsType);
        ArrayList<DuckDBSchema.DuckDBColumn> columns = new ArrayList<DuckDBSchema.DuckDBColumn>();
        Iterator iterator = intersection.iterator();
        if (iterator.hasNext()) {
            DuckDBSchema.DuckDBDataType value = (DuckDBSchema.DuckDBDataType)((Object)iterator.next());
            int index1 = leftTableColumnsType.indexOf((Object)value);
            int index2 = rightTableColumnsType.indexOf((Object)value);
            columns.add((DuckDBSchema.DuckDBColumn)filteredLeftColumns.get(index1));
            columns.add((DuckDBSchema.DuckDBColumn)filteredRightColumns.get(index2));
            return columns;
        }
        return null;
    }

    public static enum JoinType {
        INNER,
        NATURAL,
        LEFT,
        RIGHT,
        FULL,
        ANTI,
        SEMI,
        CROSS;


        public static JoinType getRandom() {
            return Randomly.fromOptions(JoinType.values());
        }
    }
}

