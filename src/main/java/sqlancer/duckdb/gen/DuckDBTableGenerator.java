/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.duckdb.gen;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.common.ast.newast.Node;
import sqlancer.common.gen.UntypedExpressionGenerator;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.duckdb.DuckDBErrors;
import sqlancer.duckdb.DuckDBOptions;
import sqlancer.duckdb.DuckDBProvider;
import sqlancer.duckdb.DuckDBSchema;
import sqlancer.duckdb.DuckDBToStringVisitor;
import sqlancer.duckdb.gen.DuckDBExpressionGenerator;

public class DuckDBTableGenerator {
    public SQLQueryAdapter getQuery(DuckDBProvider.DuckDBGlobalState globalState) {
        ExpectedErrors errors = new ExpectedErrors();
        StringBuilder sb = new StringBuilder();
        String tableName = ((DuckDBSchema)globalState.getSchema()).getFreeTableName();
        sb.append("CREATE TABLE ");
        sb.append(tableName);
        sb.append("(");
        List<DuckDBSchema.DuckDBColumn> columns = DuckDBTableGenerator.getNewColumns();
        Object gen = new DuckDBExpressionGenerator(globalState).setColumns(columns);
        for (int i = 0; i < columns.size(); ++i) {
            if (i != 0) {
                sb.append(", ");
            }
            sb.append(columns.get(i).getName());
            sb.append(" ");
            sb.append(columns.get(i).getType());
            if (((DuckDBOptions)globalState.getDbmsSpecificOptions()).testCollate && Randomly.getBooleanWithRatherLowProbability() && ((DuckDBSchema.DuckDBCompositeDataType)columns.get(i).getType()).getPrimitiveDataType() == DuckDBSchema.DuckDBDataType.VARCHAR) {
                sb.append(" COLLATE ");
                sb.append(DuckDBTableGenerator.getRandomCollate());
            }
            if (((DuckDBOptions)globalState.getDbmsSpecificOptions()).testIndexes && Randomly.getBooleanWithRatherLowProbability()) {
                sb.append(" UNIQUE");
            }
            if (((DuckDBOptions)globalState.getDbmsSpecificOptions()).testNotNullConstraints && Randomly.getBooleanWithRatherLowProbability()) {
                sb.append(" NOT NULL");
            }
            if (((DuckDBOptions)globalState.getDbmsSpecificOptions()).testCheckConstraints && Randomly.getBooleanWithRatherLowProbability()) {
                sb.append(" CHECK(");
                sb.append(DuckDBToStringVisitor.asString((Node)((UntypedExpressionGenerator)gen).generateExpression()));
                DuckDBErrors.addExpressionErrors(errors);
                sb.append(")");
            }
            if (!Randomly.getBoolean() || !((DuckDBOptions)globalState.getDbmsSpecificOptions()).testDefaultValues) continue;
            sb.append(" DEFAULT(");
            sb.append(DuckDBToStringVisitor.asString((Node)((UntypedExpressionGenerator)gen).generateConstant()));
            sb.append(")");
        }
        if (((DuckDBOptions)globalState.getDbmsSpecificOptions()).testIndexes && Randomly.getBoolean()) {
            errors.add("Invalid type for index");
            List<DuckDBSchema.DuckDBColumn> primaryKeyColumns = Randomly.nonEmptySubset(columns);
            sb.append(", PRIMARY KEY(");
            sb.append(primaryKeyColumns.stream().map(c -> c.getName()).collect(Collectors.joining(", ")));
            sb.append(")");
        }
        sb.append(")");
        return new SQLQueryAdapter(sb.toString(), errors, true);
    }

    public static String getRandomCollate() {
        return Randomly.fromOptions("NOCASE", "NOACCENT", "NOACCENT.NOCASE", "C", "POSIX");
    }

    private static List<DuckDBSchema.DuckDBColumn> getNewColumns() {
        ArrayList<DuckDBSchema.DuckDBColumn> columns = new ArrayList<DuckDBSchema.DuckDBColumn>();
        for (int i = 0; i < Randomly.smallNumber() + 1; ++i) {
            String columnName = String.format("c%d", i);
            DuckDBSchema.DuckDBCompositeDataType columnType = DuckDBSchema.DuckDBCompositeDataType.getRandomWithoutNull();
            columns.add(new DuckDBSchema.DuckDBColumn(columnName, columnType, false, false));
        }
        return columns;
    }
}

