/*
 * Decompiled with CFR 0.152.
 */
package sqlancer.postgres.gen;

import java.util.List;
import java.util.regex.Pattern;
import sqlancer.IgnoreMeException;
import sqlancer.Randomly;
import sqlancer.common.query.ExpectedErrors;
import sqlancer.common.query.SQLQueryAdapter;
import sqlancer.postgres.PostgresGlobalState;
import sqlancer.postgres.PostgresSchema;
import sqlancer.postgres.PostgresVisitor;
import sqlancer.postgres.gen.PostgresCommon;
import sqlancer.postgres.gen.PostgresExpressionGenerator;

public class PostgresAlterTableGenerator {
    private static final Pattern ONLY_PRIMARY_KEY_NOT_NULL_ERROR = Pattern.compile(
            "column \"[^\"]+\" of table \"[^\"]+\" is not marked NOT NULL");
    private PostgresSchema.PostgresTable randomTable;
    private Randomly r;
    private static PostgresSchema.PostgresColumn randomColumn;
    private boolean generateOnlyKnown;
    private List<String> opClasses;
    private PostgresGlobalState globalState;

    public PostgresAlterTableGenerator(PostgresSchema.PostgresTable randomTable, PostgresGlobalState globalState, boolean generateOnlyKnown) {
        this.randomTable = randomTable;
        this.globalState = globalState;
        this.r = globalState.getRandomly();
        this.generateOnlyKnown = generateOnlyKnown;
        this.opClasses = globalState.getOpClasses();
    }

    public static SQLQueryAdapter create(PostgresSchema.PostgresTable randomTable, PostgresGlobalState globalState, boolean generateOnlyKnown) {
        return new PostgresAlterTableGenerator(randomTable, globalState, generateOnlyKnown).generate();
    }

    public List<Action> getActions(ExpectedErrors errors) {
        PostgresCommon.addCommonExpressionErrors(errors);
        PostgresCommon.addCommonInsertUpdateErrors(errors);
        PostgresCommon.addCommonTableErrors(errors);
        errors.add("cannot drop desired object(s) because other objects depend on them");
        errors.add("invalid input syntax for");
        errors.add("it has pending trigger events");
        errors.add("could not open relation");
        errors.add("functions in index expression must be marked IMMUTABLE");
        errors.add("functions in index predicate must be marked IMMUTABLE");
        errors.add("has no default operator class for access method");
        errors.add("does not accept data type");
        errors.add("does not exist for access method");
        errors.add("could not find cast from");
        errors.add("does not exist");
        errors.add("constraints on permanent tables may reference only permanent tables");
        List<Action> action = Randomly.getBoolean() ? Randomly.nonEmptySubset(Action.values()) : Randomly.subset(Randomly.smallNumber(), Action.values());
        if (this.randomTable.getColumns().size() == 1) {
            action.remove((Object)Action.ALTER_TABLE_DROP_COLUMN);
        }
        if (this.randomTable.getIndexes().isEmpty()) {
            action.remove((Object)Action.ADD_TABLE_CONSTRAINT_USING_INDEX);
            action.remove((Object)Action.CLUSTER_ON);
        }
        action.remove((Object)Action.SET_WITH_OIDS);
        if (!this.randomTable.hasIndexes()) {
            action.remove((Object)Action.ADD_TABLE_CONSTRAINT_USING_INDEX);
        }
        if (action.isEmpty()) {
            throw new IgnoreMeException();
        }
        return action;
    }

    public SQLQueryAdapter generate() {
        ExpectedErrors errors = new ExpectedErrors();
        int i = 0;
        List<Action> action = this.getActions(errors);
        StringBuilder sb = new StringBuilder();
        sb.append("ALTER TABLE ");
        boolean only = Randomly.getBoolean();
        if (only) {
            sb.append(" ONLY");
            errors.add("cannot use ONLY for foreign key on partitioned table");
        }
        sb.append(" ");
        sb.append(this.randomTable.getName());
        sb.append(" ");
        block25: for (Action a : action) {
            if (i++ != 0) {
                sb.append(", ");
            }
            switch (a) {
                case ALTER_TABLE_DROP_COLUMN: {
                    sb.append("DROP ");
                    if (Randomly.getBoolean()) {
                        sb.append(" IF EXISTS ");
                    }
                    sb.append(((PostgresSchema.PostgresColumn)this.randomTable.getRandomColumn()).getName());
                    errors.add("because other objects depend on it");
                    if (Randomly.getBoolean()) {
                        sb.append(" ");
                        sb.append(Randomly.fromOptions("RESTRICT", "CASCADE"));
                    }
                    errors.add("does not exist");
                    errors.add("cannot drop column");
                    errors.add("cannot drop inherited column");
                    continue block25;
                }
                case ALTER_COLUMN_TYPE: {
                    PostgresAlterTableGenerator.alterColumn(this.randomTable, sb);
                    if (Randomly.getBoolean()) {
                        sb.append(" SET DATA");
                    }
                    sb.append(" TYPE ");
                    PostgresSchema.PostgresDataType randomType = PostgresSchema.PostgresDataType.getRandomType();
                    PostgresCommon.appendDataType(randomType, sb, false, this.generateOnlyKnown, this.opClasses);
                    errors.add("cannot alter type of a column used by a view or rule");
                    errors.add("cannot convert infinity to numeric");
                    errors.add("is duplicated");
                    errors.add("cannot be cast automatically");
                    errors.add("is an identity column");
                    errors.add("identity column type must be smallint, integer, or bigint");
                    errors.add("out of range");
                    errors.add("cannot alter type of column named in partition key");
                    errors.add("cannot alter type of column referenced in partition key expression");
                    errors.add("because it is part of the partition key of relation");
                    errors.add("argument of CHECK must be type boolean");
                    errors.add("operator does not exist");
                    errors.add("must be type");
                    errors.add("You might need to add explicit type casts");
                    errors.add("cannot cast type");
                    errors.add("foreign key constrain");
                    errors.add("division by zero");
                    errors.add("value too long for type character varying");
                    errors.add("cannot drop index");
                    errors.add("cannot alter inherited column");
                    errors.add("must be changed in child tables too");
                    errors.add("could not determine which collation to use for index expression");
                    errors.add("bit string too long for type bit varying");
                    errors.add("cannot alter type of a column used by a generated column");
                    continue block25;
                }
                case ALTER_COLUMN_SET_DROP_DEFAULT: {
                    PostgresAlterTableGenerator.alterColumn(this.randomTable, sb);
                    if (Randomly.getBoolean()) {
                        sb.append("DROP DEFAULT");
                    } else {
                        sb.append("SET DEFAULT ");
                        sb.append(PostgresVisitor.asString(PostgresExpressionGenerator.generateExpression(this.globalState, (PostgresSchema.PostgresDataType)((Object)randomColumn.getType()))));
                        errors.add("is out of range");
                        errors.add("but default expression is of type");
                        errors.add("cannot cast");
                    }
                    errors.add("is a generated column");
                    errors.add("is an identity column");
                    continue block25;
                }
                case ALTER_COLUMN_SET_DROP_NULL: {
                    PostgresAlterTableGenerator.alterColumn(this.randomTable, sb);
                    if (Randomly.getBoolean()) {
                        sb.append("SET NOT NULL");
                        errors.add("contains null values");
                        continue block25;
                    }
                    sb.append("DROP NOT NULL");
                    errors.add("is in a primary key");
                    errors.add("is an identity column");
                    continue block25;
                }
                case ALTER_COLUMN_SET_STATISTICS: {
                    PostgresAlterTableGenerator.alterColumn(this.randomTable, sb);
                    sb.append("SET STATISTICS ");
                    sb.append(this.r.getInteger(0, 10000));
                    continue block25;
                }
                case ALTER_COLUMN_SET_ATTRIBUTE_OPTION: {
                    PostgresAlterTableGenerator.alterColumn(this.randomTable, sb);
                    sb.append(" SET(");
                    List<Attribute> subset = Randomly.nonEmptySubset(Attribute.values());
                    int j = 0;
                    for (Attribute attr : subset) {
                        if (j++ != 0) {
                            sb.append(", ");
                        }
                        sb.append(attr.val);
                        sb.append("=");
                        sb.append(Randomly.fromOptions(-1, -0.8, -0.5, -0.2, -0.1, -1.0E-5, -1.0E-10, 0, 1.0E-9, 1.0E-4, 0.1, 1));
                    }
                    sb.append(")");
                    continue block25;
                }
                case ALTER_COLUMN_RESET_ATTRIBUTE_OPTION: {
                    PostgresAlterTableGenerator.alterColumn(this.randomTable, sb);
                    sb.append(" RESET(");
                    List<Attribute> subset = Randomly.nonEmptySubset(Attribute.values());
                    int j = 0;
                    for (Attribute attr : subset) {
                        if (j++ != 0) {
                            sb.append(", ");
                        }
                        sb.append(attr.val);
                    }
                    sb.append(")");
                    continue block25;
                }
                case ALTER_COLUMN_SET_STORAGE: {
                    PostgresAlterTableGenerator.alterColumn(this.randomTable, sb);
                    sb.append("SET STORAGE ");
                    sb.append(Randomly.fromOptions("PLAIN", "EXTERNAL", "EXTENDED", "MAIN"));
                    errors.add("can only have storage");
                    errors.add("is an identity column");
                    continue block25;
                }
                case ADD_TABLE_CONSTRAINT: {
                    sb.append("ADD ");
                    sb.append("CONSTRAINT " + this.r.getAlphabeticChar() + " ");
                    int constraintStart = sb.length();
                    PostgresCommon.addTableConstraint(sb, this.randomTable, this.globalState, errors);
                    if (only && sb.substring(constraintStart).startsWith("PRIMARY KEY")) {
                        errors.addRegex(ONLY_PRIMARY_KEY_NOT_NULL_ERROR);
                    }
                    errors.add("already exists");
                    errors.add("multiple primary keys for table");
                    errors.add("could not create unique index");
                    errors.add("contains null values");
                    errors.add("cannot cast type");
                    errors.add("unsupported PRIMARY KEY constraint with partition key definition");
                    errors.add("unsupported UNIQUE constraint with partition key definition");
                    errors.add("insufficient columns in UNIQUE constraint definition");
                    errors.add("which is part of the partition key");
                    errors.add("out of range");
                    errors.add("there is no unique constraint matching given keys for referenced table");
                    errors.add("constraints on temporary tables may reference only temporary tables");
                    errors.add("constraints on unlogged tables may reference only permanent or unlogged tables");
                    errors.add("constraints on permanent tables may reference only permanent tables");
                    errors.add("cannot reference partitioned table");
                    errors.add("cannot be implemented");
                    errors.add("violates foreign key constraint");
                    errors.add("unsupported ON COMMIT and foreign key combination");
                    errors.add("USING INDEX is not supported on partitioned tables");
                    if (Randomly.getBoolean()) {
                        sb.append(" NOT VALID");
                        errors.add("cannot be marked NOT VALID");
                        errors.add("cannot add NOT VALID foreign key on partitioned table");
                        continue block25;
                    }
                    errors.add("is violated by some row");
                    continue block25;
                }
                case ADD_TABLE_CONSTRAINT_USING_INDEX: {
                    sb.append("ADD ");
                    sb.append("CONSTRAINT " + this.r.getAlphabeticChar() + " ");
                    String constraintKind = Randomly.fromOptions("UNIQUE", "PRIMARY KEY");
                    sb.append(constraintKind);
                    if (only && "PRIMARY KEY".equals(constraintKind)) {
                        errors.addRegex(ONLY_PRIMARY_KEY_NOT_NULL_ERROR);
                    }
                    errors.add("already exists");
                    errors.add("not valid");
                    sb.append(" USING INDEX ");
                    sb.append(this.randomTable.getRandomIndex().getIndexName());
                    errors.add("is not a unique index");
                    errors.add("is already associated with a constraint");
                    errors.add("Cannot create a primary key or unique constraint using such an index");
                    errors.add("multiple primary keys for table");
                    errors.add("appears twice in unique constraint");
                    errors.add("appears twice in primary key constraint");
                    errors.add("contains null values");
                    errors.add("insufficient columns in PRIMARY KEY constraint definition");
                    errors.add("which is part of the partition key");
                    continue block25;
                }
                case VALIDATE_CONSTRAINT: {
                    sb.append("VALIDATE CONSTRAINT asdf");
                    errors.add("does not exist");
                    continue block25;
                }
                case DISABLE_ROW_LEVEL_SECURITY: {
                    sb.append("DISABLE ROW LEVEL SECURITY");
                    continue block25;
                }
                case ENABLE_ROW_LEVEL_SECURITY: {
                    sb.append("ENABLE ROW LEVEL SECURITY");
                    continue block25;
                }
                case FORCE_ROW_LEVEL_SECURITY: {
                    sb.append("FORCE ROW LEVEL SECURITY");
                    continue block25;
                }
                case NO_FORCE_ROW_LEVEL_SECURITY: {
                    sb.append("NO FORCE ROW LEVEL SECURITY");
                    continue block25;
                }
                case CLUSTER_ON: {
                    sb.append("CLUSTER ON ");
                    sb.append(this.randomTable.getRandomIndex().getIndexName());
                    errors.add("cannot cluster on");
                    errors.add("cannot mark index clustered in partitioned table");
                    errors.add("not valid");
                    continue block25;
                }
                case SET_WITHOUT_CLUSTER: {
                    sb.append("SET WITHOUT CLUSTER");
                    errors.add("cannot mark index clustered in partitioned table");
                    continue block25;
                }
                case SET_WITH_OIDS: {
                    errors.add("is an identity column");
                    sb.append("SET WITH OIDS");
                    continue block25;
                }
                case SET_WITHOUT_OIDS: {
                    sb.append("SET WITHOUT OIDS");
                    continue block25;
                }
                case SET_LOGGED_UNLOGGED: {
                    sb.append("SET ");
                    sb.append(Randomly.fromOptions("LOGGED", "UNLOGGED"));
                    errors.add("because it is temporary");
                    errors.add("to logged because it references unlogged table");
                    errors.add("to unlogged because it references logged table");
                    continue block25;
                }
                case NOT_OF: {
                    errors.add("is not a typed table");
                    sb.append("NOT OF");
                    continue block25;
                }
                case OWNER_TO: {
                    sb.append("OWNER TO ");
                    sb.append(Randomly.fromOptions("CURRENT_USER", "SESSION_USER"));
                    continue block25;
                }
                case REPLICA_IDENTITY: {
                    sb.append("REPLICA IDENTITY ");
                    if (Randomly.getBoolean() || this.randomTable.getIndexes().isEmpty()) {
                        sb.append(Randomly.fromOptions("DEFAULT", "FULL", "NOTHING"));
                        continue block25;
                    }
                    sb.append("USING INDEX ");
                    sb.append(this.randomTable.getRandomIndex().getIndexName());
                    errors.add("cannot be used as replica identity");
                    errors.add("cannot use non-unique index");
                    errors.add("cannot use expression index");
                    errors.add("cannot use partial index");
                    errors.add("cannot use invalid index");
                    continue block25;
                }
            }
            throw new AssertionError((Object)a);
        }
        return new SQLQueryAdapter(sb.toString(), errors, true);
    }

    private static void alterColumn(PostgresSchema.PostgresTable randomTable, StringBuilder sb) {
        sb.append("ALTER ");
        randomColumn = (PostgresSchema.PostgresColumn)randomTable.getRandomColumn();
        sb.append(randomColumn.getName());
        sb.append(" ");
    }

    private static enum Attribute {
        N_DISTINCT_INHERITED("n_distinct_inherited"),
        N_DISTINCT("n_distinct");

        private String val;

        private Attribute(String val) {
            this.val = val;
        }
    }

    protected static enum Action {
        ALTER_TABLE_DROP_COLUMN,
        ALTER_COLUMN_TYPE,
        ALTER_COLUMN_SET_DROP_DEFAULT,
        ALTER_COLUMN_SET_DROP_NULL,
        ALTER_COLUMN_SET_STATISTICS,
        ALTER_COLUMN_SET_ATTRIBUTE_OPTION,
        ALTER_COLUMN_RESET_ATTRIBUTE_OPTION,
        ALTER_COLUMN_SET_STORAGE,
        ADD_TABLE_CONSTRAINT,
        ADD_TABLE_CONSTRAINT_USING_INDEX,
        VALIDATE_CONSTRAINT,
        DISABLE_ROW_LEVEL_SECURITY,
        ENABLE_ROW_LEVEL_SECURITY,
        FORCE_ROW_LEVEL_SECURITY,
        NO_FORCE_ROW_LEVEL_SECURITY,
        CLUSTER_ON,
        SET_WITHOUT_CLUSTER,
        SET_WITH_OIDS,
        SET_WITHOUT_OIDS,
        SET_LOGGED_UNLOGGED,
        NOT_OF,
        OWNER_TO,
        REPLICA_IDENTITY;

    }
}

