/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.gen;

import java.util.List;
import java.util.stream.Collectors;
import sqlancer.Randomly;
import sqlancer.common.gen.SRSProDataValues;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.postgres.PostgresGlobalState;
import sqlancer.postgres.PostgresOptions;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.PostgresVisitor;
import sqlancer.postgres.ast.PostgresExpression;
import sqlancer.postgres.gen.PostgresCommon;
import sqlancer.postgres.gen.PostgresExpressionGenerator;

public final class PostgresInsertGenerator {
    private PostgresInsertGenerator() {
    }

    public static SQLQueryAdapter insert(PostgresGlobalState globalState) {
        PostgresSchema.PostgresTable table = ((PostgresSchema)globalState.getSchema()).getRandomTable(t -> !t.isView());
        return PostgresInsertGenerator.insert(globalState, table);
    }

    public static SQLQueryAdapter insert(PostgresGlobalState globalState, PostgresSchema.PostgresTable table) {
        ExpectedErrors errors = new ExpectedErrors();
        errors.add("cannot insert into column");
        PostgresCommon.addCommonExpressionErrors(errors);
        PostgresCommon.addCommonInsertUpdateErrors(errors);
        PostgresCommon.addCommonExpressionErrors(errors);
        errors.add("multiple assignments to same column");
        errors.add("violates foreign key constraint");
        errors.add("value too long for type character varying");
        errors.add("conflicting key value violates exclusion constraint");
        errors.add("violates not-null constraint");
        errors.add("current transaction is aborted");
        errors.add("bit string too long");
        errors.add("new row violates check option for view");
        errors.add("reached maximum value of sequence");
        errors.add("but expression is of type");
        StringBuilder sb = new StringBuilder();
        sb.append("INSERT INTO ");
        sb.append(table.getName());
        List<PostgresSchema.PostgresColumn> columns = table.getRandomNonEmptyColumnSubset();
        sb.append("(");
        sb.append(columns.stream().map(c -> c.getName()).collect(Collectors.joining(", ")));
        sb.append(")");
        if (Randomly.getBooleanWithRatherLowProbability()) {
            sb.append(" OVERRIDING");
            sb.append(" ");
            sb.append(Randomly.fromOptions("SYSTEM", "USER"));
            sb.append(" VALUE");
        }
        sb.append(" VALUES");
        if (((PostgresOptions)globalState.getDbmsSpecificOptions()).allowBulkInsert && Randomly.getBooleanWithSmallProbability()) {
            StringBuilder sbRowValue = new StringBuilder();
            sbRowValue.append("(");
            for (int i = 0; i < columns.size(); ++i) {
                if (i != 0) {
                    sbRowValue.append(", ");
                }
                sbRowValue.append(PostgresVisitor.asString(PostgresExpressionGenerator.generateConstant(globalState.getRandomly(), (PostgresSchema.PostgresDataType)((Object)columns.get(i).getType()))));
            }
            sbRowValue.append(")");
            int n = (int)Randomly.getNotCachedInteger(100, 1000);
            for (int i = 0; i < n; ++i) {
                if (i != 0) {
                    sb.append(", ");
                }
                sb.append((CharSequence)sbRowValue);
            }
        } else {
            int n = Randomly.smallNumber() + 1;
            for (int i = 0; i < n; ++i) {
                if (i != 0) {
                    sb.append(", ");
                }
                PostgresInsertGenerator.insertRow(globalState, sb, columns, n == 1);
            }
        }
        if (Randomly.getBooleanWithRatherLowProbability()) {
            sb.append(" ON CONFLICT ");
            if (Randomly.getBoolean()) {
                sb.append("(");
                sb.append(((PostgresSchema.PostgresColumn)table.getRandomColumn()).getName());
                sb.append(")");
                errors.add("there is no unique or exclusion constraint matching the ON CONFLICT specification");
            }
            sb.append(" DO NOTHING");
        }
        errors.add("duplicate key value violates unique constraint");
        errors.add("identity column defined as GENERATED ALWAYS");
        errors.add("out of range");
        errors.add("violates check constraint");
        errors.add("no partition of relation");
        errors.add("invalid input syntax");
        errors.add("division by zero");
        errors.add("violates foreign key constraint");
        errors.add("data type unknown");
        return new SQLQueryAdapter(sb.toString(), errors);
    }

    private static void insertRow(PostgresGlobalState globalState, StringBuilder sb, List<PostgresSchema.PostgresColumn> columns, boolean canBeDefault) {
        int poolProbability = ((PostgresOptions)globalState.getDbmsSpecificOptions()).getTestOracleFactory().contains(PostgresOptions.PostgresOracleFactory.SRSPRO) ? ((PostgresOptions)globalState.getDbmsSpecificOptions()).getSRSDataPoolProbability() : 0;
        sb.append("(");
        for (int i = 0; i < columns.size(); ++i) {
            String pooled;
            if (i != 0) {
                sb.append(", ");
            }
            if ((pooled = SRSProDataValues.choose(globalState.getRandomly(), poolProbability, ((PostgresSchema.PostgresDataType)((Object)columns.get(i).getType())).name())) != null) {
                sb.append(pooled);
                continue;
            }
            if (!Randomly.getBooleanWithSmallProbability() || !canBeDefault) {
                PostgresExpression generateConstant = Randomly.getBoolean() ? PostgresExpressionGenerator.generateConstant(globalState.getRandomly(), (PostgresSchema.PostgresDataType)((Object)columns.get(i).getType())) : new PostgresExpressionGenerator(globalState).generateExpression((PostgresSchema.PostgresDataType)((Object)columns.get(i).getType()));
                sb.append(PostgresVisitor.asString(generateConstant));
                continue;
            }
            sb.append("DEFAULT");
        }
        sb.append(")");
    }
}

