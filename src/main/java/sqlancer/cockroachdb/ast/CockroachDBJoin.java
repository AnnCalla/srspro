/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.cockroachdb.ast;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.cockroachdb.CockroachDBProvider;
import sqlancer.cockroachdb.CockroachDBSchema;
import sqlancer.cockroachdb.ast.CockroachDBBinaryComparisonOperator;
import sqlancer.cockroachdb.ast.CockroachDBExpression;
import sqlancer.cockroachdb.ast.CockroachDBTableReference;
import sqlancer.cockroachdb.ast.CockroachDBText;

public class CockroachDBJoin
implements CockroachDBExpression {
    private final CockroachDBExpression leftTable;
    private final CockroachDBExpression rightTable;
    private JoinType joinType;
    private CockroachDBExpression onCondition;

    public CockroachDBJoin(CockroachDBExpression leftTable, CockroachDBExpression rightTable, JoinType joinType, CockroachDBExpression whereCondition) {
        this.leftTable = leftTable;
        this.rightTable = rightTable;
        this.joinType = joinType;
        this.onCondition = whereCondition;
    }

    public CockroachDBExpression getLeftTable() {
        return this.leftTable;
    }

    public CockroachDBExpression getRightTable() {
        return this.rightTable;
    }

    public void setJoinType(JoinType joinType) {
        this.joinType = joinType;
    }

    public JoinType getJoinType() {
        return this.joinType;
    }

    public void setOnCondition(CockroachDBExpression onCondition) {
        this.onCondition = onCondition;
    }

    public CockroachDBExpression getOnCondition() {
        return this.onCondition;
    }

    public static CockroachDBJoin createJoin(CockroachDBExpression left, CockroachDBExpression right, JoinType type, CockroachDBExpression onClause) {
        if (type.compareTo(JoinType.CROSS) >= 0) {
            return new CockroachDBJoin(left, right, type, null);
        }
        return new CockroachDBJoin(left, right, type, onClause);
    }

    public static List<CockroachDBExpression> getJoin(List<CockroachDBExpression> tableList, CockroachDBProvider.CockroachDBGlobalState globalState, JoinType type) {
        ArrayList<CockroachDBExpression> joinExpressions = new ArrayList<CockroachDBExpression>();
        if (tableList.size() >= 2) {
            ArrayList<CockroachDBSchema.CockroachDBColumn> rightTableColumns;
            CockroachDBTableReference leftTable = (CockroachDBTableReference)tableList.get(0);
            CockroachDBTableReference rightTable = (CockroachDBTableReference)tableList.get(1);
            ArrayList<CockroachDBSchema.CockroachDBColumn> leftTableColumns = new ArrayList<CockroachDBSchema.CockroachDBColumn>(leftTable.getTable().getColumns());
            List<CockroachDBSchema.CockroachDBColumn> sameTypeColumns = CockroachDBJoin.getSameTypeColumns(leftTableColumns, rightTableColumns = new ArrayList<CockroachDBSchema.CockroachDBColumn>(rightTable.getTable().getColumns()));
            if (sameTypeColumns == null) {
                throw new IgnoreMeException();
            }
            CockroachDBBinaryComparisonOperator.CockroachDBComparisonOperator operator = CockroachDBBinaryComparisonOperator.CockroachDBComparisonOperator.getRandom();
            CockroachDBText onCondition = new CockroachDBText(sameTypeColumns.get(0).getFullQualifiedName() + " " + operator.getTextRepresentation() + " " + sameTypeColumns.get(1).getFullQualifiedName());
            joinExpressions.add(CockroachDBJoin.createJoin(leftTable, rightTable, type, onCondition));
        }
        return joinExpressions;
    }

    private static List<CockroachDBSchema.CockroachDBColumn> getSameTypeColumns(List<CockroachDBSchema.CockroachDBColumn> leftTableColumns, List<CockroachDBSchema.CockroachDBColumn> rightTableColumns) {
        ArrayList<CockroachDBSchema.CockroachDBDataType> leftTableColumnsType = new ArrayList<CockroachDBSchema.CockroachDBDataType>();
        ArrayList<CockroachDBSchema.CockroachDBDataType> rightTableColumnsType = new ArrayList<CockroachDBSchema.CockroachDBDataType>();
        for (CockroachDBSchema.CockroachDBColumn item : leftTableColumns) {
            leftTableColumnsType.add(((CockroachDBSchema.CockroachDBCompositeDataType)item.getType()).getPrimitiveDataType());
        }
        for (CockroachDBSchema.CockroachDBColumn item : rightTableColumns) {
            rightTableColumnsType.add(((CockroachDBSchema.CockroachDBCompositeDataType)item.getType()).getPrimitiveDataType());
        }
        ArrayList intersection = new ArrayList(leftTableColumnsType);
        intersection.retainAll(rightTableColumnsType);
        ArrayList<CockroachDBSchema.CockroachDBColumn> columns = new ArrayList<CockroachDBSchema.CockroachDBColumn>();
        Iterator iterator = intersection.iterator();
        if (iterator.hasNext()) {
            CockroachDBSchema.CockroachDBDataType value = (CockroachDBSchema.CockroachDBDataType)((Object)iterator.next());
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
        LEFT,
        RIGHT,
        FULL,
        ANTI,
        SEMI,
        CROSS,
        NATURAL;


        public static JoinType getRandom() {
            return Randomly.fromOptions(JoinType.values());
        }

        public static JoinType getRandomExcept(JoinType ... exclude) {
            JoinType[] values = (JoinType[])Arrays.stream(JoinType.values()).filter(m -> !Arrays.asList(exclude).contains(m)).toArray(JoinType[]::new);
            return Randomly.fromOptions(values);
        }
    }
}

