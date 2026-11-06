/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.sqlite3.ast;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import sqlancer.Randomly;
import sqlancer.common.ast.newast.Node;
import sqlancer.common.ast.newast.TableReferenceNode;
import sqlancer.sqlite3.SQLite3GlobalState;
import sqlancer.sqlite3.ast.SQLite3Expression;
import sqlancer.sqlite3.gen.SQLite3ExpressionGenerator;
import sqlancer.sqlite3.schema.SQLite3DataType;
import sqlancer.sqlite3.schema.SQLite3Schema;

public class SQLite3Join
implements Node<SQLite3Expression> {
    private TableReferenceNode<SQLite3Expression, SQLite3Schema.SQLite3Table> leftTable;
    private TableReferenceNode<SQLite3Expression, SQLite3Schema.SQLite3Table> rightTable;
    private JoinType joinType;
    private final Node<SQLite3Expression> onCondition;

    public SQLite3Join(TableReferenceNode<SQLite3Expression, SQLite3Schema.SQLite3Table> leftTable, TableReferenceNode<SQLite3Expression, SQLite3Schema.SQLite3Table> rightTable, JoinType joinType, Node<SQLite3Expression> onCondition) {
        this.leftTable = leftTable;
        this.rightTable = rightTable;
        this.joinType = joinType;
        this.onCondition = onCondition;
    }

    public TableReferenceNode<SQLite3Expression, SQLite3Schema.SQLite3Table> getLeftTable() {
        return this.leftTable;
    }

    public TableReferenceNode<SQLite3Expression, SQLite3Schema.SQLite3Table> getRightTable() {
        return this.rightTable;
    }

    public JoinType getJoinType() {
        return this.joinType;
    }

    public Node<SQLite3Expression> getOnCondition() {
        return this.onCondition;
    }

    public void setJoinType(JoinType type) {
        this.joinType = type;
    }

    public void swapTableOrder() {
        TableReferenceNode<SQLite3Expression, SQLite3Schema.SQLite3Table> tmpTable = this.leftTable;
        this.leftTable = this.rightTable;
        this.rightTable = tmpTable;
    }

    public static List<Node<SQLite3Expression>> getJoinOrigin(List<TableReferenceNode<SQLite3Expression, SQLite3Schema.SQLite3Table>> tableList, SQLite3GlobalState globalState) {
        ArrayList<Node<SQLite3Expression>> joinExpressions = new ArrayList<Node<SQLite3Expression>>();
        block10: while (tableList.size() >= 2 && Randomly.getBooleanWithRatherLowProbability()) {
            TableReferenceNode<SQLite3Expression, SQLite3Schema.SQLite3Table> leftTable = tableList.remove(0);
            TableReferenceNode<SQLite3Expression, SQLite3Schema.SQLite3Table> rightTable = tableList.remove(0);
            ArrayList<SQLite3Schema.SQLite3Column> columns = new ArrayList<SQLite3Schema.SQLite3Column>(leftTable.getTable().getColumns());
            columns.addAll(rightTable.getTable().getColumns());
            SQLite3ExpressionGenerator joinGen = new SQLite3ExpressionGenerator(globalState).setColumns(columns);
            switch (JoinType.getRandom()) {
                case INNER: {
                    joinExpressions.add(new SQLite3Join(leftTable, rightTable, JoinType.INNER, (Node)((Object)joinGen.generateExpression())));
                    continue block10;
                }
                case NATURAL: {
                    joinExpressions.add(new SQLite3Join(leftTable, rightTable, JoinType.NATURAL, null));
                    continue block10;
                }
                case LEFT: {
                    joinExpressions.add(new SQLite3Join(leftTable, rightTable, JoinType.LEFT, (Node)((Object)joinGen.generateExpression())));
                    continue block10;
                }
                case RIGHT: {
                    joinExpressions.add(new SQLite3Join(leftTable, rightTable, JoinType.RIGHT, (Node)((Object)joinGen.generateExpression())));
                    continue block10;
                }
                case FULL: {
                    joinExpressions.add(new SQLite3Join(leftTable, rightTable, JoinType.FULL, (Node)((Object)joinGen.generateExpression())));
                    continue block10;
                }
                case ANTI: {
                    joinExpressions.add(new SQLite3Join(leftTable, rightTable, JoinType.ANTI, (Node)((Object)joinGen.generateExpression())));
                    continue block10;
                }
                case SEMI: {
                    joinExpressions.add(new SQLite3Join(leftTable, rightTable, JoinType.SEMI, (Node)((Object)joinGen.generateExpression())));
                    continue block10;
                }
                case CROSS: {
                    joinExpressions.add(new SQLite3Join(leftTable, rightTable, JoinType.CROSS, null));
                    continue block10;
                }
            }
            throw new AssertionError();
        }
        return joinExpressions;
    }

    private static SQLite3Expression.Join.JoinType convertJoinType(JoinType joinType) {
        switch (joinType) {
            case INNER: {
                return SQLite3Expression.Join.JoinType.INNER;
            }
            case NATURAL: {
                return SQLite3Expression.Join.JoinType.NATURAL;
            }
            case LEFT: {
                return SQLite3Expression.Join.JoinType.OUTER;
            }
            case RIGHT: {
                return SQLite3Expression.Join.JoinType.RIGHT;
            }
            case FULL: {
                return SQLite3Expression.Join.JoinType.FULL;
            }
            case CROSS: {
                return SQLite3Expression.Join.JoinType.CROSS;
            }
            case SEMI: {
                return SQLite3Expression.Join.JoinType.SEMI;
            }
            case ANTI: {
                return SQLite3Expression.Join.JoinType.ANTI;
            }
        }
        throw new AssertionError((Object)joinType);
    }

    private static SQLite3Expression unwrapExpression(Node<SQLite3Expression> node) {
        if (node == null) {
            return null;
        }
        if (node instanceof SQLite3Expression) {
            return (SQLite3Expression)((Object)node);
        }
        return (SQLite3Expression)((Object)node);
    }

    public static List<SQLite3Expression.Join> getJoin(List<TableReferenceNode<SQLite3Expression, SQLite3Schema.SQLite3Table>> tableList, SQLite3GlobalState globalState, JoinType joinType) {
        ArrayList<SQLite3Expression.Join> joinExpressions = new ArrayList<SQLite3Expression.Join>();
        if (tableList.size() >= 2) {
            TableReferenceNode<SQLite3Expression, SQLite3Schema.SQLite3Table> leftTable = tableList.get(0);
            TableReferenceNode<SQLite3Expression, SQLite3Schema.SQLite3Table> rightTable = tableList.get(1);
            ArrayList<SQLite3Schema.SQLite3Column> leftTableColumns = new ArrayList<SQLite3Schema.SQLite3Column>(leftTable.getTable().getColumns());
            ArrayList<SQLite3Schema.SQLite3Column> rightTableColumns = new ArrayList<SQLite3Schema.SQLite3Column>(rightTable.getTable().getColumns());
            List<SQLite3Schema.SQLite3Column> sameTypeColumns = SQLite3Join.getSameTypeColumns(leftTableColumns, rightTableColumns);
            SQLite3Expression.SQLite3Text onCondition = null;
            if (joinType == JoinType.NATURAL) {
                onCondition = null;
            } else if (sameTypeColumns == null) {
                int choice = (int)Randomly.getNotCachedInteger(1, 2);
                switch (choice) {
                    case 1: {
                        String[] operators = new String[]{"IS NULL", "IS NOT NULL"};
                        String selectedOperator = operators[new Random().nextInt(operators.length)];
                        onCondition = new SQLite3Expression.SQLite3Text(((SQLite3Schema.SQLite3Column)rightTableColumns.get(0)).getFullQualifiedName() + " " + selectedOperator, null);
                        break;
                    }
                    case 2: {
                        String[] operators = new String[]{" TRUE", " FALSE"};
                        String selectedOperator = operators[new Random().nextInt(operators.length)];
                        onCondition = new SQLite3Expression.SQLite3Text(((SQLite3Schema.SQLite3Column)rightTableColumns.get(0)).getFullQualifiedName() + " " + selectedOperator, null);
                        break;
                    }
                }
            } else {
                onCondition = new SQLite3Expression.SQLite3Text(sameTypeColumns.get(0).getFullQualifiedName() + "=" + sameTypeColumns.get(1).getFullQualifiedName(), null);
            }
            SQLite3Expression.Join.JoinType convertedJoinType = SQLite3Join.convertJoinType(joinType);
            if (convertedJoinType == SQLite3Expression.Join.JoinType.NATURAL) {
                joinExpressions.add(new SQLite3Expression.Join(rightTable.getTable(), convertedJoinType));
            } else {
                joinExpressions.add(new SQLite3Expression.Join(rightTable.getTable(), onCondition, convertedJoinType));
            }
        }
        return joinExpressions;
    }

    public static List<SQLite3Expression.Join> getJoinWhere(List<TableReferenceNode<SQLite3Expression, SQLite3Schema.SQLite3Table>> tableList, SQLite3GlobalState globalState, JoinType joinType) {
        ArrayList<SQLite3Expression.Join> joinExpressions = new ArrayList<SQLite3Expression.Join>();
        if (tableList.size() >= 2) {
            TableReferenceNode<SQLite3Expression, SQLite3Schema.SQLite3Table> leftTable = tableList.get(0);
            TableReferenceNode<SQLite3Expression, SQLite3Schema.SQLite3Table> rightTable = tableList.get(1);
            ArrayList<SQLite3Schema.SQLite3Column> leftTableColumns = new ArrayList<SQLite3Schema.SQLite3Column>(leftTable.getTable().getColumns());
            ArrayList<SQLite3Schema.SQLite3Column> rightTableColumns = new ArrayList<SQLite3Schema.SQLite3Column>(rightTable.getTable().getColumns());
            List<SQLite3Schema.SQLite3Column> sameTypeColumns = SQLite3Join.getSameTypeColumns(leftTableColumns, rightTableColumns);
            SQLite3Expression.SQLite3Text filter = null;
            block0 : switch (joinType) {
                case INNER: {
                    int choice = (int)Randomly.getNotCachedInteger(1, 4);
                    switch (choice) {
                        case 1: {
                            if (Randomly.getBoolean()) {
                                filter = new SQLite3Expression.SQLite3Text(((SQLite3Schema.SQLite3Column)leftTableColumns.get(0)).getFullQualifiedName() + " IS NOT NULL WHERE " + ((SQLite3Schema.SQLite3Column)leftTableColumns.get(0)).getFullQualifiedName() + " IS NULL", null);
                                break block0;
                            }
                            filter = new SQLite3Expression.SQLite3Text(((SQLite3Schema.SQLite3Column)leftTableColumns.get(0)).getFullQualifiedName() + " IS NULL WHERE " + ((SQLite3Schema.SQLite3Column)leftTableColumns.get(0)).getFullQualifiedName() + " IS NOT NULL", null);
                            break block0;
                        }
                        case 2: {
                            if (Randomly.getBoolean()) {
                                filter = new SQLite3Expression.SQLite3Text(((SQLite3Schema.SQLite3Column)leftTableColumns.get(0)).getFullQualifiedName() + " IS NOT NULL AND " + ((SQLite3Schema.SQLite3Column)leftTableColumns.get(0)).getFullQualifiedName() + " IS NULL", null);
                                break block0;
                            }
                            filter = new SQLite3Expression.SQLite3Text(((SQLite3Schema.SQLite3Column)leftTableColumns.get(0)).getFullQualifiedName() + " IS NULL AND " + ((SQLite3Schema.SQLite3Column)leftTableColumns.get(0)).getFullQualifiedName() + " IS NOT NULL", null);
                            break block0;
                        }
                        case 3: {
                            if (sameTypeColumns == null || sameTypeColumns.size() < 2) break block0;
                            if (Randomly.getBoolean()) {
                                filter = new SQLite3Expression.SQLite3Text(sameTypeColumns.get(0).getFullQualifiedName() + " > " + sameTypeColumns.get(1).getFullQualifiedName() + " AND " + sameTypeColumns.get(0).getFullQualifiedName() + " <= " + sameTypeColumns.get(1).getFullQualifiedName(), null);
                                break block0;
                            }
                            filter = new SQLite3Expression.SQLite3Text(sameTypeColumns.get(0).getFullQualifiedName() + " < " + sameTypeColumns.get(1).getFullQualifiedName() + " AND " + sameTypeColumns.get(0).getFullQualifiedName() + " >= " + sameTypeColumns.get(1).getFullQualifiedName(), null);
                            break block0;
                        }
                        case 4: {
                            if (sameTypeColumns == null || sameTypeColumns.size() < 2) break block0;
                            if (Randomly.getBoolean()) {
                                filter = new SQLite3Expression.SQLite3Text(sameTypeColumns.get(0).getFullQualifiedName() + " = " + sameTypeColumns.get(1).getFullQualifiedName() + " AND " + sameTypeColumns.get(0).getFullQualifiedName() + " != " + sameTypeColumns.get(1).getFullQualifiedName(), null);
                                break block0;
                            }
                            filter = new SQLite3Expression.SQLite3Text(sameTypeColumns.get(0).getFullQualifiedName() + " LIKE " + sameTypeColumns.get(1).getFullQualifiedName() + " AND " + sameTypeColumns.get(0).getFullQualifiedName() + " NOT LIKE " + sameTypeColumns.get(1).getFullQualifiedName(), null);
                            break block0;
                        }
                    }
                    break;
                }
                case LEFT: {
                    int choice = (int)Randomly.getNotCachedInteger(1, 1);
                    switch (choice) {
                        case 1: {
                            filter = new SQLite3Expression.SQLite3Text(((SQLite3Schema.SQLite3Column)rightTableColumns.get(0)).getFullQualifiedName() + " IS NULL WHERE " + ((SQLite3Schema.SQLite3Column)rightTableColumns.get(0)).getFullQualifiedName() + " IS NOT NULL", null);
                            break block0;
                        }
                    }
                    break;
                }
                case RIGHT: {
                    int choice = (int)Randomly.getNotCachedInteger(1, 1);
                    switch (choice) {
                        case 1: {
                            filter = new SQLite3Expression.SQLite3Text(((SQLite3Schema.SQLite3Column)leftTableColumns.get(0)).getFullQualifiedName() + " IS NULL WHERE " + ((SQLite3Schema.SQLite3Column)leftTableColumns.get(0)).getFullQualifiedName() + " IS NOT NULL", null);
                            break block0;
                        }
                    }
                    break;
                }
                case SEMI: {
                    int choice = (int)Randomly.getNotCachedInteger(1, 4);
                    switch (choice) {
                        case 1: {
                            if (Randomly.getBoolean()) {
                                filter = new SQLite3Expression.SQLite3Text(((SQLite3Schema.SQLite3Column)rightTableColumns.get(0)).getFullQualifiedName() + " IS NULL AND " + ((SQLite3Schema.SQLite3Column)rightTableColumns.get(0)).getFullQualifiedName() + " IS NOT NULL", null);
                                break block0;
                            }
                            filter = new SQLite3Expression.SQLite3Text("FALSE", null);
                            break block0;
                        }
                        case 2: {
                            if (Randomly.getBoolean()) {
                                filter = new SQLite3Expression.SQLite3Text(((SQLite3Schema.SQLite3Column)leftTableColumns.get(0)).getFullQualifiedName() + " IS NOT NULL WHERE " + ((SQLite3Schema.SQLite3Column)leftTableColumns.get(0)).getFullQualifiedName() + " IS NULL", null);
                                break block0;
                            }
                            filter = new SQLite3Expression.SQLite3Text(((SQLite3Schema.SQLite3Column)leftTableColumns.get(0)).getFullQualifiedName() + " IS NULL WHERE " + ((SQLite3Schema.SQLite3Column)leftTableColumns.get(0)).getFullQualifiedName() + " IS NOT NULL", null);
                            break block0;
                        }
                        case 3: {
                            if (sameTypeColumns == null || sameTypeColumns.size() < 2) break block0;
                            if (Randomly.getBoolean()) {
                                filter = new SQLite3Expression.SQLite3Text(sameTypeColumns.get(0).getFullQualifiedName() + " > " + sameTypeColumns.get(1).getFullQualifiedName() + " AND " + sameTypeColumns.get(0).getFullQualifiedName() + " <= " + sameTypeColumns.get(1).getFullQualifiedName(), null);
                                break block0;
                            }
                            filter = new SQLite3Expression.SQLite3Text(sameTypeColumns.get(0).getFullQualifiedName() + " < " + sameTypeColumns.get(1).getFullQualifiedName() + " AND " + sameTypeColumns.get(0).getFullQualifiedName() + " >= " + sameTypeColumns.get(1).getFullQualifiedName(), null);
                            break block0;
                        }
                        case 4: {
                            if (sameTypeColumns == null || sameTypeColumns.size() < 2) break block0;
                            if (Randomly.getBoolean()) {
                                filter = new SQLite3Expression.SQLite3Text(sameTypeColumns.get(0).getFullQualifiedName() + " = " + sameTypeColumns.get(1).getFullQualifiedName() + " AND " + sameTypeColumns.get(0).getFullQualifiedName() + " != " + sameTypeColumns.get(1).getFullQualifiedName(), null);
                                break block0;
                            }
                            filter = new SQLite3Expression.SQLite3Text(sameTypeColumns.get(0).getFullQualifiedName() + " LIKE " + sameTypeColumns.get(1).getFullQualifiedName() + " AND " + sameTypeColumns.get(0).getFullQualifiedName() + " NOT LIKE " + sameTypeColumns.get(1).getFullQualifiedName(), null);
                            break block0;
                        }
                    }
                    break;
                }
                case ANTI: {
                    int choice = (int)Randomly.getNotCachedInteger(1, 3);
                    switch (choice) {
                        case 1: {
                            if (Randomly.getBoolean()) {
                                filter = new SQLite3Expression.SQLite3Text(((SQLite3Schema.SQLite3Column)rightTableColumns.get(0)).getFullQualifiedName() + " IS NULL OR " + ((SQLite3Schema.SQLite3Column)rightTableColumns.get(0)).getFullQualifiedName() + " IS NOT NULL", null);
                                break block0;
                            }
                            filter = new SQLite3Expression.SQLite3Text("TRUE", null);
                            break block0;
                        }
                        case 2: {
                            if (Randomly.getBoolean()) {
                                filter = new SQLite3Expression.SQLite3Text(((SQLite3Schema.SQLite3Column)leftTableColumns.get(0)).getFullQualifiedName() + " IS NULL WHERE " + ((SQLite3Schema.SQLite3Column)leftTableColumns.get(0)).getFullQualifiedName() + " IS NULL", null);
                                break block0;
                            }
                            filter = new SQLite3Expression.SQLite3Text(((SQLite3Schema.SQLite3Column)leftTableColumns.get(0)).getFullQualifiedName() + " IS NOT NULL WHERE " + ((SQLite3Schema.SQLite3Column)leftTableColumns.get(0)).getFullQualifiedName() + " IS NOT NULL", null);
                            break block0;
                        }
                        case 3: {
                            filter = new SQLite3Expression.SQLite3Text(((SQLite3Schema.SQLite3Column)leftTableColumns.get(0)).getFullQualifiedName() + " IS NOT NULL WHERE " + ((SQLite3Schema.SQLite3Column)leftTableColumns.get(0)).getFullQualifiedName() + " IS NOT NULL", null);
                            break block0;
                        }
                    }
                    break;
                }
            }
            SQLite3Expression.Join.JoinType convertedJoinType = SQLite3Join.convertJoinType(joinType);
            if (convertedJoinType == SQLite3Expression.Join.JoinType.NATURAL) {
                joinExpressions.add(new SQLite3Expression.Join(rightTable.getTable(), convertedJoinType));
            } else {
                joinExpressions.add(new SQLite3Expression.Join(rightTable.getTable(), filter, convertedJoinType));
            }
        }
        return joinExpressions;
    }

    private static List<SQLite3Schema.SQLite3Column> getSameTypeColumns(List<SQLite3Schema.SQLite3Column> leftTableColumns, List<SQLite3Schema.SQLite3Column> rightTableColumns) {
        ArrayList<SQLite3DataType> leftTableColumnsType = new ArrayList<SQLite3DataType>();
        ArrayList<SQLite3DataType> rightTableColumnsType = new ArrayList<SQLite3DataType>();
        for (SQLite3Schema.SQLite3Column item : leftTableColumns) {
            leftTableColumnsType.add((SQLite3DataType)((Object)item.getType()));
        }
        for (SQLite3Schema.SQLite3Column item : rightTableColumns) {
            rightTableColumnsType.add((SQLite3DataType)((Object)item.getType()));
        }
        ArrayList intersection = new ArrayList(leftTableColumnsType);
        intersection.retainAll(rightTableColumnsType);
        ArrayList<SQLite3Schema.SQLite3Column> columns = new ArrayList<SQLite3Schema.SQLite3Column>();
        Iterator iterator = intersection.iterator();
        if (iterator.hasNext()) {
            SQLite3DataType value = (SQLite3DataType)((Object)iterator.next());
            int index1 = leftTableColumnsType.indexOf((Object)value);
            int index2 = rightTableColumnsType.indexOf((Object)value);
            columns.add(leftTableColumns.get(index1));
            columns.add(rightTableColumns.get(index2));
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

