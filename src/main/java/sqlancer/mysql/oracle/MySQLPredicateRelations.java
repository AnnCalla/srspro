/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.mysql.oracle;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.common.schema.AbstractTableColumn;
import sqlancer.mysql.MySQLSchema;

public final class MySQLPredicateRelations {
    private MySQLPredicateRelations() {
    }

    public static List<PredicateFragment> opposite(List<MySQLSchema.MySQLTable> tables, Function<List<MySQLSchema.MySQLColumn>, PredicateFragment> source) {
        List relationDependencies;
        String q;
        String p;
        if (tables.size() < 2) {
            return Collections.emptyList();
        }
        List<MySQLSchema.MySQLColumn> columns = MySQLPredicateRelations.allColumns(tables.subList(0, 2));
        PredicateFragment contextP = source.apply(columns);
        if (Randomly.getBoolean()) {
            return Arrays.asList(contextP, new PredicateFragment("NOT (" + contextP.sql + ")", contextP.dependencies, contextP.recursive));
        }
        PredicateFragment contextQ = source.apply(columns);
        List pairs = MySQLPredicateRelations.compatibleColumnPairs(columns).stream().filter(pair -> ((MySQLSchema.MySQLColumn)pair.get(0)).getTable() != ((MySQLSchema.MySQLColumn)pair.get(1)).getTable()).collect(Collectors.toList());
        if (pairs.isEmpty() || Randomly.getBoolean()) {
            MySQLSchema.MySQLColumn column = Randomly.fromList(columns);
            p = MySQLPredicateRelations.binary("AND", contextP.sql, column.getFullQualifiedName() + " IS NULL");
            q = MySQLPredicateRelations.binary("AND", contextQ.sql, column.getFullQualifiedName() + " IS NOT NULL");
            relationDependencies = Collections.singletonList(column);
        } else {
            List pair2 = (List)Randomly.fromList(pairs);
            String left = ((MySQLSchema.MySQLColumn)pair2.get(0)).getFullQualifiedName();
            String right = ((MySQLSchema.MySQLColumn)pair2.get(1)).getFullQualifiedName();
            String[] operators = new String[]{">", "<", "=", "=", "LIKE", "IN"};
            String[] opposites = new String[]{"<=", ">=", "!=", "<>", "NOT LIKE", "NOT IN"};
            int choice = (int)Randomly.getNotCachedInteger(0, operators.length);
            Object rhs = choice == 5 ? "(" + right + ")" : right;
            p = MySQLPredicateRelations.binary("AND", contextP.sql, left + " " + operators[choice] + " " + (String)rhs);
            q = MySQLPredicateRelations.binary("AND", contextQ.sql, left + " " + opposites[choice] + " " + (String)rhs);
            relationDependencies = pair2;
        }
        return Arrays.asList(new PredicateFragment(p, MySQLPredicateRelations.mergeDependencies(contextP.dependencies, relationDependencies), contextP.recursive), new PredicateFragment(q, MySQLPredicateRelations.mergeDependencies(contextQ.dependencies, relationDependencies), contextQ.recursive));
    }

    public static PredicateFragment impossible(List<MySQLSchema.MySQLTable> tables, Function<List<MySQLSchema.MySQLColumn>, PredicateFragment> source) {
        Object contradiction;
        if (tables.isEmpty()) {
            throw new IllegalArgumentException("At least one table is required");
        }
        List<MySQLSchema.MySQLColumn> columns = MySQLPredicateRelations.allColumns(tables);
        PredicateFragment context = source.apply(columns);
        MySQLSchema.MySQLColumn column = Randomly.fromList(columns);
        String name = column.getFullQualifiedName();
        switch ((int)Randomly.getNotCachedInteger(0, 5)) {
            case 0: {
                contradiction = MySQLPredicateRelations.binary("AND", name + " IS NULL", name + " IS NOT NULL");
                break;
            }
            case 1: {
                contradiction = name + " NOT IN (" + name + ")";
                break;
            }
            case 2: {
                contradiction = "NULLIF(" + name + ", " + name + ") IS NOT NULL";
                break;
            }
            case 3: {
                contradiction = "COALESCE(" + name + ", NULL) != COALESCE(" + name + ", NULL)";
                break;
            }
            default: {
                contradiction = "FALSE";
            }
        }
        return new PredicateFragment(MySQLPredicateRelations.binary("AND", context.sql, (String)contradiction), MySQLPredicateRelations.mergeDependencies(context.dependencies, Collections.singletonList(column)), context.recursive);
    }

    static List<List<MySQLSchema.MySQLColumn>> compatibleColumnPairs(List<MySQLSchema.MySQLColumn> columns) {
        ArrayList<List<MySQLSchema.MySQLColumn>> pairs = new ArrayList<List<MySQLSchema.MySQLColumn>>();
        for (int left = 0; left < columns.size(); ++left) {
            for (int right = left + 1; right < columns.size(); ++right) {
                MySQLSchema.MySQLDataType rightType;
                MySQLSchema.MySQLDataType leftType = (MySQLSchema.MySQLDataType)((Object)columns.get(left).getType());
                if (leftType != (rightType = (MySQLSchema.MySQLDataType)((Object)columns.get(right).getType())) && (!leftType.isNumeric() || !rightType.isNumeric())) continue;
                pairs.add(Arrays.asList(columns.get(left), columns.get(right)));
            }
        }
        return pairs;
    }

    static List<MySQLSchema.MySQLColumn> mergeDependencies(List<MySQLSchema.MySQLColumn> left, List<MySQLSchema.MySQLColumn> right) {
        ArrayList<MySQLSchema.MySQLColumn> result = new ArrayList<MySQLSchema.MySQLColumn>(left);
        result.addAll(right);
        return MySQLPredicateRelations.unique(result);
    }

    private static List<MySQLSchema.MySQLColumn> allColumns(List<MySQLSchema.MySQLTable> tables) {
        return tables.stream().flatMap(table -> table.getColumns().stream()).collect(Collectors.toList());
    }

    private static List<MySQLSchema.MySQLColumn> unique(List<MySQLSchema.MySQLColumn> columns) {
        return new ArrayList<MySQLSchema.MySQLColumn>(new LinkedHashSet(Objects.requireNonNull(columns)));
    }

    private static String binary(String operator, String left, String right) {
        return "(" + left + ") " + operator + " (" + right + ")";
    }

    public static final class PredicateFragment {
        public final String sql;
        public final List<MySQLSchema.MySQLColumn> dependencies;
        public final boolean recursive;

        public PredicateFragment(String sql, List<MySQLSchema.MySQLColumn> dependencies) {
            this(sql, dependencies, false);
        }

        public PredicateFragment(String sql, List<MySQLSchema.MySQLColumn> dependencies, boolean recursive) {
            this.sql = Objects.requireNonNull(sql);
            this.dependencies = Collections.unmodifiableList(MySQLPredicateRelations.unique(dependencies));
            this.recursive = recursive;
        }
    }
}

